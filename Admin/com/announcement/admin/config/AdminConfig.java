package com.announcement.admin.config; // Puts this file inside the admin config folder.

import java.io.File; // Represents a file or folder path on the computer.
import java.io.FileInputStream; // Opens a file so we can read text from it.
import java.io.FileOutputStream; // Opens a file so we can write text to it.
import java.io.IOException; // Signals file-reading or file-saving errors.
import java.io.InputStream; // General reader type for incoming file data.
import java.io.OutputStream; // General writer type for outgoing file data.
import java.util.Properties; // Key-value helper for `.properties` settings files.

public final class AdminConfig { // Holds and saves the Admin app's Server IP and port (cannot be subclassed).

    private static final String FILE_NAME = "SaveSettings/admin-config.properties"; // Where saved Admin settings live.
    public static final String DEFAULT_HOST = "127.0.0.1"; // Default IP (this same computer).
    public static final int DEFAULT_PORT = 8000; // Default port number the Server listens on.

    private static String host = DEFAULT_HOST; // Current Server IP in memory.
    private static int port = DEFAULT_PORT; // Current Server port in memory.

    static { // Runs once automatically when AdminConfig is first used.
        load(); // Loads any previously saved settings from disk.
    }

    private AdminConfig() { // Private constructor so nobody does `new AdminConfig()`.
        // Utility class - prevent instantiation. // Reminder that this is just a shared helpers/settings holder.
    }

    /** Loads saved settings, falling back to the defaults when absent. */
    public static synchronized void load() { // Reads saved settings safely (one thread at a time).
        File file = new File(FILE_NAME); // Points to the settings file.
        if (!file.exists()) { // If no saved file exists yet...
            return; // Keep the default IP and port.
        }
        Properties props = new Properties(); // Empty key-value table for the file contents.
        try (InputStream in = new FileInputStream(file)) { // Opens the file and auto-closes it when done.
            props.load(in); // Reads the lines from the properties file.
            host = props.getProperty("server.host", DEFAULT_HOST).trim(); // Gets the saved IP (or default) and trims spaces.
            port = Integer.parseInt(props.getProperty("server.port", String.valueOf(DEFAULT_PORT)).trim()); // Converts the saved port text into a number.
        } catch (IOException | NumberFormatException e) { // If the file is unreadable or the port isn't a valid number...
            System.err.println("Could not load " + FILE_NAME + ": " + e.getMessage()); // Prints a warning instead of crashing.
        }
    }

    /** Saves the current settings inside SaveSettings/ next to the application. */
    public static synchronized void save() { // Writes the current IP and port to disk safely.
        File file = new File(FILE_NAME); // Points to the target settings file.
        File parent = file.getParentFile(); // Gets the `SaveSettings` folder.
        if (parent != null && !parent.exists() && !parent.mkdirs()) { // If the folder is missing and can't be created...
            System.err.println("Could not create directory: " + parent.getAbsolutePath()); // Prints an error message.
            return; // Stops before trying to write the file.
        }

        Properties props = new Properties(); // Prepares key-value entries to write.
        props.setProperty("server.host", host); // Stores the current IP.
        props.setProperty("server.port", String.valueOf(port)); // Stores the current port as text.
        try (OutputStream out = new FileOutputStream(file)) { // Opens the file for writing and auto-closes it.
            props.store(out, "Admin connection settings"); // Writes the settings and a short header comment.
        } catch (IOException e) { // If saving fails...
            System.err.println("Could not save " + FILE_NAME + ": " + e.getMessage()); // Prints an error message.
        }
    }

    public static synchronized String getHost() { // Returns the current Server IP.
        return host; // Sends back `host`.
    }

    public static synchronized void setHost(String value) { // Updates the Server IP in memory.
        host = value; // Saves the new IP.
    }

    public static synchronized int getPort() { // Returns the current Server port.
        return port; // Sends back `port`.
    }

    public static synchronized void setPort(int value) { // Updates the Server port in memory.
        port = value; // Saves the new port.
    }

    public static String getDefaultHost() { // Returns the fallback default IP (`127.0.0.1`).
        return DEFAULT_HOST; // Sends back `DEFAULT_HOST`.
    }

    public static int getDefaultPort() { // Returns the fallback default port (`8000`).
        return DEFAULT_PORT; // Sends back `DEFAULT_PORT`.
    }
}