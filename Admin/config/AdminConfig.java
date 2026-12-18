/*
 * AdminConfig.java
 * Stores the Server IP address and port used by the Admin application.
 * Settings are saved to admin-config.properties and loaded on startup.
 */
package com.announcement.admin.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

public final class AdminConfig {

    private static final String FILE_NAME = "admin-config.properties";
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 8080;

    private static String host = DEFAULT_HOST;
    private static int port = DEFAULT_PORT;

    static {
        load();
    }

    private AdminConfig() {
        // Utility class - prevent instantiation.
    }

    /** Loads saved settings, falling back to the defaults when absent. */
    public static synchronized void load() {
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = new FileInputStream(file)) {
            props.load(in);
            host = props.getProperty("server.host", DEFAULT_HOST).trim();
            port = Integer.parseInt(props.getProperty("server.port", String.valueOf(DEFAULT_PORT)).trim());
        } catch (IOException | NumberFormatException e) {
            System.err.println("Could not load " + FILE_NAME + ": " + e.getMessage());
        }
    }

    /** Saves the current settings next to the application. */
    public static synchronized void save() {
        Properties props = new Properties();
        props.setProperty("server.host", host);
        props.setProperty("server.port", String.valueOf(port));
        try (OutputStream out = new FileOutputStream(FILE_NAME)) {
            props.store(out, "Admin connection settings");
        } catch (IOException e) {
            System.err.println("Could not save " + FILE_NAME + ": " + e.getMessage());
        }
    }

    public static synchronized String getHost() {
        return host;
    }

    public static synchronized void setHost(String value) {
        host = value;
    }

    public static synchronized int getPort() {
        return port;
    }

    public static synchronized void setPort(int value) {
        port = value;
    }

    public static String getDefaultHost() {
        return DEFAULT_HOST;
    }

    public static int getDefaultPort() {
        return DEFAULT_PORT;
    }
}
