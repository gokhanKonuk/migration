package com.migration.model;

import java.util.List;

/**
 * Aggregate result returned by the bytecode scan endpoint.
 */
public class ScanResult {

    /** Path that was scanned (as supplied in the request). */
    private final String scannedPath;

    /** Total number of {@code .class} files examined. */
    private final int totalClassesScanned;

    /** Number of classes that contain at least one EE reference. */
    private final int flaggedClassCount;

    /** Per-class results (may be filtered to flagged-only depending on the request). */
    private final List<ClassScanResult> classes;

    public ScanResult(String scannedPath,
                      int totalClassesScanned,
                      int flaggedClassCount,
                      List<ClassScanResult> classes) {
        this.scannedPath = scannedPath;
        this.totalClassesScanned = totalClassesScanned;
        this.flaggedClassCount = flaggedClassCount;
        this.classes = classes;
    }

    public String getScannedPath() {
        return scannedPath;
    }

    public int getTotalClassesScanned() {
        return totalClassesScanned;
    }

    public int getFlaggedClassCount() {
        return flaggedClassCount;
    }

    public List<ClassScanResult> getClasses() {
        return classes;
    }
}
