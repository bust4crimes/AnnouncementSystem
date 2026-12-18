/*
 * ServerMain.java
 * Entry point of the Announcement Server.
 *
 * Usage:  java -cp out com.announcement.server.app.ServerMain [port]
 */
package com.announcement.server.app;

import com.announcement.server.config.ServerConfig;
import com.announcement.server.network.AnnouncementServer;

public class ServerMain {

    public static void main(String[] args) {
        int port = ServerConfig.DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0].trim());
            } catch (NumberFormatException e) {
                System.err.println("Invalid port \"" + args[0] + "\". Using default port " + port + ".");
            }
        }

        AnnouncementServer server = new AnnouncementServer(port);

        // Make sure sockets are closed when the process is stopped (Ctrl+C).
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "server-shutdown"));

        AnnouncementServer.log("LAN Announcement Server");
        AnnouncementServer.log("Starting up...");
        server.start();
    }
}
