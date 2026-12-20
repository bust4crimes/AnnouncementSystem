/*
- ClientConfig.java
- Stores the Server IP address and port used by the Client application.
- Settings are saved to SaveSettings/client-config.properties and loaded on startup.
 */
package com.announcement.client.config; // Puts this file inside the client config folder.

import java.io.File; // Represents a file or folder path on disk.
import java.io.FileInputStream; // Opens a file so we can read bytes from it.
import java.io.FileOutputStream; // Opens a file so we can write bytes to it.
import java.io.IOException; // Signals disk read/write problems.
import java.io.InputStream; // General input stream type (used with try-with-resources).
import java.io.OutputStream; // General output stream type (used with try-with-resources).
import java.util.Properties; // Key-value helper for reading and saving `.properties` files.

public final class ClientConfig { // Shared settings holder for the Client's Server IP and port (cannot be subclassed).

    private static final String FILE_NAME = "SaveSettings/client-config.properties"; // Path where saved settings live.
    public static final String DEFAULT_HOST = "127.0.0.1"; // Default loopback IP for same-computer testing.
    public static final int DEFAULT_PORT = 8000; // Default TCP port the Server listens on.

    private static String host = DEFAULT_HOST; // Current Server IP address in memory.
    private static int port = DEFAULT_PORT; // Current Server port number in memory.

    static { // Runs once when `ClientConfig` is first loaded into memory.
        load(); // Reads saved settings from disk right away.
    }

    private ClientConfig() { // Private constructor so nobody creates an instance of this helper class.
        // Utility class - prevent instantiation. // Reminder that everything here is accessed statically.
    }

    /** Loads saved settings, falling back to the defaults when absent or invalid. */
    public static synchronized void load() { // Safely reads settings from disk (synchronized for thread safety).
        host = DEFAULT_HOST; // Resets IP to default before reading the file.
        port = DEFAULT_PORT; // Resets port to default before reading the file.

        File file = new File(FILE_NAME); // Points to the saved settings file.
        if (!file.exists()) { // First run or no saved file yet...
            return; // ...keep the defaults and exit.
        }
        Properties props = new Properties(); // Holds key-value pairs loaded from the file.
        try (InputStream in = new FileInputStream(file)) { // Opens the file and auto-closes it afterward.
            props.load(in); // Parses the `.properties` lines.
            String loadedHost = props.getProperty("server.host", DEFAULT_HOST).trim(); // Reads IP and trims spaces.
            if (!loadedHost.isEmpty()) { // Only replace the default if a non-blank IP was saved.
                host = loadedHost; // Stores the loaded IP.
            }
            int loadedPort = Integer.parseInt( // Converts the saved port string to a whole number.
                    props.getProperty("server.port", String.valueOf(DEFAULT_PORT)).trim()); // Reads port or uses default.
            if (loadedPort >= 1 && loadedPort <= 65535) { // Checks that the port is in the valid network range.
                port = loadedPort; // Stores the loaded port.
            }
        } catch (IOException | NumberFormatException e) { // If the file is unreadable or has a bad port number...
            System.err.println("Could not load " + FILE_NAME + ": " + e.getMessage()); // ...log the error and keep defaults.
        }
    }

    /** Saves the current settings inside SaveSettings/ next to the application. */
    public static synchronized void save() { // Writes the current IP and port to disk safely.
        File file = new File(FILE_NAME); // Target file path.
        File parent = file.getParentFile(); // Folder containing the file (`SaveSettings`).
        if (parent != null && !parent.exists() && !parent.mkdirs()) { // Creates missing folders if needed.
            System.err.println("Could not create directory: " + parent.getAbsolutePath()); // Reports folder creation failure.
            return; // Stop before trying to write.
        }

        Properties props = new Properties(); // Prepares the properties to write.
        props.setProperty("server.host", host); // Saves the Server IP.
        props.setProperty("server.port", String.valueOf(port)); // Saves the Server port as text.
        try (OutputStream out = new FileOutputStream(file)) { // Opens the file for writing and auto-closes it.
            props.store(out, "Client connection settings"); // Writes the properties with a header comment.
        } catch (IOException e) { // If writing fails...
            System.err.println("Could not save " + FILE_NAME + ": " + e.getMessage()); // ...print an error message.
        }
    }

    public static synchronized String getHost() { // Returns the current Server IP address.
        return host; // Current host value.
    }

    public static synchronized void setHost(String value) { // Updates the Server IP address in memory.
        host = value; // New host value.
    }

    public static synchronized int getPort() { // Returns the current Server port number.
        return port; // Current port value.
    }

    public static synchronized void setPort(int value) { // Updates the Server port number in memory.
        port = value; // New port value.
    }
}