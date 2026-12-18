/*
 * AnnouncementStore.java
 * Persistent, file-based storage for announcements. The Server is the only
 * application that reads or writes this file.
 *
 * File format (one announcement per line):
 *   base64(id)|base64(title)|base64(message)|createdAtMillis|base64(duration)|expiresAtMillis
 */
package com.announcement.server.storage;

import com.announcement.server.config.ServerConfig;
import com.announcement.server.model.Announcement;
import com.announcement.server.protocol.MessageProtocol;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AnnouncementStore {

    public static final String DURATION_ONE_DAY = "1 Day";
    public static final String DURATION_THREE_DAYS = "3 Days";
    public static final String DURATION_ONE_WEEK = "1 Week";
    public static final String DURATION_UNTIL_REMOVED = "Until Removed";

    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    private final File storageFile;
    private final List<Announcement> announcements = new ArrayList<>();

    public AnnouncementStore() {
        File dir = new File(ServerConfig.STORAGE_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            System.err.println("Could not create storage directory: " + dir.getAbsolutePath());
        }
        storageFile = new File(dir, ServerConfig.STORAGE_FILE);
        load();
    }

    /** Loads saved announcements from disk (if the file exists). */
    public synchronized void load() {
        announcements.clear();
        if (!storageFile.exists()) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(storageFile.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    announcements.add(decodeLine(line));
                } catch (RuntimeException e) {
                    System.err.println("Skipping invalid announcement record: " + e.getMessage());
                }
            }
            System.out.println("Loaded " + announcements.size() + " announcement(s) from "
                    + storageFile.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to load announcements: " + e.getMessage());
        }
    }

    /** Writes every announcement to disk, replacing the previous file content. */
    public synchronized void save() {
        try (BufferedWriter writer = Files.newBufferedWriter(storageFile.toPath(), StandardCharsets.UTF_8)) {
            for (Announcement a : announcements) {
                writer.write(encodeLine(a));
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Failed to save announcements: " + e.getMessage());
        }
    }

    /** Creates a new announcement, assigns its ID and expiry, and persists it. */
    public synchronized Announcement create(String title, String message, String duration) {
        long now = System.currentTimeMillis();
        Announcement a = new Announcement(
                UUID.randomUUID().toString(), title, message, now, duration, computeExpiry(duration, now));
        announcements.add(a);
        save();
        return a;
    }

    /** Updates an existing announcement. Returns null when the ID is unknown. */
    public synchronized Announcement update(String id, String title, String message, String duration) {
        Announcement a = find(id);
        if (a == null) {
            return null;
        }
        a.setTitle(title);
        a.setMessage(message);
        a.setDuration(duration);
        // The server recalculates expiry from the moment of the edit.
        a.setExpiresAt(computeExpiry(duration, System.currentTimeMillis()));
        save();
        return a;
    }

    /** Deletes an announcement. Returns false when the ID is unknown. */
    public synchronized boolean delete(String id) {
        Announcement a = find(id);
        if (a == null) {
            return false;
        }
        announcements.remove(a);
        save();
        return true;
    }

    public synchronized Announcement find(String id) {
        for (Announcement a : announcements) {
            if (a.getId().equals(id)) {
                return a;
            }
        }
        return null;
    }

    /** All stored records, including expired ones (shown in Admin history). */
    public synchronized List<Announcement> listAll() {
        return new ArrayList<>(announcements);
    }

    /** Only announcements that have not expired yet (sent to Clients). */
    public synchronized List<Announcement> listActive() {
        long now = System.currentTimeMillis();
        List<Announcement> active = new ArrayList<>();
        for (Announcement a : announcements) {
            if (a.isActive(now)) {
                active.add(a);
            }
        }
        return active;
    }

    /** Converts a duration choice into an absolute expiry timestamp. */
    private long computeExpiry(String duration, long now) {
        if (DURATION_THREE_DAYS.equals(duration)) {
            return now + 3 * DAY_MS;
        }
        if (DURATION_ONE_WEEK.equals(duration)) {
            return now + 7 * DAY_MS;
        }
        if (DURATION_UNTIL_REMOVED.equals(duration)) {
            return Long.MAX_VALUE;
        }
        // "1 Day" (and any unknown value) falls back to one day.
        return now + DAY_MS;
    }

    private String encodeLine(Announcement a) {
        return MessageProtocol.encodeField(a.getId())
                + "|" + MessageProtocol.encodeField(a.getTitle())
                + "|" + MessageProtocol.encodeField(a.getMessage())
                + "|" + a.getCreatedAt()
                + "|" + MessageProtocol.encodeField(a.getDuration())
                + "|" + a.getExpiresAt();
    }

    private Announcement decodeLine(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 6) {
            throw new IllegalArgumentException("Not enough fields");
        }
        return new Announcement(
                MessageProtocol.decodeField(parts[0]),
                MessageProtocol.decodeField(parts[1]),
                MessageProtocol.decodeField(parts[2]),
                Long.parseLong(parts[3]),
                MessageProtocol.decodeField(parts[4]),
                Long.parseLong(parts[5]));
    }
}
