package client;

import common.ChatMessage;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.Base64;
import javax.swing.filechooser.FileFilter;

import static client.LoginDialog.*;
import client.UserListPanel.DarkScrollBarUI;

/**
 * ChatPanel – The central chat area for a single conversation context
 * (either the global broadcast, a private message, or a chat room).
 *
 * Features:
 *  - Custom-rendered message bubbles with sender, timestamp, colour coding
 *  - Typing indicator display
 *  - Emoji picker shortcut
 *  - File attach button with progress
 *  - Smart auto-scroll that stays at bottom unless scrolled up
 */
public class ChatPanel extends JPanel {

    public enum Mode { BROADCAST, PRIVATE, ROOM }

    private final Mode   mode;
    private final String contextName;   // username for PM, room name for ROOM, "General" for BROADCAST
    private final String myUsername;

    // ── Message display ────────────────────────────────────────────────────────
    private JPanel    messagesContainer;
    private JScrollPane messagesScroll;

    // ── Input area ─────────────────────────────────────────────────────────────
    private JTextArea  inputArea;
    private JLabel     typingLabel;
    private javax.swing.Timer typingTimer;

    // ── Callbacks ──────────────────────────────────────────────────────────────
    private MessageSendListener sendListener;

    // Tracking if user has scrolled up
    private boolean userScrolledUp = false;

    // ─── Constructor ──────────────────────────────────────────────────────────

    public ChatPanel(Mode mode, String contextName, String myUsername) {
        this.mode        = mode;
        this.contextName = contextName;
        this.myUsername  = myUsername;

        setLayout(new BorderLayout(0, 0));
        setOpaque(false);

        // ── Top bar ───────────────────────────────────────────────────────────
        add(buildTopBar(), BorderLayout.NORTH);

        // ── Messages area ──────────────────────────────────────────────────────
        messagesContainer = new JPanel();
        messagesContainer.setLayout(new BoxLayout(messagesContainer, BoxLayout.Y_AXIS));
        messagesContainer.setBackground(BG_DARK);
        messagesContainer.setBorder(new EmptyBorder(8, 0, 8, 0));

        messagesScroll = new JScrollPane(messagesContainer,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        messagesScroll.setOpaque(false);
        messagesScroll.getViewport().setBackground(BG_DARK);
        messagesScroll.setBorder(BorderFactory.createEmptyBorder());
        messagesScroll.getVerticalScrollBar().setUnitIncrement(16);
        messagesScroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());

        // Track if user scrolled up
        messagesScroll.getVerticalScrollBar().addAdjustmentListener(e -> {
            JScrollBar sb = messagesScroll.getVerticalScrollBar();
            userScrolledUp = sb.getValue() < sb.getMaximum() - sb.getVisibleAmount() - 10;
        });

        add(messagesScroll, BorderLayout.CENTER);

        // ── Bottom: typing + input ────────────────────────────────────────────
        add(buildInputPanel(), BorderLayout.SOUTH);

        // ── Typing timer (debounce stop-typing after 2s idle) ─────────────────
        typingTimer = new javax.swing.Timer(2000, e -> {
            if (sendListener != null && mode == Mode.PRIVATE) {
                sendListener.onTyping(contextName, false);
            }
        });
        typingTimer.setRepeats(false);
    }

    // ─── Top bar ─────────────────────────────────────────────────────────────

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBackground(BG_PANEL);
        bar.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(12, 20, 12, 20)
        ));

        // Icon + title
        String icon = switch (mode) {
            case BROADCAST -> "🌐";
            case PRIVATE   -> "👤";
            case ROOM      -> "🏫";
        };
        JLabel titleLbl = new JLabel(icon + "  " + contextName);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLbl.setForeground(TEXT_PRIMARY);

        // Subtitle
        String subtitle = switch (mode) {
            case BROADCAST -> "Public Broadcast Channel";
            case PRIVATE   -> "Secure Private Message";
            case ROOM      -> "Room: " + contextName;
        };
        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subLbl.setForeground(TEXT_SECONDARY);

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);
        left.add(titleLbl);
        left.add(subLbl);

        bar.add(left, BorderLayout.WEST);

        // Actions row (right side)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        if (mode == Mode.ROOM) {
            JButton leaveBtn = createTopButton("Leave", ERROR_COLOR);
            leaveBtn.addActionListener(e -> {
                if (sendListener != null) sendListener.onLeaveRoom(contextName);
            });
            actions.add(leaveBtn);
        }
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    // ─── Input panel ─────────────────────────────────────────────────────────

    private JPanel buildInputPanel() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 0));
        wrapper.setBackground(BG_PANEL);
        wrapper.setBorder(new MatteBorder(1, 0, 0, 0, BORDER_COLOR));

        // Typing indicator
        typingLabel = new JLabel(" ");
        typingLabel.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        typingLabel.setForeground(ACCENT);
        typingLabel.setBorder(new EmptyBorder(4, 16, 0, 0));
        wrapper.add(typingLabel, BorderLayout.NORTH);

        // Input row
        JPanel inputRow = new JPanel(new BorderLayout(12, 0));
        inputRow.setBackground(BG_PANEL);
        inputRow.setBorder(new EmptyBorder(12, 20, 16, 20));

        // Left: attach button
        JButton attachBtn = createActionButton("📎", "Attach File");
        attachBtn.addActionListener(e -> openFileChooser());

        // Center: text area
        inputArea = new JTextArea(2, 1);
        inputArea.setBackground(BG_FIELD);
        inputArea.setForeground(TEXT_PRIMARY);
        inputArea.setCaretColor(ACCENT);
        inputArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        inputArea.setLineWrap(true);
        inputArea.setWrapStyleWord(true);
        inputArea.setBorder(new EmptyBorder(8, 12, 8, 12));
        inputArea.setTabSize(4);

        JScrollPane inputScroll = new JScrollPane(inputArea,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        inputScroll.setOpaque(false);
        inputScroll.getViewport().setOpaque(false);
        inputScroll.setBorder(new CompoundBorder(
                new RoundedBorder(BORDER_COLOR, 10, 1),
                new EmptyBorder(0, 0, 0, 0)
        ));
        inputScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        // Typing detection
        inputArea.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !e.isShiftDown()) {
                    e.consume();
                    sendCurrentMessage();
                } else {
                    if (mode == Mode.PRIVATE && sendListener != null) {
                        sendListener.onTyping(contextName, true);
                        typingTimer.restart();
                    }
                }
            }
        });

        // Right buttons
        JPanel rightButtons = new JPanel();
        rightButtons.setLayout(new BoxLayout(rightButtons, BoxLayout.X_AXIS));
        rightButtons.setOpaque(false);
        rightButtons.add(Box.createHorizontalStrut(4));

        JButton emojiBtn = createActionButton("😊", "Insert emoji");
        emojiBtn.addActionListener(e -> showEmojiPicker(emojiBtn));

        JButton sendBtn  = createSendButton();
        sendBtn.addActionListener(e -> sendCurrentMessage());

        rightButtons.add(emojiBtn);
        rightButtons.add(Box.createHorizontalStrut(4));
        rightButtons.add(sendBtn);

        inputRow.add(attachBtn,    BorderLayout.WEST);
        inputRow.add(inputScroll,  BorderLayout.CENTER);
        inputRow.add(rightButtons, BorderLayout.EAST);

        wrapper.add(inputRow, BorderLayout.CENTER);
        return wrapper;
    }

    // ─── Message display ─────────────────────────────────────────────────────

    /**
     * Add a message bubble to the chat panel.
     */
    public void appendMessage(String sender, String content, String timestamp,
                              ChatMessage.Type msgType) {
        SwingUtilities.invokeLater(() -> {
            boolean isMe = sender.equals(myUsername);
            JPanel bubble = buildBubble(sender, content, timestamp, msgType, isMe);
            messagesContainer.add(bubble);
            messagesContainer.add(Box.createVerticalStrut(4));
            messagesContainer.revalidate();
            if (!userScrolledUp) scrollToBottom();
        });
    }

    /**
     * Append a system/status notification.
     */
    public void appendSystemMessage(String content, String timestamp) {
        SwingUtilities.invokeLater(() -> {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER));
            row.setOpaque(false);
            JLabel lbl = new JLabel(content + "  " + timestamp);
            lbl.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            lbl.setForeground(TEXT_MUTED);
            lbl.setBorder(new CompoundBorder(
                    new RoundedBorder(BORDER_COLOR, 12, 1),
                    new EmptyBorder(2, 10, 2, 10)
            ));
            row.add(lbl);
            messagesContainer.add(row);
            messagesContainer.add(Box.createVerticalStrut(2));
            messagesContainer.revalidate();
            if (!userScrolledUp) scrollToBottom();
        });
    }

    /**
     * Show/hide the typing indicator.
     */
    public void showTyping(String typer, boolean active) {
        SwingUtilities.invokeLater(() ->
            typingLabel.setText(active ? typer + " is typing..." : " "));
    }

    /**
     * Append a date separator line.
     */
    public void appendDateSeparator(String dateStr) {
        SwingUtilities.invokeLater(() -> {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(8, 16, 8, 16));

            JSeparator leftSep  = new JSeparator(); leftSep.setForeground(BORDER_COLOR);
            JSeparator rightSep = new JSeparator(); rightSep.setForeground(BORDER_COLOR);
            JLabel dateLbl = new JLabel(dateStr, SwingConstants.CENTER);
            dateLbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
            dateLbl.setForeground(TEXT_MUTED);

            row.add(leftSep,  BorderLayout.WEST);
            row.add(dateLbl,  BorderLayout.CENTER);
            row.add(rightSep, BorderLayout.EAST);
            messagesContainer.add(row);
            messagesContainer.revalidate();
        });
    }

    // ─── Bubble builder ────────────────────────────────────────────────────────

    private JPanel buildBubble(String sender, String content, String timestamp,
                               ChatMessage.Type type, boolean isMe) {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);
        outer.setBorder(new EmptyBorder(2, 12, 2, 12));
        outer.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        // Colour coding
        Color bubbleBg = switch (type) {
            case PRIVATE -> isMe ? ACCENT : new Color(30, 41, 59);
            case SYSTEM  -> new Color(30, 35, 50);
            default      -> isMe ? ACCENT : BG_PANEL;
        };
        Color senderColor = isMe ? new Color(199, 210, 254) : ACCENT_HOVER;

        // Build bubble content
        JPanel bubble = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bubbleBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        bubble.setOpaque(false);
        bubble.setLayout(new BorderLayout(6, 6));
        bubble.setBorder(new EmptyBorder(10, 16, 10, 16));

        // Sender + timestamp row
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JLabel senderLbl = new JLabel(isMe ? "You" : sender);
        senderLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        senderLbl.setForeground(senderColor);

        JLabel tsLbl = new JLabel(timestamp);
        tsLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        tsLbl.setForeground(TEXT_MUTED);

        headerRow.add(senderLbl, BorderLayout.WEST);
        headerRow.add(tsLbl,     BorderLayout.EAST);

        // Message content
        JTextArea contentArea = new JTextArea(content);
        contentArea.setOpaque(false);
        contentArea.setEditable(false);
        contentArea.setFocusable(false);
        contentArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        contentArea.setForeground(TEXT_PRIMARY);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setBorder(BorderFactory.createEmptyBorder());
        contentArea.setBackground(new Color(0,0,0,0));

        bubble.add(headerRow,   BorderLayout.NORTH);
        bubble.add(contentArea, BorderLayout.CENTER);

        // Align right for own messages, left for others
        JPanel wrapper = new JPanel(new FlowLayout(
                isMe ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        wrapper.setOpaque(false);
        bubble.setMaximumSize(new Dimension(480, Integer.MAX_VALUE));
        bubble.setPreferredSize(null);
        wrapper.add(bubble);

        outer.add(wrapper, BorderLayout.CENTER);
        return outer;
    }

    // ─── Actions ──────────────────────────────────────────────────────────────

    private void sendCurrentMessage() {
        String text = inputArea.getText().trim();
        if (text.isEmpty() || sendListener == null) return;
        switch (mode) {
            case BROADCAST -> sendListener.onBroadcast(text);
            case PRIVATE   -> sendListener.onPrivate(contextName, text);
            case ROOM      -> sendListener.onRoomMessage(contextName, text);
        }
        inputArea.setText("");
        // Stop typing indicator
        typingTimer.stop();
        if (mode == Mode.PRIVATE) sendListener.onTyping(contextName, false);
    }

    private void openFileChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select file to send");
        chooser.setFileFilter(new FileFilter() {
            public boolean accept(File f) { return true; }
            public String getDescription() { return "All files"; }
        });
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION && sendListener != null) {
            File file = chooser.getSelectedFile();
            if (file.length() > 10 * 1024 * 1024) { // 10 MB limit
                JOptionPane.showMessageDialog(this,
                        "File is too large (max 10 MB).", "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
                String base64 = Base64.getEncoder().encodeToString(bytes);
                String target = mode == Mode.PRIVATE ? contextName : "ALL";
                sendListener.onFile(target, file.getName(), file.length(), base64);
                appendSystemMessage("📎 You sent: " + file.getName(), getCurrentTime());
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this,
                        "Could not read file: " + e.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showEmojiPicker(Component invoker) {
        String[] emojis = {
            "😀","😂","😍","😎","🤔","😢","🎉","🔥","💯","👍",
            "❤️","🙏","✅","🚀","💬","😅","😁","🤣","😊","🎊",
            "😴","🤩","😏","🥳","😡","👋","🌟","💪","🎯","📌"
        };
        JPopupMenu popup = new JPopupMenu();
        popup.setBackground(BG_PANEL);
        popup.setBorder(new CompoundBorder(
                new RoundedBorder(BORDER_COLOR, 10, 1),
                new EmptyBorder(6, 6, 6, 6)
        ));

        JPanel grid = new JPanel(new GridLayout(3, 10, 4, 4));
        grid.setBackground(BG_PANEL);

        for (String emoji : emojis) {
            JButton btn = new JButton(emoji);
            btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
            btn.setBackground(BG_FIELD);
            btn.setBorder(new EmptyBorder(2, 4, 2, 4));
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.addActionListener(e -> {
                inputArea.insert(emoji, inputArea.getCaretPosition());
                popup.setVisible(false);
                inputArea.requestFocus();
            });
            grid.add(btn);
        }
        popup.add(grid);
        popup.show(invoker, -popup.getPreferredSize().width + invoker.getWidth(), -popup.getPreferredSize().height - 4);
    }

    // ─── Button factories ─────────────────────────────────────────────────────

    private JButton createActionButton(String text, String tooltip) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        btn.setBackground(BG_FIELD);
        btn.setForeground(TEXT_SECONDARY);
        btn.setBorder(new RoundedBorder(BORDER_COLOR, 8, 1));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(40, 40));
        btn.setToolTipText(tooltip);
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(BG_PANEL); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(BG_FIELD); }
        });
        return btn;
    }

    private JButton createSendButton() {
        JButton btn = new JButton("➤") {
            boolean hov = false;
            { addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e){ hov=true; repaint(); }
                public void mouseExited(MouseEvent e) { hov=false; repaint(); }
            }); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hov ? ACCENT_HOVER : ACCENT);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                String t = "➤";
                g2.drawString(t, (getWidth()-fm.stringWidth(t))/2,
                        (getHeight()-fm.getHeight())/2+fm.getAscent());
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(42, 42));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setToolTipText("Send (Enter)");
        return btn;
    }

    private JButton createTopButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setForeground(color);
        btn.setBackground(new Color(color.getRed(), color.getGreen(), color.getBlue(), 30));
        btn.setBorder(new CompoundBorder(
                new RoundedBorder(color, 8, 1),
                new EmptyBorder(3, 10, 3, 10)
        ));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ─── Scroll helpers ───────────────────────────────────────────────────────

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar sb = messagesScroll.getVerticalScrollBar();
            sb.setValue(sb.getMaximum());
        });
    }

    // ─── Getters / Setters ────────────────────────────────────────────────────

    public void setSendListener(MessageSendListener l) { this.sendListener = l; }
    public Mode   getMode()        { return mode; }
    public String getContextName() { return contextName; }
    public JTextArea getInputArea(){ return inputArea; }

    private static String getCurrentTime() {
        return java.time.LocalTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    // ─── Callback interface ───────────────────────────────────────────────────

    public interface MessageSendListener {
        void onBroadcast(String message);
        void onPrivate(String target, String message);
        void onRoomMessage(String room, String message);
        void onTyping(String target, boolean typing);
        void onFile(String target, String filename, long size, String base64);
        void onLeaveRoom(String room);
    }
}
