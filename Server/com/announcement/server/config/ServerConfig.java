/*
- ServerConfig.java
- Configuration constants for the Announcement Server.
 */
package com.announcement.server.config; // Puts this file inside the server configuration folder.

public final class ServerConfig { // Holds shared settings and login defaults for the Announcement Server.
    // Default TCP listening port. Can be overridden with a command-line argument.
    public static final int DEFAULT_PORT = 8080; // Port 8080 used when no CLI port is given.

    // Directory (relative to the working directory) where announcements are persisted.
    public static final String STORAGE_DIR = "announcements"; // Folder where saved announcement data lives.

    // File name used by AnnouncementStore.
    public static final String STORAGE_FILE = "announcements.db"; // Database/storage file inside `STORAGE_DIR`.

    // Maximum number of queued incoming connections.
    public static final int BACKLOG = 50; // Caps how many pending socket connects wait in line at once.

    // Admin credentials. The password is stored as a SHA-256 hash, never as plain text.
    public static final String ADMIN_USERNAME = "admin"; // Default administrator login username.
    // SHA-256 of "admin123"
    public static final String ADMIN_PASSWORD_HASH = // Hashed password checked against Admin login attempts.
            "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9"; // Hex digest for "admin123".

    private ServerConfig() { // Private constructor so no one instantiates this constants class.
        // Utility class - prevent instantiation. // All fields are `static final`.
    }
}