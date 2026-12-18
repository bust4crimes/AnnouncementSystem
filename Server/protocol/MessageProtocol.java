/*
 * MessageProtocol.java
 * One consistent, line-based text protocol shared by Server, Admin and Client.
 *
 * Format of every line:   TYPE|requestId|field1|field2|...
 * Every field value is Base64-encoded UTF-8 so that spaces, delimiters and
 * multiline messages travel safely inside a single line.
 */
package com.announcement.server.protocol;

import com.announcement.server.model.Announcement;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public final class MessageProtocol {

    // Message types (commands, responses and broadcasts)
    public static final String LOGIN = "LOGIN";
    public static final String POST = "POST";
    public static final String EDIT = "EDIT";
    public static final String DELETE = "DELETE";
    public static final String LIST = "LIST";
    public static final String BROADCAST = "BROADCAST";
    public static final String PING = "PING";
    public static final String ACK = "ACK";
    public static final String DISCONNECT = "DISCONNECT";

    // Acknowledgement statuses
    public static final String OK = "OK";
    public static final String ERROR = "ERROR";

    // Broadcast actions
    public static final String CREATED = "CREATED";
    public static final String UPDATED = "UPDATED";
    public static final String DELETED = "DELETED";

    public static final String SEP = "|";

    private MessageProtocol() {
        // Utility class - prevent instantiation.
    }

    /** Encodes one field value as Base64 (UTF-8). */
    public static String encodeField(String value) {
        if (value == null) {
            value = "";
        }
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    /** Decodes one Base64 field value back to plain UTF-8 text. */
    public static String decodeField(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    /**
     * Builds one protocol line. The fields passed here must already be encoded
     * (or be trusted plain values such as request ids).
     */
    public static String build(String type, String requestId, String... encodedFields) {
        StringBuilder sb = new StringBuilder(type).append(SEP).append(requestId);
        for (String field : encodedFields) {
            sb.append(SEP).append(field);
        }
        return sb.toString();
    }

    /** Splits a protocol line on "|" while keeping empty trailing fields. */
    public static String[] split(String line) {
        return line.split("\\|", -1);
    }

    /** Lower-case hex SHA-256 hash, used for checking the admin password. */
    public static String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /**
     * Serializes an announcement into a compact record. Each text field is
     * Base64-encoded, numeric fields are plain numbers, fields are comma
     * separated. Base64 output never contains a comma, so splitting is safe.
     */
    public static String encodeAnnouncement(Announcement a) {
        return encodeField(a.getId())
                + "," + encodeField(a.getTitle())
                + "," + encodeField(a.getMessage())
                + "," + a.getCreatedAt()
                + "," + encodeField(a.getDuration())
                + "," + a.getExpiresAt();
    }

    /** Rebuilds an announcement from the record produced by encodeAnnouncement. */
    public static Announcement decodeAnnouncement(String record) {
        String[] parts = record.split(",", -1);
        if (parts.length < 6) {
            throw new IllegalArgumentException("Invalid announcement record");
        }
        return new Announcement(
                decodeField(parts[0]),
                decodeField(parts[1]),
                decodeField(parts[2]),
                Long.parseLong(parts[3]),
                decodeField(parts[4]),
                Long.parseLong(parts[5]));
    }
}
