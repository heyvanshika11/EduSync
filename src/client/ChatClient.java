package client;

import common.MessageProtocol;

import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * ChatClient - Handles all networking for the client side.
 * Runs a background listener thread that pushes incoming messages
 * to registered callback handlers (used by the GUI).
 */
public class ChatClient {

    private final String host;
    private final int    port;

    private Socket       socket;
    private PrintWriter  writer;
    private BufferedReader reader;

    private volatile boolean connected = false;
    private String username;

    // Callbacks injected by the GUI
    private Consumer<String[]> onMessage;        // raw parsed parts
    private Runnable           onDisconnect;

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    // ─── Callbacks setup ─────────────────────────────────────────────────────────

    public void setOnMessage(Consumer<String[]> onMessage) {
        this.onMessage = onMessage;
    }

    public void setOnDisconnect(Runnable onDisconnect) {
        this.onDisconnect = onDisconnect;
    }

    // ─── Connection ───────────────────────────────────────────────────────────────

    /**
     * Connect to the server and attempt login with the given username.
     * @return null on success, or an error message string.
     */
    public String connect(String username, String role, String roomCode) {
        try {
            socket = new Socket(host, port);
            socket.setKeepAlive(true);
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            connected = true;
            this.username = username;

            // Send login command with role and roomCode
            writer.println(MessageProtocol.buildLogin(username, role, roomCode));

            // Start background listener thread
            Thread listenerThread = new Thread(this::listenLoop, "ClientListener-" + username);
            listenerThread.setDaemon(true);
            listenerThread.start();

            return null; // success
        } catch (IOException e) {
            return "Cannot connect to server: " + e.getMessage();
        }
    }

    // ─── Listener loop ────────────────────────────────────────────────────────────

    private void listenLoop() {
        try {
            String line;
            while (connected && (line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] parts = MessageProtocol.parse(line);
                if (onMessage != null) onMessage.accept(parts);
            }
        } catch (IOException e) {
            if (connected) {
                System.err.println("Connection lost: " + e.getMessage());
            }
        } finally {
            connected = false;
            if (onDisconnect != null) onDisconnect.run();
        }
    }

    // ─── Send helpers (GUI calls these) ──────────────────────────────────────────

    public void sendBroadcast(String message) {
        send(MessageProtocol.buildMsg(message));
    }

    public void sendPrivate(String target, String message) {
        send(MessageProtocol.buildPM(target, message));
    }

    public void sendRoomMessage(String room, String message) {
        send(MessageProtocol.buildRoomMsg(room, message));
    }

    public void joinRoom(String room) {
        send(MessageProtocol.buildJoinRoom(room));
    }

    public void leaveRoom(String room) {
        send(MessageProtocol.buildLeaveRoom(room));
    }

    public void sendTyping(String target, boolean typing) {
        send(MessageProtocol.buildTyping(target, typing));
    }

    public void requestUserList() {
        send(MessageProtocol.buildGetUsers());
    }

    public void requestRoomList() {
        send(MessageProtocol.buildGetRooms());
    }

    /**
     * Send a file to a specific user (or "ALL" for broadcast).
     */
    public void sendFile(String target, String filename, long size, String base64data) {
        String msg = MessageProtocol.TYPE_FILE + MessageProtocol.DELIMITER
                + target + MessageProtocol.DELIMITER
                + filename + MessageProtocol.DELIMITER
                + size + MessageProtocol.DELIMITER
                + base64data;
        send(msg);
    }

    public void logout() {
        send(MessageProtocol.buildLogout());
        disconnect();
    }

    // ─── Internals ────────────────────────────────────────────────────────────────

    private synchronized void send(String message) {
        if (connected && writer != null) {
            writer.println(message);
        }
    }

    public void disconnect() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }

    // ─── Getters ─────────────────────────────────────────────────────────────────

    public boolean isConnected() { return connected; }
    public String  getUsername() { return username; }
    public String  getHost()     { return host; }
    public int     getPort()     { return port; }
}
