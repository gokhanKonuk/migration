package com.migration.service;

import com.migration.model.ClassScanResult;
import com.migration.model.ScanRequest;
import com.migration.model.ScanResult;
import com.migration.scanner.EeNamespaceClassVisitor;
import org.objectweb.asm.ClassReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Service that walks a JAR, WAR, EAR, or class-file directory and reports
 * which classes reference Jakarta EE {@code javax.*} namespaces.
 *
 * <p>Only the EE packages catalogued in
 * {@link com.migration.scanner.EeNamespaceRegistry} are flagged.
 * Standard Java SE packages ({@code javax.crypto}, {@code javax.sql}, etc.)
 * are silently ignored.
 */
@Service
public class BytecodeScannerService {

    private static final Logger log = LoggerFactory.getLogger(BytecodeScannerService.class);

    /**
     * Entry point called by the REST controller.
     *
     * @param request scan parameters (path, filter options)
     * @return aggregate {@link ScanResult} with per-class findings
     * @throws IOException          if the path cannot be read
     * @throws IllegalArgumentException if the path does not exist or is unsupported
     */
    public ScanResult scan(ScanRequest request) throws IOException {
        Path target = Paths.get(request.getPath()).toAbsolutePath().normalize();

        if (!Files.exists(target)) {
            throw new IllegalArgumentException("Path does not exist: " + target);
        }

        List<ClassScanResult> allResults = new ArrayList<>();

        if (Files.isDirectory(target)) {
            scanDirectory(target, allResults);
        } else {
            String name = target.getFileName().toString().toLowerCase();
            if (name.endsWith(".jar") || name.endsWith(".war") || name.endsWith(".ear")) {
                scanArchive(target, allResults);
            } else if (name.endsWith(".class")) {
                allResults.add(scanClassFile(Files.readAllBytes(target)));
            } else {
                throw new IllegalArgumentException(
                        "Unsupported file type. Provide a .jar, .war, .ear, .class, or a directory.");
            }
        }

        long flagged = allResults.stream().filter(ClassScanResult::isFlagged).count();

        List<ClassScanResult> response = request.isOnlyFlagged()
                ? allResults.stream().filter(ClassScanResult::isFlagged).toList()
                : allResults;

        log.info("Scan complete — path={} total={} flagged={}",
                target, allResults.size(), flagged);

        return new ScanResult(request.getPath(), allResults.size(), (int) flagged, response);
    }

    // -------------------------------------------------------------------------
    // Directory scanning
    // -------------------------------------------------------------------------

    private void scanDirectory(Path dir, List<ClassScanResult> results) throws IOException {
        try (var stream = Files.walk(dir)) {
            stream.filter(p -> p.toString().endsWith(".class"))
                  .forEach(classFile -> {
                      try {
                          results.add(scanClassFile(Files.readAllBytes(classFile)));
                      } catch (IOException e) {
                          log.warn("Could not read class file {}: {}", classFile, e.getMessage());
                      }
                  });
        }
    }

    // -------------------------------------------------------------------------
    // Archive scanning — handles nested JARs inside WAR/EAR (WEB-INF/lib/*.jar)
    // -------------------------------------------------------------------------

    private void scanArchive(Path archivePath, List<ClassScanResult> results) throws IOException {
        try (JarFile jar = new JarFile(archivePath.toFile())) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String entryName = entry.getName();

                if (entry.isDirectory()) continue;

                if (entryName.endsWith(".class")) {
                    try (InputStream is = jar.getInputStream(entry)) {
                        results.add(scanClassFile(is.readAllBytes()));
                    } catch (IOException e) {
                        log.warn("Could not read entry {} in {}: {}",
                                entryName, archivePath, e.getMessage());
                    }

                } else if (isNestedJar(entryName)) {
                    // WAR → WEB-INF/lib/*.jar, EAR → *.jar inside the archive
                    try (InputStream is = jar.getInputStream(entry)) {
                        Path tmp = Files.createTempFile("bcs-nested-", ".jar");
                        try {
                            Files.write(tmp, is.readAllBytes());
                            scanArchive(tmp, results);
                        } finally {
                            Files.deleteIfExists(tmp);
                        }
                    } catch (IOException e) {
                        log.warn("Could not process nested archive {} in {}: {}",
                                entryName, archivePath, e.getMessage());
                    }
                }
            }
        }
    }

    private static boolean isNestedJar(String entryName) {
        return entryName.endsWith(".jar") &&
                (entryName.startsWith("WEB-INF/lib/") || !entryName.contains("/"));
    }

    // -------------------------------------------------------------------------
    // Single class scanning via ASM
    // -------------------------------------------------------------------------

    private ClassScanResult scanClassFile(byte[] bytecode) {
        EeNamespaceClassVisitor visitor = new EeNamespaceClassVisitor();
        ClassReader reader = new ClassReader(bytecode);
        // SKIP_FRAMES and SKIP_DEBUG not used — we want full detail including LVT
        reader.accept(visitor, ClassReader.SKIP_FRAMES);

        String className = visitor.getVisitedClassName() == null
                ? "<unknown>"
                : visitor.getVisitedClassName().replace('/', '.');

        return new ClassScanResult(className, visitor.getEeReferences());
    }
}
