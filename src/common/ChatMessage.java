package common;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ChatMessage - Represents a single message in the chat system.
 * Used for in-memory representation and chat history storage.
 */
public class ChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public enum Type {
        BROADCAST,   // public message to all
        PRIVATE,     // PM between two users
        ROOM,        // message in a specific room
        SYSTEM,      // server/system notification
        FILE         // file transfer notification
    }

    private final String sender;
    private final String target;       // null for broadcast, username for PM, room name for ROOM
    private final String content;
    private final Type type;
    private final LocalDateTime timestamp;
    private final String room;

    // ─── Constructors ────────────────────────────────────────────────────────────

    public ChatMessage(String sender, String content, Type type) {
        this(sender, null, null, content, type);
    }

    public ChatMessage(String sender, String target, String room, String content, Type type) {
        this.sender    = sender;
        this.target    = target;
        this.room      = room;
        this.content   = content;
        this.type      = type;
        this.timestamp = LocalDateTime.now();
    }

    // ─── Getters ─────────────────────────────────────────────────────────────────

    public String getSender()    { return sender; }
    public String getTarget()    { return target; }
    public String getContent()   { return content; }
    public Type   getType()      { return type; }
    public String getRoom()      { return room; }
    public LocalDateTime getTimestamp() { return timestamp; }

    public String getFormattedTimestamp() {
        return timestamp.format(DISPLAY_FMT);
    }

    public String getTimeOnly() {
        return timestamp.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    // ─── File-serialization format ────────────────────────────────────────────────

    /**
     * Serialize to a single line for log file storage.
     */
    public String toLogLine() {
        return String.format("[%s] [%s] %s -> %s: %s",
                getFormattedTimestamp(),
                type.name(),
                sender,
                (target != null ? target : (room != null ? "#" + room : "ALL")),
                content);
    }

    @Override
    public String toString() {
        return toLogLine();
    }
}
