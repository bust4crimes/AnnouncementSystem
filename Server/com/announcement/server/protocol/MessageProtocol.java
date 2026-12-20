/*
- MessageProtocol.java
- One consistent, line-based text protocol shared by Server, Admin and Client.
 *
- Format of every line:   TYPE|requestId|field1|field2|...
- Every field value is Base64-encoded UTF-8 so that spaces, delimiters and
- multiline messages travel safely inside a single line.
 */
package com.announcement.server.protocol; // Puts this file inside the server protocol folder.

import com.announcement.server.model.Announcement; // Server-side announcement data model.

import java.nio.charset.StandardCharsets; // Forces UTF-8 character encoding.
import java.security.MessageDigest; // Computes cryptographic hashes like SHA-256.
import java.security.NoSuchAlgorithmException; // Checked error if a hash algorithm is missing.
import java.util.Base64; // Encodes and decodes text safely for single-line transport.

public final class MessageProtocol { // Shared wire-format helpers for commands, responses, broadcasts, and hashing.

    // Message types (commands, responses and broadcasts)
    public static final String LOGIN = "LOGIN"; // Admin sign-in command.
    public static final String POST = "POST"; // Create a new announcement command.
    public static final String EDIT = "EDIT"; // Update an existing announcement command.
    public static final String DELETE = "DELETE"; // Remove an announcement command.
    public static final String LIST = "LIST"; // Request announcements command.
    public static final String BROADCAST = "BROADCAST"; // Server-to-Client real-time push message.
    public static final String PING = "PING"; // Connection keep-alive / health check.
    public static final String ACK = "ACK"; // Reply confirming a command succeeded or failed.
    public static final String DISCONNECT = "DISCONNECT"; // Polite disconnect command.

    // Acknowledgement statuses
    public static final String OK = "OK"; // Indicates the command succeeded.
    public static final String ERROR = "ERROR"; // Indicates the command was rejected or failed.

    // Broadcast actions
    public static final String CREATED = "CREATED"; // A new announcement was posted.
    public static final String UPDATED = "UPDATED"; // An existing announcement was edited.
    public static final String DELETED = "DELETED"; // An announcement was deleted.

    public static final String SEP = "|"; // Pipe delimiter separating fields on a protocol line.

    private MessageProtocol() { // Private constructor so no one instantiates this utility class.
        // Utility class - prevent instantiation. // All methods and constants are static.
    }

    /** Encodes one field value as Base64 (UTF-8). */
    public static String encodeField(String value) { // Converts plain text into safe single-line Base64.
        if (value == null) { // Treat missing text as empty.
            value = ""; // Avoids null pointer errors.
        }
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)); // Encodes UTF-8 bytes to Base64.
    }

    /** Decodes one Base64 field value back to plain UTF-8 text. */
    public static String decodeField(String value) { // Converts a Base64 field back into readable text.
        if (value == null || value.isEmpty()) { // Empty field stays empty.
            return ""; // Safe empty string.
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8); // Decodes Base64 to UTF-8 string.
    }

    /**
- Builds one protocol line. The fields passed here must already be encoded
- (or be trusted plain values such as request ids).
     */
    public static String build(String type, String requestId, String... encodedFields) { // Joins message type, request ID, and fields with `|`.
        StringBuilder sb = new StringBuilder(type).append(SEP).append(requestId); // Starts with `TYPE|requestId`.
        for (String field : encodedFields) { // Appends each remaining field in order.
            sb.append(SEP).append(field); // Adds `|` before the next field.
        }
        return sb.toString(); // Returns the complete wire line.
    }

    /** Splits a protocol line on "|" while keeping empty trailing fields. */
    public static String[] split(String line) { // Breaks a received protocol line into its parts.
        return line.split("\\|", -1); // Escapes `|` for regex and preserves empty trailing tokens.
    }

    /** Lower-case hex SHA-256 hash, used for checking the admin password. */
    public static String sha256(String text) { // Hashes a password so plain text is never stored or compared directly.
        try { // Guards hash algorithm lookup.
            MessageDigest digest = MessageDigest.getInstance("SHA-256"); // Gets the SHA-256 digest engine.
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8)); // Computes raw hash bytes.
            StringBuilder sb = new StringBuilder(); // Builds the hex string.
            for (byte b : hash) { // Converts each byte into two hex characters.
                sb.append(String.format("%02x", b)); // Lowercase hexadecimal formatting.
            }
            return sb.toString(); // Returns the final hex digest.
        } catch (NoSuchAlgorithmException e) { // Should not happen on standard JVMs.
            throw new IllegalStateException("SHA-256 is not available", e); // Fails fast with context.
        }
    }

    /**
- Serializes an announcement into a compact record. Each text field is
- Base64-encoded, numeric fields are plain numbers, fields are comma
- separated. Base64 output never contains a comma, so splitting is safe.
     */
    public static String encodeAnnouncement(Announcement a) { // Packs one `Announcement` into a single comma-separated string.
        return encodeField(a.getId()) // Encoded ID.
                + "," + encodeField(a.getTitle()) // Encoded headline.
                + "," + encodeField(a.getMessage()) // Encoded multi-line message.
                + "," + a.getCreatedAt() // Plain creation timestamp.
                + "," + encodeField(a.getDuration()) // Encoded duration label.
                + "," + a.getExpiresAt(); // Plain expiration timestamp.
    }

    /** Rebuilds an announcement from the record produced by encodeAnnouncement. */
    public static Announcement decodeAnnouncement(String record) { // Unpacks a comma-separated record back into an `Announcement`.
        String[] parts = record.split(",", -1); // Splits into the 6 expected fields.
        if (parts.length < 6) { // Rejects truncated or malformed records.
            throw new IllegalArgumentException("Invalid announcement record"); // Signals bad input.
        }
        return new Announcement( // Constructs the restored `Announcement` object.
                decodeField(parts[0]), // ID.
                decodeField(parts[1]), // Title.
                decodeField(parts[2]), // Message.
                Long.parseLong(parts[3]), // Created-at timestamp.
                decodeField(parts[4]), // Duration label.
                Long.parseLong(parts[5])); // Expiration timestamp.
    }
}