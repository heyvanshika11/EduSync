package client;

import common.*;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.Base64;
import java.util.List;

import static client.LoginDialog.*;

/**
 * ChatClientGUI – The main application window.
 *
 * Layout:
 *  ┌──────────────────────────────────────────────────┐
 *  │  Header bar  (logo | status | username | logout) │
 *  ├──────────────────┬───────────────────────────────┤
 *  │  UserListPanel   │  JTabbedPane of ChatPanels    │
 *  │  (rooms + users) │  (General / PMs / Rooms)      │
 *  └──────────────────┴───────────────────────────────┘
 */
public class ChatClientGUI extends JFrame implements
        ChatPanel.MessageSendListener,
        UserListPanel.UserActionListener {

    // ─── Networking ───────────────────────────────────────────────────────────
    private ChatClient client;
    private ChatHistoryManager historyManager;

    // ─── UI components ────────────────────────────────────────────────────────
    private JLabel  statusDot;
    private JLabel  statusText;
    private JLabel  usernameLabel;
    private JTabbedPane tabbedPane;
    private UserListPanel userListPanel;

    // Tab tracking: contextName -> ChatPanel
    private final Map<String, ChatPanel> chatPanels = new LinkedHashMap<>();

    // Notification badge counts per tab
    private final Map<String, Integer> unreadCounts = new HashMap<>();

    // ─── Constructor ──────────────────────────────────────────────────────────

    public ChatClientGUI() {
        setTitle("EduSync – Offline Socket Messenger");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        setPreferredSize(new Dimension(1100, 720));

        // Global dark look
        applyDarkLAF();

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { confirmLogout(); }
        });

        buildUI();
        pack();
        setLocationRelativeTo(null);
    }

    // ─── UI Construction ──────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG_DARK);

        // Header
        root.add(buildHeader(), BorderLayout.NORTH);

        // Body: sidebar + tabs
        JSplitPane body = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        body.setDividerSize(1);
        body.setDividerLocation(210);
        body.setBackground(BORDER_COLOR);
        body.setBorder(BorderFactory.createEmptyBorder());
        body.setResizeWeight(0.0);

        // Sidebar
        userListPanel = new UserListPanel(""); // will update after login
        userListPanel.setBackground(BG_PANEL);
        userListPanel.setListener(this);

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(BG_PANEL);
        sidebar.setBorder(new MatteBorder(0, 0, 0, 1, BORDER_COLOR));
        sidebar.add(userListPanel, BorderLayout.CENTER);
        body.setLeftComponent(sidebar);

        // Tab pane
        tabbedPane = createStyledTabbedPane();
        body.setRightComponent(tabbedPane);

        root.add(body, BorderLayout.CENTER);

        // Status bar
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 0)) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(25, 20, 60),
                        getWidth(), 0, new Color(45, 35, 100));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        header.setPreferredSize(new Dimension(0, 56));
        header.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_COLOR));

        // Left: logo + app name
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);

        JLabel logo = new JLabel("💬");
        logo.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
        JLabel appName = new JLabel("EduSync Pro");
        appName.setFont(new Font("Segoe UI", Font.BOLD, 22));
        appName.setForeground(Color.WHITE);
        JLabel version = new JLabel("Enterprise Edition");
        version.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        version.setForeground(new Color(150, 160, 220));
        version.setBorder(new EmptyBorder(6, 0, 0, 0));

        left.add(logo);
        left.add(appName);
        left.add(version);
        header.add(left, BorderLayout.WEST);

        // Center: connection status
        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        center.setOpaque(false);
        statusDot  = new JLabel("●");
        statusDot.setFont(new Font("Segoe UI", Font.BOLD, 14));
        statusDot.setForeground(new Color(100, 100, 150));
        statusText = new JLabel("Not connected");
        statusText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusText.setForeground(new Color(150, 150, 200));
        center.add(statusDot);
        center.add(statusText);
        header.add(center, BorderLayout.CENTER);

        // Right: username + logout
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        usernameLabel = new JLabel("Not logged in");
        usernameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        usernameLabel.setForeground(new Color(200, 200, 255));

        JButton logoutBtn = new JButton("Logout") {
            boolean hov = false;
            { addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e){ hov=true; repaint(); }
                public void mouseExited(MouseEvent e) { hov=false; repaint(); }
            }); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hov ? new Color(200, 60, 60) : ERROR_COLOR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                String t = getText();
                g2.drawString(t, (getWidth()-fm.stringWidth(t))/2,
                        (getHeight()-fm.getHeight())/2+fm.getAscent());
                g2.dispose();
            }
        };
        logoutBtn.setPreferredSize(new Dimension(76, 32));
        logoutBtn.setContentAreaFilled(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> confirmLogout());

        right.add(usernameLabel);
        right.add(logoutBtn);
        header.add(right, BorderLayout.EAST);

        return header;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        bar.setBackground(new Color(15, 15, 25));
        bar.setBorder(new MatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JLabel hint = new JLabel("  ⚡ System Live  |  Classroom Connected  |  Port: 5000  |  v2.1.0-stable");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hint.setForeground(TEXT_SECONDARY);
        bar.add(hint);
        return bar;
    }

    private JTabbedPane createStyledTabbedPane() {
        JTabbedPane tp = new JTabbedPane(JTabbedPane.TOP) {
            @Override public void updateUI() {
                super.updateUI();
                setBackground(BG_DARK);
                setForeground(TEXT_PRIMARY);
            }
        };
        tp.setBackground(BG_DARK);
        tp.setForeground(TEXT_PRIMARY);
        tp.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tp.setBorder(BorderFactory.createEmptyBorder());
        return tp;
    }

    // ─── Connect & Login ──────────────────────────────────────────────────────

    public void showLoginAndConnect() {
        LoginDialog dialog = new LoginDialog(this);
        dialog.setVisible(true);

        if (!dialog.isConfirmed()) {
            // User closed dialog without connecting
            System.exit(0);
        }

        String host     = dialog.getHost();
        int    port     = dialog.getPort();
        String username = dialog.getUsername();
        String role     = dialog.getRole();
        String roomCode = dialog.getRoomCode();

        // Update UI title immediately
        setTitle("EduSync [" + role + "] – " + username + " @ " + host + ":" + port);

        // Create client
        client = new ChatClient(host, port);
        client.setOnMessage(this::handleIncoming);
        client.setOnDisconnect(this::handleDisconnect);

        // Attempt connection (show spinner or status)
        setStatus(false, "Connecting to " + host + ":" + port + "...");

        String error = client.connect(username, role, roomCode);
        if (error != null) {
            JOptionPane.showMessageDialog(this,
                    "Connection failed:\n" + error,
                    "Connection Error", JOptionPane.ERROR_MESSAGE);
            showLoginAndConnect(); // retry
            return;
        }

        // ── Post-connect setup ─────────────────────────────────────────────────
        historyManager = new ChatHistoryManager(username);

        // Update user list panel
        userListPanel = rebuildSidebar(username);

        // Open Room Tab initially if Student
        if (role.equals("Student") && !roomCode.isEmpty()) {
            String fullRoom = roomCode.matches("\\d{3}-\\d{3}") ? "Class_" + roomCode : roomCode;
            openChatTab(ChatPanel.Mode.ROOM, fullRoom);
            loadHistoryIntoPanel(historyManager.loadToday(), fullRoom);
        }

        // Update header
        SwingUtilities.invokeLater(() -> {
            usernameLabel.setText("  " + username + "  ");
            setStatus(true, "Connected as " + username);
        });
    }

    /** Rebuild the sidebar with correct username after login */
    private UserListPanel rebuildSidebar(String username) {
        JSplitPane split = (JSplitPane) ((JPanel)getContentPane()).getComponent(1);
        JPanel sidebar = (JPanel) split.getLeftComponent();
        sidebar.removeAll();
        UserListPanel ulp = new UserListPanel(username);
        ulp.setListener(this);
        ulp.setBackground(BG_PANEL);
        
        // Hide room creation if not a Teacher
        String role = getTitle().contains("[Teacher]") ? "Teacher" : "Student";
        ulp.setTeacherMode(role.equals("Teacher"));

        sidebar.add(ulp, BorderLayout.CENTER);
        sidebar.revalidate();
        sidebar.repaint();
        return ulp;
    }

    // ─── Incoming message dispatcher ──────────────────────────────────────────

    private void handleIncoming(String[] parts) {
        if (parts.length == 0) return;
        String type = parts[0];

        switch (type) {
            case MessageProtocol.TYPE_SUCCESS    -> onSuccess(parts);
            case MessageProtocol.TYPE_ERROR      -> onError(parts);
            case MessageProtocol.TYPE_MSG        -> onBroadcastMsg(parts);
            case MessageProtocol.TYPE_PM         -> onPrivateMsg(parts);
            case MessageProtocol.TYPE_ROOM_MSG   -> onRoomMsg(parts);
            case MessageProtocol.TYPE_JOIN       -> onUserJoin(parts);
            case MessageProtocol.TYPE_LEAVE      -> onUserLeave(parts);
            case MessageProtocol.TYPE_USERLIST   -> onUserList(parts);
            case MessageProtocol.TYPE_ROOMLIST   -> onRoomList(parts);
            case MessageProtocol.TYPE_TYPING     -> onTyping(parts);
            case MessageProtocol.TYPE_SERVER_MSG -> onServerMsg(parts);
            case MessageProtocol.TYPE_FILE       -> onFileReceived(parts);
            case "SET_PIN"                       -> onSetPin(parts);
        }
    }

    // ─── Incoming handlers ────────────────────────────────────────────────────

    private void onSuccess(String[] p) {
        // Ignore – welcome message handled in connection flow
    }

    private void onError(String[] p) {
        String msg = p.length > 1 ? MessageProtocol.unescape(p[1]) : "Unknown error";
        SwingUtilities.invokeLater(() ->
            JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE));
    }

    private void onBroadcastMsg(String[] p) {
        // MSG|sender|content|timestamp
        if (p.length < 4) return;
        String sender  = p[1];
        String content = MessageProtocol.unescape(p[2]);
        String ts      = p[3];

        ChatPanel panel = getOrCreatePanel(ChatPanel.Mode.BROADCAST, "General");
        panel.appendMessage(sender, content, ts, ChatMessage.Type.BROADCAST);
        bumpUnread("General", panel);

        // Save to history
        historyManager.save(new ChatMessage(sender, content, ChatMessage.Type.BROADCAST));
        notify(sender, content);
    }

    private void onSetPin(String[] p) {
        if (p.length < 2) return;
        String pin = p[1];
        String fullRoom = "Class_" + pin;
        SwingUtilities.invokeLater(() -> {
            setTitle(getTitle() + "  |  ROOM CODE: " + pin);
            openChatTab(ChatPanel.Mode.ROOM, fullRoom);
            JOptionPane.showMessageDialog(this,
                    "Share this Room Code with your students: " + pin,
                    "Classroom Ready", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void onPrivateMsg(String[] p) {
        // PM|sender|target|content|timestamp
        if (p.length < 5) return;
        String sender  = p[1];
        String target  = p[2];
        String content = MessageProtocol.unescape(p[3]);
        String ts      = p[4];

        // Determine which tab to use
        String contextName = sender.equals(client.getUsername()) ? target : sender;
        ChatPanel panel = getOrCreatePanel(ChatPanel.Mode.PRIVATE, contextName);
        panel.appendMessage(sender, content, ts, ChatMessage.Type.PRIVATE);
        bumpUnread(contextName, panel);

        historyManager.save(new ChatMessage(sender, target, null, content, ChatMessage.Type.PRIVATE));
        if (!sender.equals(client.getUsername())) notify("PM from " + sender, content);
    }

    private void onRoomMsg(String[] p) {
        // ROOM_MSG|sender|room|content|timestamp
        if (p.length < 5) return;
        String sender  = p[1];
        String room    = p[2];
        String content = MessageProtocol.unescape(p[3]);
        String ts      = p[4];

        ChatPanel panel = getOrCreatePanel(ChatPanel.Mode.ROOM, room);
        panel.appendMessage(sender, content, ts, ChatMessage.Type.ROOM);
        bumpUnread(room, panel);

        historyManager.save(new ChatMessage(sender, null, room, content, ChatMessage.Type.ROOM));
    }

    private void onUserJoin(String[] p) {
        // JOIN|username|timestamp
        if (p.length < 2) return;
        String username = p[1];
        String ts       = p.length > 2 ? p[2] : "";
        userListPanel.markUserOnline(username);
        ChatPanel general = chatPanels.get("General");
        if (general != null) {
            general.appendSystemMessage("✦ " + username + " joined", ts);
        }
        notify("User Online", username + " has joined the chat");
    }

    private void onUserLeave(String[] p) {
        // LEAVE|username|timestamp
        if (p.length < 2) return;
        String username = p[1];
        String ts       = p.length > 2 ? p[2] : "";
        userListPanel.markUserOffline(username);
        ChatPanel general = chatPanels.get("General");
        if (general != null) {
            general.appendSystemMessage("✦ " + username + " left", ts);
        }
    }

    private void onUserList(String[] p) {
        // USERLIST|user1,user2,...
        if (p.length < 2) return;
        String[] users = p[1].isEmpty() ? new String[0] : p[1].split(",");
        userListPanel.setUsers(Arrays.asList(users));
    }

    private void onRoomList(String[] p) {
        // ROOMLIST|room1[n],room2[n],...
        if (p.length < 2) return;
        String[] rooms = p[1].isEmpty() ? new String[0] : p[1].split(",");
        userListPanel.setRooms(Arrays.asList(rooms));
    }

    private void onTyping(String[] p) {
        // TYPING|sender|target|1/0
        if (p.length < 4) return;
        String  sender = p[1];
        boolean typing = "1".equals(p[3]);
        ChatPanel panel = chatPanels.get(sender);
        if (panel != null) panel.showTyping(sender, typing);
    }

    private void onServerMsg(String[] p) {
        // SERVER_MSG|content|timestamp
        if (p.length < 2) return;
        String content = MessageProtocol.unescape(p[1]);
        String ts      = p.length > 2 ? p[2] : "";
        ChatPanel general = chatPanels.get("General");
        if (general != null) general.appendSystemMessage(content, ts);
    }

    private void onFileReceived(String[] p) {
        // FILE|sender|target|filename|size|base64data
        if (p.length < 6) return;
        String sender   = p[1];
        String filename = p[3];
        long   size     = 0;
        try { size = Long.parseLong(p[4]); } catch (NumberFormatException ignored) {}
        String base64   = p[5];

        // Save the received file
        saveIncomingFile(filename, base64);

        // Show in appropriate panel
        String ctx = sender.equals(client.getUsername()) ? "General" : sender;
        ChatPanel panel = chatPanels.get(ctx);
        if (panel != null) {
            final long finalSize = size;
            SwingUtilities.invokeLater(() ->
                panel.appendSystemMessage("📎 " + sender + " sent: " + filename
                        + " (" + formatSize(finalSize) + ")", getCurrentTime()));
        }

        // Prompt user to open/save
        final long displaySize = size;
        SwingUtilities.invokeLater(() -> {
            int choice = JOptionPane.showConfirmDialog(this,
                    sender + " sent you a file: " + filename + " (" + formatSize(displaySize) + ")\n"
                    + "Saved to: files/downloads/" + filename + "\n\nOpen the file?",
                    "File Received", JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                try {
                    Desktop.getDesktop().open(new File("files/downloads/" + filename));
                } catch (IOException e) {
                    JOptionPane.showMessageDialog(this, "Cannot open file: " + e.getMessage());
                }
            }
        });

        notify("File from " + sender, filename);
    }

    // ─── MessageSendListener implementation ───────────────────────────────────

    @Override public void onBroadcast(String message) {
        if (client != null) client.sendBroadcast(message);
    }

    @Override public void onPrivate(String target, String message) {
        if (client != null) client.sendPrivate(target, message);
    }

    @Override public void onRoomMessage(String room, String message) {
        if (client != null) client.sendRoomMessage(room, message);
    }

    @Override public void onTyping(String target, boolean typing) {
        if (client != null) client.sendTyping(target, typing);
    }

    @Override public void onFile(String target, String filename, long size, String base64) {
        if (client != null) client.sendFile(target, filename, size, base64);
    }

    @Override public void onLeaveRoom(String room) {
        if (client != null) {
            client.leaveRoom(room);
            // Close the room tab
            SwingUtilities.invokeLater(() -> {
                ChatPanel panel = chatPanels.remove(room);
                if (panel != null) {
                    int idx = tabbedPane.indexOfComponent(panel);
                    if (idx >= 0) tabbedPane.removeTabAt(idx);
                }
            });
        }
    }

    // ─── UserActionListener implementation ───────────────────────────────────

    @Override public void onOpenPM(String username) {
        openChatTab(ChatPanel.Mode.PRIVATE, username);
    }

    @Override public void onJoinRoom(String room) {
        if (room == null || room.isEmpty()) return;
        
        // If user enters just the PIN (e.g., 123-456), convert to full room nameClass_123-456
        String finalRoom = room;
        if (room.matches("\\d{3}-\\d{3}")) {
            finalRoom = "Class_" + room;
        }

        if (client != null) client.joinRoom(finalRoom);
        openChatTab(ChatPanel.Mode.ROOM, finalRoom);
    }

    // ─── Tab management ───────────────────────────────────────────────────────

    private ChatPanel openChatTab(ChatPanel.Mode mode, String contextName) {
        ChatPanel existing = chatPanels.get(contextName);
        if (existing != null) {
            tabbedPane.setSelectedComponent(existing);
            return existing;
        }
        ChatPanel panel = new ChatPanel(mode, contextName,
                client != null ? client.getUsername() : "");
        panel.setSendListener(this);
        chatPanels.put(contextName, panel);

        String tabTitle = switch (mode) {
            case BROADCAST -> "🌐 " + contextName;
            case PRIVATE   -> "👤 " + contextName;
            case ROOM      -> "💬 " + contextName;
        };
        tabbedPane.addTab(tabTitle, panel);

        // Custom closeable tab header (except General)
        if (!contextName.equals("General")) {
            int idx = tabbedPane.indexOfComponent(panel);
            tabbedPane.setTabComponentAt(idx, createTabHeader(tabTitle, contextName, panel));
        }

        tabbedPane.setSelectedComponent(panel);
        unreadCounts.put(contextName, 0);
        return panel;
    }

    private ChatPanel getOrCreatePanel(ChatPanel.Mode mode, String contextName) {
        ChatPanel p = chatPanels.get(contextName);
        if (p == null) p = openChatTab(mode, contextName);
        return p;
    }

    private JPanel createTabHeader(String title, String contextName, ChatPanel panel) {
        JPanel tabHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        tabHeader.setOpaque(false);

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(TEXT_PRIMARY);

        JButton closeBtn = new JButton("×");
        closeBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        closeBtn.setForeground(TEXT_MUTED);
        closeBtn.setBackground(new Color(0,0,0,0));
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.setMargin(new Insets(0, 2, 0, 0));
        closeBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { closeBtn.setForeground(ERROR_COLOR); }
            public void mouseExited(MouseEvent e)  { closeBtn.setForeground(TEXT_MUTED); }
        });
        closeBtn.addActionListener(e -> {
            int idx = tabbedPane.indexOfComponent(panel);
            if (idx >= 0) tabbedPane.removeTabAt(idx);
            chatPanels.remove(contextName);
            unreadCounts.remove(contextName);
        });

        tabHeader.add(lbl);
        tabHeader.add(closeBtn);
        return tabHeader;
    }

    private void bumpUnread(String ctx, ChatPanel panel) {
        SwingUtilities.invokeLater(() -> {
            boolean isSelected = tabbedPane.getSelectedComponent() == panel;
            if (!isSelected) {
                int count = unreadCounts.getOrDefault(ctx, 0) + 1;
                unreadCounts.put(ctx, count);
                // Update tab title with badge
                int idx = tabbedPane.indexOfComponent(panel);
                if (idx >= 0) {
                    String baseTitle = tabbedPane.getTitleAt(idx).replaceAll("\\s*\\(\\d+\\)$", "");
                    tabbedPane.setTitleAt(idx, baseTitle + " (" + count + ")");
                }
            }
        });
    }

    // ─── Connection status ────────────────────────────────────────────────────

    private void setStatus(boolean online, String text) {
        SwingUtilities.invokeLater(() -> {
            statusDot.setForeground(online ? SUCCESS_COLOR : new Color(100,100,150));
            statusText.setText(text);
        });
    }

    private void handleDisconnect() {
        setStatus(false, "Disconnected");
        SwingUtilities.invokeLater(() -> {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Connection to server lost.\nDo you want to reconnect?",
                    "Disconnected", JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                // Clear state and retry login
                chatPanels.clear();
                tabbedPane.removeAll();
                unreadCounts.clear();
                showLoginAndConnect();
            } else {
                System.exit(0);
            }
        });
    }

    private void confirmLogout() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to logout?",
                "Logout", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            if (client != null) client.logout();
            if (historyManager != null) historyManager.close();
            System.exit(0);
        }
    }

    // ─── History ─────────────────────────────────────────────────────────────

    private void loadHistoryIntoPanel(List<String> lines, String tabName) {
        ChatPanel panel = chatPanels.get(tabName);
        if (panel == null || lines.isEmpty()) return;
        SwingUtilities.invokeLater(() -> {
            panel.appendDateSeparator("── Today's History ──");
            for (String line : lines) {
                panel.appendSystemMessage(line, "");
            }
            panel.appendDateSeparator("── New Messages ──");
        });
    }

    // ─── Notification ─────────────────────────────────────────────────────────

    private void notify(String title, String body) {
        // System tray notification if supported
        if (SystemTray.isSupported() && !isFocused()) {
            SwingUtilities.invokeLater(() -> {
                // flash taskbar
                toFront();
                setAlwaysOnTop(true);
                setAlwaysOnTop(false);
            });
        }
    }

    // ─── File helpers ─────────────────────────────────────────────────────────

    private void saveIncomingFile(String filename, String base64) {
        File dir = new File("files/downloads/");
        if (!dir.exists()) dir.mkdirs();
        try {
            byte[] data = Base64.getDecoder().decode(base64);
            try (FileOutputStream fos = new FileOutputStream(new File(dir, filename))) {
                fos.write(data);
            }
        } catch (Exception e) {
            System.err.println("Cannot save incoming file: " + e.getMessage());
        }
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }

    private static String getCurrentTime() {
        return java.time.LocalTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    // ─── Dark LAF ─────────────────────────────────────────────────────────────

    private void applyDarkLAF() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // Override key UIManager properties for dark theme
        UIManager.put("Panel.background",               BG_DARK);
        UIManager.put("TabbedPane.background",          BG_DARK);
        UIManager.put("TabbedPane.foreground",          TEXT_PRIMARY);
        UIManager.put("TabbedPane.selected",            BG_PANEL);
        UIManager.put("TabbedPane.selectedForeground",  Color.WHITE);
        UIManager.put("TabbedPane.contentAreaColor",    BG_DARK);
        UIManager.put("TabbedPane.light",               BORDER_COLOR);
        UIManager.put("TabbedPane.darkShadow",          BG_DARK);
        UIManager.put("TabbedPane.shadow",              BORDER_COLOR);
        UIManager.put("TabbedPane.highlight",           BG_PANEL);
        UIManager.put("TabbedPane.tabAreaBackground",   BG_PANEL);
        UIManager.put("TabbedPane.unselectedBackground",BG_PANEL);
        UIManager.put("ScrollPane.background",          BG_DARK);
        UIManager.put("ScrollBar.background",           BG_PANEL);
        UIManager.put("ScrollBar.thumb",                new Color(80,80,120));
        UIManager.put("OptionPane.background",          BG_PANEL);
        UIManager.put("OptionPane.messageForeground",   TEXT_PRIMARY);
        UIManager.put("Button.background",              BG_FIELD);
        UIManager.put("Button.foreground",              TEXT_PRIMARY);
        UIManager.put("Label.foreground",               TEXT_PRIMARY);
        UIManager.put("TextField.background",           BG_FIELD);
        UIManager.put("TextField.foreground",           TEXT_PRIMARY);
        UIManager.put("TextArea.background",            BG_FIELD);
        UIManager.put("TextArea.foreground",            TEXT_PRIMARY);
        UIManager.put("List.background",                BG_PANEL);
        UIManager.put("List.foreground",                TEXT_PRIMARY);
        UIManager.put("List.selectionBackground",       ACCENT);
        UIManager.put("List.selectionForeground",       Color.WHITE);
        UIManager.put("PopupMenu.background",           BG_PANEL);
        UIManager.put("MenuItem.background",            BG_PANEL);
        UIManager.put("MenuItem.foreground",            TEXT_PRIMARY);
        UIManager.put("SplitPane.background",           BORDER_COLOR);
        UIManager.put("SplitPane.dividerSize",          1);
    }

    // ─── Entry point ─────────────────────────────────────────────────────────

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ChatClientGUI gui = new ChatClientGUI();
            gui.setVisible(true);
            gui.showLoginAndConnect();
        });
    }
}
