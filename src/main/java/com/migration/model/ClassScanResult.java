package com.migration.model;

import java.util.Set;

/**
 * Scan result for a single {@code .class} file.
 */
public class ClassScanResult {

    /** Fully-qualified class name (dotted, e.g. {@code com.example.MyServlet}). */
    private final String className;

    /**
     * EE {@code javax.*} types referenced in this class, in dotted notation.
     * Empty when the class has no EE references.
     */
    private final Set<String> eeReferences;

    public ClassScanResult(String className, Set<String> eeReferences) {
        this.className = className;
        this.eeReferences = eeReferences;
    }

    public String getClassName() {
        return className;
    }

    public Set<String> getEeReferences() {
        return eeReferences;
    }

    public boolean isFlagged() {
        return !eeReferences.isEmpty();
    }
}
