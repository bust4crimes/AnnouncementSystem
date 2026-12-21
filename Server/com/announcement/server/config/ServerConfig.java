/*
 * ServerConfig.java
 * Configuration constants for the Announcement Server.
 */
package com.announcement.server.config; // Sets the server config package so ServerConfig stays grouped with server setup classes.

public final class ServerConfig { // Declares a non-subclassable constants holder so startup, storage, and auth settings stay fixed.
    // Default TCP listening port. Can be overridden with a command-line argument.
    public static final int DEFAULT_PORT = 8000; // Supplies port 8000 as the fallback when no CLI port argument is provided.

    // Directory (relative to the working directory) where announcements are persisted.
    public static final String STORAGE_DIR = "announcements"; // Names the relative folder so AnnouncementStore knows where to look for STORAGE_FILE.

    // File name used by AnnouncementStore.
    public static final String STORAGE_FILE = "announcements.db"; // Sets the database file name combined with STORAGE_DIR for disk persistence.

    // Maximum number of queued incoming connections.
    public static final int BACKLOG = 50; // Caps pending TCP handshakes so AnnouncementServer.start() can pass a queue limit to bind().

    // Admin credentials. The password is stored as a SHA-256 hash, never as plain text.
    public static final String ADMIN_USERNAME = "admin"; // Defines the expected login name so ClientHandler.handleLogin() can verify admins.
    // SHA-256 of "admin123"
    public static final String ADMIN_PASSWORD_HASH = // Stores the digest for "admin123" so handleLogin() compares hashes instead of raw passwords.
            "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9"; // Provides the hex-encoded SHA-256 value checked against MessageProtocol.sha256().

    private ServerConfig() { // Hides the constructor so external callers cannot create instances of a constants-only class.
        // Utility class - prevent instantiation. // Keeps all configuration access strictly on the static final fields above.
    }
}