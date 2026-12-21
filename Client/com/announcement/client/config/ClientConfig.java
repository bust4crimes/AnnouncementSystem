/*
 * ClientConfig.java
 * Stores the Server IP address and port used by the Client application.
 * Settings are saved to SaveSettings/client-config.properties and loaded on startup.
 */
package com.announcement.client.config; // Registers the client config package so ClientSocketListener and UI settings share package visibility.

import java.io.File; // Represents disk paths so load() and save() can check existence and create parent folders.
import java.io.FileInputStream; // Opens the properties file for reading so try-with-resources can feed InputStream.
import java.io.FileOutputStream; // Opens the properties file for writing so try-with-resources can feed OutputStream.
import java.io.IOException; // Declares file I/O failures so load() and save() can log errors and fall back cleanly.
import java.io.InputStream; // Abstracts the input source so Properties.load() and auto-close work uniformly.
import java.io.OutputStream; // Abstracts the output target so Properties.store() and auto-close work uniformly.
import java.util.Properties; // Parses and serializes key-value config entries so host and port persist across restarts.

public final class ClientConfig { // Holds mutable in-memory client connection settings backed by a local properties file.

    private static final String FILE_NAME = "SaveSettings/client-config.properties"; // Sets the relative config path used by both load() and save().
    public static final String DEFAULT_HOST = "127.0.0.1"; // Sets the loopback fallback IP so local testing works without a saved file.
    public static final int DEFAULT_PORT = 8000; // Sets the default server port so connections match ServerConfig.DEFAULT_PORT.

    private static String host = DEFAULT_HOST; // Stores the active server IP in memory so getters and save() read the latest value.
    private static int port = DEFAULT_PORT; // Stores the active server port in memory so getters and save() read the latest value.

    static { // Runs once on class initialization so settings are populated before any caller reads getHost()/getPort().
        load(); // Reads persisted values from disk immediately on first access.
    }

    private ClientConfig() { // Hides the constructor so callers only access the static config methods.
        // Utility class - prevent instantiation. // Keeps all state synchronized on class-level helpers.
    }

    /** Loads saved settings, falling back to the defaults when absent or invalid. */
    public static synchronized void load() { // Serializes disk reads against concurrent save()/getter/setter calls.
        host = DEFAULT_HOST; // Resets host first so a missing or partial file never leaves stale values.
        port = DEFAULT_PORT; // Resets port first so invalid entries fall back cleanly to 8000.

        File file = new File(FILE_NAME); // Resolves the target config file from FILE_NAME for the existence check.
        if (!file.exists()) { // Detects first-run setups so defaults stay intact without logging an error.
            return; // Leaves host/port at their defaults and exits load().
        }
        Properties props = new Properties(); // Allocates a map to receive parsed entries from props.load().
        try (InputStream in = new FileInputStream(file)) { // Opens the file stream and closes it automatically on exit.
            props.load(in); // Parses key-value lines so getProperty() can query server.host and server.port.
            String loadedHost = props.getProperty("server.host", DEFAULT_HOST).trim(); // Reads and trims the saved IP for the blank check.
            if (!loadedHost.isEmpty()) { // Guards against blank entries so DEFAULT_HOST is preserved.
                host = loadedHost; // Publishes the validated IP for ClientSocketListener and UI fields.
            }
            int loadedPort = Integer.parseInt( // Converts the trimmed port string to an int for range validation.
                    props.getProperty("server.port", String.valueOf(DEFAULT_PORT)).trim()); // Pulls the saved port or falls back to DEFAULT_PORT text.
            if (loadedPort >= 1 && loadedPort <= 65535) { // Rejects out-of-range TCP ports before mutating state.
                port = loadedPort; // Publishes the validated port for ClientSocketListener and UI fields.
            }
        } catch (IOException | NumberFormatException e) { // Catches unreadable files or non-numeric ports so defaults remain active.
            System.err.println("Could not load " + FILE_NAME + ": " + e.getMessage()); // Logs the failure reason with the config path.
        }
    }

    /** Saves the current settings inside SaveSettings/ next to the application. */
    public static synchronized void save() { // Serializes disk writes so in-memory host/port values are snapshotted consistently.
        File file = new File(FILE_NAME); // Wraps FILE_NAME so getParentFile() can locate the SaveSettings directory.
        File parent = file.getParentFile(); // Extracts the parent folder for existence and mkdirs() checks.
        if (parent != null && !parent.exists() && !parent.mkdirs()) { // Creates missing folders and aborts if directory creation fails.
            System.err.println("Could not create directory: " + parent.getAbsolutePath()); // Logs the unwritable folder path.
            return; // Skips FileOutputStream so it doesn't throw a secondary FileNotFoundException.
        }

        Properties props = new Properties(); // Prepares a fresh key-value set so props.store() writes clean output.
        props.setProperty("server.host", host); // Records the current host string for serialization.
        props.setProperty("server.port", String.valueOf(port)); // Converts port to text so Properties can store it.
        try (OutputStream out = new FileOutputStream(file)) { // Opens/truncates the target file and closes it after writing.
            props.store(out, "Client connection settings"); // Writes the header comment and properties to disk.
        } catch (IOException e) { // Catches permission or disk-full errors during write.
            System.err.println("Could not save " + FILE_NAME + ": " + e.getMessage()); // Reports the save failure without crashing the app.
        }
    }

    public static synchronized String getHost() { // Reads the current host under the class lock for visibility.
        return host; // Returns the active server IP.
    }

    public static synchronized void setHost(String value) { // Updates the host in memory before save() or reconnect().
        host = value; // Stores the new IP value.
    }

    public static synchronized int getPort() { // Reads the current port under the class lock for visibility.
        return port; // Returns the active server port.
    }

    public static synchronized void setPort(int value) { // Updates the port in memory before save() or reconnect().
        port = value; // Stores the new port value.
    }
}