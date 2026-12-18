/*
 * ServerConfig.java
 * Configuration constants for the Announcement Server.
 */
package com.announcement.server.config;

public final class ServerConfig {
    // Default TCP listening port. Can be overridden with a command-line argument.
    public static final int DEFAULT_PORT = 8080;

    // Directory (relative to the working directory) where announcements are persisted.
    public static final String STORAGE_DIR = "announcements";

    // File name used by AnnouncementStore.
    public static final String STORAGE_FILE = "announcements.db";

    // Maximum number of queued incoming connections.
    public static final int BACKLOG = 50;

    // Admin credentials. The password is stored as a SHA-256 hash, never as plain text.
    public static final String ADMIN_USERNAME = "admin";
    // SHA-256 of "admin123"
    public static final String ADMIN_PASSWORD_HASH =
            "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";

    private ServerConfig() {
        // Utility class - prevent instantiation.
    }
}
