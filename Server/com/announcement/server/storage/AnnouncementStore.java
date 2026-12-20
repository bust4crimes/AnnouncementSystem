/*
- AnnouncementStore.java
- Persistent, file-based storage for announcements. The Server is the only
- application that reads or writes this file.
 *
- File format (one announcement per line):
-   base64(id)|base64(title)|base64(message)|createdAtMillis|base64(duration)|expiresAtMillis
 */
package com.announcement.server.storage; // Puts this file inside the server storage folder.

import com.announcement.server.config.ServerConfig; // Holds the folder and file names for saved announcements.
import com.announcement.server.model.Announcement; // Server-side announcement data model.
import com.announcement.server.protocol.MessageProtocol; // Shared Base64 encoding and decoding helpers.

import java.io.BufferedReader; // Reads saved announcement lines from disk.
import java.io.BufferedWriter; // Writes updated announcement lines to disk.
import java.io.File; // Represents the storage folder and file path.
import java.io.IOException; // Signals file read/write failures.
import java.nio.charset.StandardCharsets; // Forces UTF-8 encoding for the storage file.
import java.nio.file.Files; // Convenience helpers for opening file readers and writers.
import java.util.ArrayList; // Resizable in-memory list of announcements.
import java.util.List; // Ordered collection interface.
import java.util.UUID; // Generates unique IDs for new announcements.

public class AnnouncementStore { // Saves, loads, edits, and filters announcements on the Server.

    public static final String DURATION_ONE_DAY = "1 Day"; // One-day lifetime option.
    public static final String DURATION_THREE_DAYS = "3 Days"; // Three-day lifetime option.
    public static final String DURATION_ONE_WEEK = "1 Week"; // One-week lifetime option.
    public static final String DURATION_UNTIL_REMOVED = "Until Removed"; // Never expires automatically.

    private static final long DAY_MS = 24L * 60 * 60 * 1000; // Number of milliseconds in one day.

    private final File storageFile; // Path to `announcements/announcements.db`.
    private final List<Announcement> announcements = new ArrayList<>(); // In-memory cache kept in sync with disk.

    public AnnouncementStore() { // Prepares the storage folder and loads any existing announcements.
        File dir = new File(ServerConfig.STORAGE_DIR); // Storage directory reference.
        if (!dir.exists() && !dir.mkdirs()) { // Creates the folder if missing; warns if that fails.
            System.err.println("Could not create storage directory: " + dir.getAbsolutePath()); // Logs folder error.
        }
        storageFile = new File(dir, ServerConfig.STORAGE_FILE); // Combines directory and database file name.
        load(); // Reads saved records into memory on startup.
    }

    /** Loads saved announcements from disk (if the file exists). */
    public synchronized void load() { // Reads the storage file safely so concurrent threads don't clash.
        announcements.clear(); // Starts fresh before loading from disk.
        if (!storageFile.exists()) { // First run has no file yet.
            return; // Nothing to load.
        }
        try (BufferedReader reader = Files.newBufferedReader(storageFile.toPath(), StandardCharsets.UTF_8)) { // Opens UTF-8 reader and auto-closes it.
            String line; // Holds one line from the file.
            while ((line = reader.readLine()) != null) { // Reads until end of file.
                if (line.isBlank()) { // Skips empty lines.
                    continue; // Next line.
                }
                try { // Parses one record safely.
                    announcements.add(decodeLine(line)); // Adds valid announcement to memory.
                } catch (RuntimeException e) { // Skips corrupted lines without crashing startup.
                    System.err.println("Skipping invalid announcement record: " + e.getMessage()); // Logs bad record.
                }
            }
            System.out.println("Loaded " + announcements.size() + " announcement(s) from " // Reports how many records loaded.
                    + storageFile.getAbsolutePath()); // Shows full file path.
        } catch (IOException e) { // Handles unreadable or locked file errors.
            System.err.println("Failed to load announcements: " + e.getMessage()); // Logs load failure.
        }
    }

    /** Writes every announcement to disk, replacing the previous file content. */
    public synchronized void save() { // Rewrites the entire storage file from the in-memory list.
        try (BufferedWriter writer = Files.newBufferedWriter(storageFile.toPath(), StandardCharsets.UTF_8)) { // Opens UTF-8 writer and auto-closes it.
            for (Announcement a : announcements) { // Loops through every stored announcement.
                writer.write(encodeLine(a)); // Writes one encoded record.
                writer.newLine(); // Ends the record with a line break.
            }
        } catch (IOException e) { // Handles disk-full or permission errors.
            System.err.println("Failed to save announcements: " + e.getMessage()); // Logs save failure.
        }
    }

    /** Creates a new announcement, assigns its ID and expiry, and persists it. */
    public synchronized Announcement create(String title, String message, String duration) { // Adds a new announcement and saves to disk.
        long now = System.currentTimeMillis(); // Current time in milliseconds.
        Announcement a = new Announcement( // Builds the new record with a random UUID and calculated expiry.
                UUID.randomUUID().toString(), title, message, now, duration, computeExpiry(duration, now)); // Creates announcement.
        announcements.add(a); // Adds to the in-memory list.
        save(); // Persists the updated list to disk.
        return a; // Returns the created announcement.
    }

    /** Updates an existing announcement. Returns null when the ID is unknown. */
    public synchronized Announcement update(String id, String title, String message, String duration) { // Edits a saved announcement and recalculates expiry.
        Announcement a = find(id); // Looks up the record by ID.
        if (a == null) { // Not found...
            return null; // ...tell caller nothing was updated.
        }
        a.setTitle(title); // Applies new title.
        a.setMessage(message); // Applies new message body.
        a.setDuration(duration); // Applies new duration label.
        // The server recalculates expiry from the moment of the edit.
        a.setExpiresAt(computeExpiry(duration, System.currentTimeMillis())); // Resets expiration timer from now.
        save(); // Persists the edit to disk.
        return a; // Returns the updated announcement.
    }

    /** Deletes an announcement. Returns false when the ID is unknown. */
    public synchronized boolean delete(String id) { // Removes an announcement by ID and saves to disk.
        Announcement a = find(id); // Looks up the record by ID.
        if (a == null) { // Not found...
            return false; // ...nothing to delete.
        }
        announcements.remove(a); // Removes from memory.
        save(); // Persists the deletion to disk.
        return true; // Confirms removal.
    }

    public synchronized Announcement find(String id) { // Searches the in-memory list for a matching announcement ID.
        for (Announcement a : announcements) { // Checks each record.
            if (a.getId().equals(id)) { // Exact ID match...
                return a; // ...return it.
            }
        }
        return null; // No match found.
    }

    /** All stored records, including expired ones (shown in Admin history). */
    public synchronized List<Announcement> listAll() { // Returns a copy of every stored announcement.
        return new ArrayList<>(announcements); // Safe snapshot copy.
    }

    /** Only announcements that have not expired yet (sent to Clients). */
    public synchronized List<Announcement> listActive() { // Filters out expired announcements at the current time.
        long now = System.currentTimeMillis(); // Current timestamp.
        List<Announcement> active = new ArrayList<>(); // Collects still-valid posts.
        for (Announcement a : announcements) { // Checks each stored announcement.
            if (a.isActive(now)) { // Still before `expiresAt`...
                active.add(a); // ...include it for Clients.
            }
        }
        return active; // Returns active announcements.
    }

    /** Converts a duration choice into an absolute expiry timestamp. */
    private long computeExpiry(String duration, long now) { // Turns a duration label into an expiration time in milliseconds.
        if (DURATION_THREE_DAYS.equals(duration)) { // 3-day option...
            return now + 3 * DAY_MS; // ...expires in 3 days.
        }
        if (DURATION_ONE_WEEK.equals(duration)) { // 1-week option...
            return now + 7 * DAY_MS; // ...expires in 7 days.
        }
        if (DURATION_UNTIL_REMOVED.equals(duration)) { // Never auto-expire...
            return Long.MAX_VALUE; // ...far-future sentinel timestamp.
        }
        // "1 Day" (and any unknown value) falls back to one day.
        return now + DAY_MS; // Default 24-hour expiry.
    }

    private String encodeLine(Announcement a) { // Converts one `Announcement` into a pipe-delimited Base64 file line.
        return MessageProtocol.encodeField(a.getId()) // Encoded ID.
                + "|" + MessageProtocol.encodeField(a.getTitle()) // Encoded title.
                + "|" + MessageProtocol.encodeField(a.getMessage()) // Encoded body.
                + "|" + a.getCreatedAt() // Plain creation timestamp.
                + "|" + MessageProtocol.encodeField(a.getDuration()) // Encoded duration label.
                + "|" + a.getExpiresAt(); // Plain expiration timestamp.
    }

    private Announcement decodeLine(String line) { // Rebuilds an `Announcement` from one line of the storage file.
        String[] parts = line.split("\\|", -1); // Splits on `|` while keeping empty trailing fields.
        if (parts.length < 6) { // Ensures all 6 columns exist.
            throw new IllegalArgumentException("Not enough fields"); // Rejects incomplete line.
        }
        return new Announcement( // Constructs the restored `Announcement`.
                MessageProtocol.decodeField(parts[0]), // ID.
                MessageProtocol.decodeField(parts[1]), // Title.
                MessageProtocol.decodeField(parts[2]), // Message.
                Long.parseLong(parts[3]), // Created-at timestamp.
                MessageProtocol.decodeField(parts[4]), // Duration label.
                Long.parseLong(parts[5])); // Expiration timestamp.
    }
}