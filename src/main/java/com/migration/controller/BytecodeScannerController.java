package com.migration.controller;

import com.migration.model.ScanRequest;
import com.migration.model.ScanResult;
import com.migration.service.BytecodeScannerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * REST controller that exposes the Jakarta EE bytecode scanner.
 *
 * <h2>Endpoints</h2>
 * <pre>
 * POST /api/scan
 *   Body: { "path": "/path/to/app.jar", "onlyFlagged": true }
 *   Returns: ScanResult JSON
 *
 * GET  /api/scan?path=/path/to/app.jar[&onlyFlagged=true]
 *   Returns: ScanResult JSON
 * </pre>
 *
 * <p>The scanner flags only the EE {@code javax.*} packages that the Eclipse
 * Transformer migrates to {@code jakarta.*}.  Standard SE packages such as
 * {@code javax.crypto}, {@code javax.sql}, {@code javax.swing}, etc. are
 * intentionally ignored.
 */
@RestController
@RequestMapping("/api/scan")
public class BytecodeScannerController {

    private final BytecodeScannerService scannerService;

    public BytecodeScannerController(BytecodeScannerService scannerService) {
        this.scannerService = scannerService;
    }

    /**
     * POST variant — accepts a JSON body with scan options.
     *
     * <p>Example request:
     * <pre>{@code
     * POST /api/scan
     * Content-Type: application/json
     *
     * {
     *   "path": "/opt/apps/my-service.war",
     *   "onlyFlagged": true
     * }
     * }</pre>
     *
     * @param request validated request body
     * @return 200 with {@link ScanResult}, or 400/500 on error
     */
    @PostMapping
    public ResponseEntity<?> scanPost(@Valid @RequestBody ScanRequest request) {
        return executeScan(request);
    }

    /**
     * GET variant — convenient for quick one-off scans without a request body.
     *
     * <p>Example request:
     * <pre>{@code
     * GET /api/scan?path=/opt/apps/my-service.war&onlyFlagged=true
     * }</pre>
     *
     * @param path        absolute path to the artifact or directory
     * @param onlyFlagged when {@code true} (default) only flagged classes are included
     * @return 200 with {@link ScanResult}, or 400/500 on error
     */
    @GetMapping
    public ResponseEntity<?> scanGet(
            @RequestParam String path,
            @RequestParam(defaultValue = "true") boolean onlyFlagged) {

        ScanRequest request = new ScanRequest();
        request.setPath(path);
        request.setOnlyFlagged(onlyFlagged);
        return executeScan(request);
    }

    // -------------------------------------------------------------------------

    private ResponseEntity<?> executeScan(ScanRequest request) {
        try {
            ScanResult result = scannerService.scan(request);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(new ErrorResponse("IO error while scanning: " + e.getMessage()));
        }
    }

    /** Simple error envelope returned for 4xx/5xx responses. */
    public record ErrorResponse(String error) {}
}
