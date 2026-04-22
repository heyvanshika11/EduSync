package common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * MessageProtocol - Defines the text-based wire protocol used between
 * server and clients. All messages are pipe-delimited strings.
 *
 * Client → Server commands:
 *   LOGIN|username
 *   MSG|message
 *   PM|target|message
 *   ROOM_MSG|room|message
 *   JOIN_ROOM|room
 *   LEAVE_ROOM|room
 *   TYPING|target|1 or 0
 *   FILE|target|filename|size|base64data
 *   LOGOUT
 *   GET_USERS
 *   GET_ROOMS
 *
 * Server → Client events:
 *   MSG|sender|message|timestamp
 *   PM|sender|target|message|timestamp
 *   ROOM_MSG|sender|room|message|timestamp
 *   TYPING|sender|target|1 or 0
 *   FILE|sender|target|filename|size|base64data
 *   JOIN|username|timestamp
 *   LEAVE|username|timestamp
 *   USERLIST|user1,user2,...
 *   ROOMLIST|room1[n],room2[n],...
 *   ERROR|message
 *   SUCCESS|message
 *   SERVER_MSG|message|timestamp
 */
public class MessageProtocol {

    public static final String DELIMITER = "|";
    private static final String TS_FORMAT = "HH:mm:ss";

    // ─── Message Type Constants ─────────────────────────────────────────────────
    public static final String TYPE_LOGIN      = "LOGIN";
    public static final String TYPE_MSG        = "MSG";
    public static final String TYPE_PM         = "PM";
    public static final String TYPE_ROOM_MSG   = "ROOM_MSG";
    public static final String TYPE_JOIN_ROOM  = "JOIN_ROOM";
    public static final String TYPE_LEAVE_ROOM = "LEAVE_ROOM";
    public static final String TYPE_TYPING     = "TYPING";
    public static final String TYPE_FILE       = "FILE";
    public static final String TYPE_LOGOUT     = "LOGOUT";
    public static final String TYPE_GET_USERS  = "GET_USERS";
    public static final String TYPE_GET_ROOMS  = "GET_ROOMS";
    public static final String TYPE_JOIN       = "JOIN";
    public static final String TYPE_LEAVE      = "LEAVE";
    public static final String TYPE_USERLIST   = "USERLIST";
    public static final String TYPE_ROOMLIST   = "ROOMLIST";
    public static final String TYPE_ERROR      = "ERROR";
    public static final String TYPE_SUCCESS    = "SUCCESS";
    public static final String TYPE_SERVER_MSG = "SERVER_MSG";

    // ─── Timestamp helper ───────────────────────────────────────────────────────
    public static String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(TS_FORMAT));
    }

    // ─── Server-side formatters ─────────────────────────────────────────────────

    public static String formatBroadcast(String sender, String message) {
        return TYPE_MSG + DELIMITER + sender + DELIMITER + escape(message) + DELIMITER + timestamp();
    }

    public static String formatPrivate(String sender, String target, String message) {
        return TYPE_PM + DELIMITER + sender + DELIMITER + target + DELIMITER + escape(message) + DELIMITER + timestamp();
    }

    public static String formatRoomMessage(String sender, String room, String message) {
        return TYPE_ROOM_MSG + DELIMITER + sender + DELIMITER + room + DELIMITER + escape(message) + DELIMITER + timestamp();
    }

    public static String formatTyping(String sender, String target, boolean typing) {
        return TYPE_TYPING + DELIMITER + sender + DELIMITER + target + DELIMITER + (typing ? "1" : "0");
    }

    public static String formatJoin(String username) {
        return TYPE_JOIN + DELIMITER + username + DELIMITER + timestamp();
    }

    public static String formatLeave(String username) {
        return TYPE_LEAVE + DELIMITER + username + DELIMITER + timestamp();
    }

    public static String formatUserList(String csv) {
        return TYPE_USERLIST + DELIMITER + csv;
    }

    public static String formatRoomList(String csv) {
        return TYPE_ROOMLIST + DELIMITER + csv;
    }

    public static String formatError(String message) {
        return TYPE_ERROR + DELIMITER + escape(message);
    }

    public static String formatSuccess(String message) {
        return TYPE_SUCCESS + DELIMITER + escape(message);
    }

    public static String formatServerMsg(String message) {
        return TYPE_SERVER_MSG + DELIMITER + escape(message) + DELIMITER + timestamp();
    }

    public static String formatFile(String sender, String target, String filename, long size, String base64data) {
        return TYPE_FILE + DELIMITER + sender + DELIMITER + target + DELIMITER
                + filename + DELIMITER + size + DELIMITER + base64data;
    }

    // ─── Client-side builders ────────────────────────────────────────────────────

    public static String buildLogin(String username, String role, String roomCode) {
        return TYPE_LOGIN + DELIMITER + username + DELIMITER + role + DELIMITER + roomCode;
    }

    public static String buildMsg(String message) {
        return TYPE_MSG + DELIMITER + escape(message);
    }

    public static String buildPM(String target, String message) {
        return TYPE_PM + DELIMITER + target + DELIMITER + escape(message);
    }

    public static String buildRoomMsg(String room, String message) {
        return TYPE_ROOM_MSG + DELIMITER + room + DELIMITER + escape(message);
    }

    public static String buildJoinRoom(String room) {
        return TYPE_JOIN_ROOM + DELIMITER + room;
    }

    public static String buildLeaveRoom(String room) {
        return TYPE_LEAVE_ROOM + DELIMITER + room;
    }

    public static String buildTyping(String target, boolean typing) {
        return TYPE_TYPING + DELIMITER + target + DELIMITER + (typing ? "1" : "0");
    }

    public static String buildLogout() {
        return TYPE_LOGOUT;
    }

    public static String buildGetUsers() {
        return TYPE_GET_USERS;
    }

    public static String buildGetRooms() {
        return TYPE_GET_ROOMS;
    }

    // ─── Parsing ─────────────────────────────────────────────────────────────────

    public static String[] parse(String raw) {
        return raw.split("\\" + DELIMITER, -1);
    }

    public static String getType(String raw) {
        int idx = raw.indexOf(DELIMITER);
        return idx == -1 ? raw : raw.substring(0, idx);
    }

    // ─── Escaping ─────────────────────────────────────────────────────────────────

    private static String escape(String text) {
        if (text == null) return "";
        return text.replace(DELIMITER, "\\|").replace("\n", "\\n");
    }

    public static String unescape(String text) {
        if (text == null) return "";
        return text.replace("\\|", DELIMITER).replace("\\n", "\n");
    }
}
