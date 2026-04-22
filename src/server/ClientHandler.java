package server;

import common.MessageProtocol;

import java.io.*;
import java.net.Socket;
import java.util.*;
import java.util.Base64;

/**
 * ClientHandler - Runs in its own thread and manages a single client's
 * socket connection: reads commands, dispatches them, and sends responses.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServerLogger logger;

    private BufferedReader reader;
    private PrintWriter   writer;

    private String username;
    private String role;
    private boolean authenticated = false;

    // Chat history writer per user
    private PrintWriter historyWriter;
    private static final String HISTORY_DIR = "logs/history/";

    public ClientHandler(Socket socket, ServerLogger logger) {
        this.socket = socket;
        this.logger = logger;
    }

    @Override
    public void run() {
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

            String line;
            while ((line = reader.readLine()) != null) {
                handleMessage(line.trim());
            }
        } catch (IOException e) {
            if (authenticated) {
                logger.log("INFO", "Connection lost for: " + username);
            }
        } finally {
            disconnect();
        }
    }

    // ─── Message dispatcher ───────────────────────────────────────────────────────

    private void handleMessage(String raw) {
        if (raw.isEmpty()) return;
        String type = MessageProtocol.getType(raw);
        String[] parts = MessageProtocol.parse(raw);

        switch (type) {
            case MessageProtocol.TYPE_LOGIN      -> handleLogin(parts);
            case MessageProtocol.TYPE_MSG        -> handleBroadcast(parts);
            case MessageProtocol.TYPE_PM         -> handlePrivate(parts);
            case MessageProtocol.TYPE_ROOM_MSG   -> handleRoomMessage(parts);
            case MessageProtocol.TYPE_JOIN_ROOM  -> handleJoinRoom(parts);
            case MessageProtocol.TYPE_LEAVE_ROOM -> handleLeaveRoom(parts);
            case MessageProtocol.TYPE_TYPING     -> handleTyping(parts);
            case MessageProtocol.TYPE_FILE       -> handleFileTransfer(parts);
            case MessageProtocol.TYPE_GET_USERS  -> sendUserList();
            case MessageProtocol.TYPE_GET_ROOMS  -> sendRoomList();
            case MessageProtocol.TYPE_LOGOUT     -> disconnect();
            default -> sendMessage(MessageProtocol.formatError("Unknown command: " + type));
        }
    }

    // ─── Handlers ────────────────────────────────────────────────────────────────

    private void handleLogin(String[] parts) {
        if (parts.length < 3) {
            sendMessage(MessageProtocol.formatError("Usage: LOGIN|username|role|[roomCode]"));
            return;
        }
        String requestedName = parts[1].trim();
        String requestedRole = parts[2].trim();
        String requestedRoomCode = parts.length > 3 ? parts[3].trim() : "";

        // Validation
        if (requestedName.isEmpty() || requestedName.length() > 20) {
            sendMessage(MessageProtocol.formatError("Username must be 1–20 characters."));
            return;
        }
        if (!requestedName.matches("[A-Za-z0-9_]+")) {
            sendMessage(MessageProtocol.formatError("Username may only contain letters, digits, and underscores."));
            return;
        }

        if (!ChatServer.registerClient(requestedName, this)) {
            sendMessage(MessageProtocol.formatError("Username '" + requestedName + "' is already taken."));
            return;
        }

        this.username      = requestedName;
        this.role          = requestedRole;
        this.authenticated = true;

        // Open user history file
        openHistoryFile();

        // ── Room Code Logic ──────────────────────────────────────────
        String welcomeMsg = "Welcome, " + username + " (" + role + ")!";
        if (role.equalsIgnoreCase("Teacher")) {
            // Generate a unique 6-digit PIN: XXX-XXX
            Random rand = new Random();
            String pin = String.format("%03d-%03d", rand.nextInt(1000), rand.nextInt(1000));
            String autoRoom = "Class_" + pin;
            
            // Create and join this room automatically
            ChatServer.joinRoom(username, autoRoom);
            welcomeMsg += " Your Auto Room Code: " + pin;
            
            // Send special command to UI to show the PIN
            sendMessage("SET_PIN" + MessageProtocol.DELIMITER + pin);
        } else if (role.equalsIgnoreCase("Student") && !requestedRoomCode.isEmpty()) {
            String fullRoom = requestedRoomCode.matches("\\d{3}-\\d{3}") ? "Class_" + requestedRoomCode : requestedRoomCode;
            ChatServer.joinRoom(username, fullRoom);
        }

        // Confirm login to this client
        sendMessage(MessageProtocol.formatSuccess(welcomeMsg));

        // Send current user & room lists
        sendUserList();
        sendRoomList();

        // Notify everyone else
        ChatServer.broadcastToAll("SERVER",
                "✦ " + username + " has joined the chat!", username);

        // Announce join event
        String joinMsg = MessageProtocol.formatJoin(username);
        ChatServer.getActiveClients().forEach((u, h) -> {
            if (!u.equals(username)) h.sendMessage(joinMsg);
        });
    }

    private void handleBroadcast(String[] parts) {
        if (!checkAuth()) return;
        if (parts.length < 2) return;
        String message = MessageProtocol.unescape(parts[1]);
        appendHistory("ALL", message);
        ChatServer.broadcastToAll(username, message, null);
    }

    private void handlePrivate(String[] parts) {
        if (!checkAuth()) return;
        if (parts.length < 3) {
            sendMessage(MessageProtocol.formatError("Usage: PM|target|message"));
            return;
        }
        String target  = parts[1].trim();
        String message = MessageProtocol.unescape(parts[2]);

        if (target.equals(username)) {
            sendMessage(MessageProtocol.formatError("You cannot send a PM to yourself."));
            return;
        }
        boolean ok = ChatServer.sendPrivateMessage(username, target, message);
        if (!ok) {
            sendMessage(MessageProtocol.formatError("User '" + target + "' is not online."));
        } else {
            appendHistory("@" + target, message);
        }
    }

    private void handleRoomMessage(String[] parts) {
        if (!checkAuth()) return;
        if (parts.length < 3) return;
        String room    = parts[1].trim();
        String message = MessageProtocol.unescape(parts[2]);
        appendHistory("#" + room, message);
        ChatServer.broadcastToRoom(username, room, message);
    }

    private void handleJoinRoom(String[] parts) {
        if (!checkAuth()) return;
        if (parts.length < 2) return;
        String room = parts[1].trim();
        ChatServer.joinRoom(username, room);
        sendMessage(MessageProtocol.formatSuccess("Joined room: " + room));
        sendRoomList();
        ChatServer.broadcastToRoom("SERVER", room,
                "✦ " + username + " joined the room.");
        // Broadcast updated room list to all
        String rl = MessageProtocol.formatRoomList(ChatServer.getRoomList());
        ChatServer.getActiveClients().values().forEach(h -> h.sendMessage(rl));
    }

    private void handleLeaveRoom(String[] parts) {
        if (!checkAuth()) return;
        if (parts.length < 2) return;
        String room = parts[1].trim();
        ChatServer.leaveRoom(username, room);
        sendMessage(MessageProtocol.formatSuccess("Left room: " + room));
        sendRoomList();
        ChatServer.broadcastToRoom("SERVER", room,
                "✦ " + username + " left the room.");
    }

    private void handleTyping(String[] parts) {
        if (!checkAuth()) return;
        if (parts.length < 3) return;
        String target  = parts[1].trim();
        boolean typing = "1".equals(parts[2].trim());
        ChatServer.sendTypingIndicator(username, target, typing);
    }

    private void handleFileTransfer(String[] parts) {
        if (!checkAuth()) return;
        // FILE|target|filename|size|base64data
        if (parts.length < 5) {
            sendMessage(MessageProtocol.formatError("Malformed FILE command."));
            return;
        }
        String target   = parts[1].trim();
        String filename = parts[2].trim();
        long   size     = 0;
        try { size = Long.parseLong(parts[3].trim()); } catch (NumberFormatException ignored) {}
        String base64   = parts[4];

        // Save to server's shared-files directory
        saveReceivedFile(filename, base64);

        logger.log("FILE", username + " -> " + target + " : " + filename + " (" + size + " bytes)");

        if ("ALL".equals(target)) {
            // broadcast file to everyone
            String msg = MessageProtocol.formatFile(username, target, filename, size, base64);
            ChatServer.getActiveClients().forEach((u, h) -> {
                if (!u.equals(username)) h.sendMessage(msg);
            });
        } else {
            boolean ok = sendFileToUser(target, username, filename, size, base64);
            if (!ok) sendMessage(MessageProtocol.formatError("User '" + target + "' is not online."));
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────────

    private boolean sendFileToUser(String target, String sender, String filename, long size, String data) {
        ClientHandler h = ChatServer.getActiveClients().get(target);
        if (h == null) return false;
        h.sendMessage(MessageProtocol.formatFile(sender, target, filename, size, data));
        return true;
    }

    private void saveReceivedFile(String filename, String base64) {
        File dir = new File("files/received/");
        if (!dir.exists()) dir.mkdirs();
        try {
            byte[] decoded = Base64.getDecoder().decode(base64);
            File   out     = new File(dir, filename);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(decoded);
            }
        } catch (Exception e) {
            logger.log("ERROR", "Could not save file " + filename + ": " + e.getMessage());
        }
    }

    private void sendUserList() {
        sendMessage(MessageProtocol.formatUserList(ChatServer.getUserList()));
    }

    private void sendRoomList() {
        sendMessage(MessageProtocol.formatRoomList(ChatServer.getRoomList()));
    }

    private boolean checkAuth() {
        if (!authenticated) {
            sendMessage(MessageProtocol.formatError("You must log in first."));
            return false;
        }
        return true;
    }

    public synchronized void sendMessage(String message) {
        if (writer != null) writer.println(message);
    }

    // ─── Chat history ─────────────────────────────────────────────────────────────

    private void openHistoryFile() {
        File dir = new File(HISTORY_DIR);
        if (!dir.exists()) dir.mkdirs();
        try {
            String path = HISTORY_DIR + username + "_history.log";
            historyWriter = new PrintWriter(new FileWriter(path, true), true);
        } catch (IOException e) {
            logger.log("ERROR", "Cannot open history file for " + username);
        }
    }

    private void appendHistory(String target, String message) {
        if (historyWriter != null) {
            String line = String.format("[%s] [%s -> %s] %s",
                    MessageProtocol.timestamp(), username, target, message);
            historyWriter.println(line);
        }
    }

    // ─── Disconnect ───────────────────────────────────────────────────────────────

    private void disconnect() {
        if (authenticated) {
            ChatServer.removeClient(username);

            // Notify remaining clients
            ChatServer.broadcastToAll("SERVER",
                    "✦ " + username + " has left the chat.", username);

            String leaveMsg = MessageProtocol.formatLeave(username);
            ChatServer.getActiveClients().values().forEach(h -> h.sendMessage(leaveMsg));

            // Updated user list broadcast
            String ul = MessageProtocol.formatUserList(ChatServer.getUserList());
            ChatServer.getActiveClients().values().forEach(h -> h.sendMessage(ul));
        }
        if (historyWriter != null) historyWriter.close();
        try { if (!socket.isClosed()) socket.close(); } catch (IOException ignored) {}
        authenticated = false;
    }
}
