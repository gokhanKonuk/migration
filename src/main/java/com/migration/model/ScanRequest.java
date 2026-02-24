package com.migration.model;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for the bytecode scan endpoint.
 */
public class ScanRequest {

    /**
     * Absolute path to the artifact to scan.
     * Accepted formats: {@code .jar}, {@code .war}, {@code .ear}, or a directory
     * containing {@code .class} files.
     */
    @NotBlank(message = "path must not be blank")
    private String path;

    /**
     * When {@code true}, only classes that contain at least one EE reference are
     * included in the response. Defaults to {@code true}.
     */
    private boolean onlyFlagged = true;

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public boolean isOnlyFlagged() {
        return onlyFlagged;
    }

    public void setOnlyFlagged(boolean onlyFlagged) {
        this.onlyFlagged = onlyFlagged;
    }
}
