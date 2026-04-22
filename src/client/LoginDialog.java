package client;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * LoginDialog - A modern, styled login window that collects
 * server host, port, and username before connection.
 */
public class LoginDialog extends JDialog {

    // ── Modern Professional Palette ──────────────────────────────────────────
    static final Color BG_DARK       = new Color(15, 17, 26);
    static final Color BG_PANEL      = new Color(22, 25, 37);
    static final Color BG_FIELD      = new Color(32, 36, 52);
    static final Color ACCENT        = new Color(79, 70, 229); // Indigo
    static final Color ACCENT_HOVER  = new Color(99, 102, 241);
    static final Color TEXT_PRIMARY  = new Color(248, 250, 252);
    static final Color TEXT_SECONDARY= new Color(148, 163, 184);
    static final Color TEXT_MUTED    = new Color(71, 85, 105);
    static final Color BORDER_COLOR  = new Color(38, 44, 66);
    static final Color SUCCESS_COLOR = new Color(34, 197, 94);
    static final Color ERROR_COLOR   = new Color(239, 68, 68);

    private JTextField   hostField;
    private JTextField   portField;
    private JTextField   usernameField;
    private JComboBox<String> roleCombo;
    private JLabel       statusLabel;
    private JButton      connectButton;

    private String resultHost;
    private int resultPort;
    private String resultUsername;
    private String resultRole;
    private String resultRoomCode;
    private JTextField roomCodeField;
    private JLabel roomLabel;
    private boolean confirmed = false;

    public LoginDialog(Frame parent) {
        super(parent, "EduSync - Connect", true);
        buildUI();
        pack();
        setLocationRelativeTo(parent);
        setResizable(false);
        setBackground(BG_DARK);
    }

    private void buildUI() {
        setUndecorated(true);

        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_DARK);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.dispose();
            }
        };
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(0, 0, 0, 0));

        // ── Header ───────────────────────────────────────────────────────────────
        JPanel header = createHeader();

        // ── Form ─────────────────────────────────────────────────────────────────
        JPanel form = createForm();

        // ── Footer (connect button) ───────────────────────────────────────────────
        JPanel footer = createFooter();

        root.add(header, BorderLayout.NORTH);
        root.add(form,   BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        // Make the whole window draggable
        addDragBehaviour(root);

        setContentPane(root);
        setSize(460, 480);
        getRootPane().putClientProperty("apple.awt.draggableWindowBackground", "false");
    }

    private JPanel createHeader() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Sophisticated indigo gradient
                GradientPaint gp = new GradientPaint(0, 0, new Color(49, 46, 129), getWidth(), getHeight(), ACCENT);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 20, 20, 20);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(40, 40, 30, 40));

        // Close button top-right
        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        JButton closeBtn = makeCloseButton();
        topRow.add(closeBtn, BorderLayout.EAST);
        panel.add(topRow);

        // App icon emoji label
        JLabel icon = new JLabel("⚡", SwingConstants.CENTER);
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 56));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(Box.createVerticalStrut(12));
        panel.add(icon);

        JLabel title = new JLabel("EduSync Pro", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 32));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(Box.createVerticalStrut(4));
        panel.add(title);

        JLabel subtitle = new JLabel("Classroom Management & Real-time Messaging", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(new Color(180, 190, 240));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(Box.createVerticalStrut(4));
        panel.add(subtitle);

        return panel;
    }

    private JPanel createForm() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(24, 32, 16, 32));

        // Server Host
        panel.add(createFieldLabel("Server Host"));
        panel.add(Box.createVerticalStrut(4));
        hostField = createStyledField("localhost");
        panel.add(hostField);

        panel.add(Box.createVerticalStrut(14));

        // Server Port
        panel.add(createFieldLabel("Server Port"));
        panel.add(Box.createVerticalStrut(4));
        portField = createStyledField("5000");
        panel.add(portField);

        panel.add(Box.createVerticalStrut(14));

        // Username
        panel.add(createFieldLabel("Username"));
        panel.add(Box.createVerticalStrut(4));
        usernameField = createStyledField("Enter your username");
        panel.add(usernameField);

        panel.add(Box.createVerticalStrut(14));

        // Role Selection
        panel.add(createFieldLabel("Login As"));
        panel.add(Box.createVerticalStrut(4));
        roleCombo = new JComboBox<>(new String[]{"Student", "Teacher"});
        roleCombo.setBackground(BG_FIELD);
        roleCombo.setForeground(TEXT_PRIMARY);
        roleCombo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        roleCombo.setFocusable(false);
        roleCombo.setBorder(new RoundedBorder(BORDER_COLOR, 8, 1));
        panel.add(roleCombo);

        panel.add(Box.createVerticalStrut(14));

        roomLabel = createFieldLabel("Room Code");
        panel.add(roomLabel);
        panel.add(Box.createVerticalStrut(4));
        roomCodeField = createStyledField("e.g. 123-456");
        panel.add(roomCodeField);

        roleCombo.addActionListener(e -> {
            boolean isStudent = "Student".equals(roleCombo.getSelectedItem());
            roomLabel.setVisible(isStudent);
            roomCodeField.setVisible(isStudent);
            panel.revalidate();
            panel.repaint();
        });
        
        boolean isStudent = "Student".equals(roleCombo.getSelectedItem());
        roomLabel.setVisible(isStudent);
        roomCodeField.setVisible(isStudent);

        panel.add(Box.createVerticalStrut(14));

        // Status label
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(ERROR_COLOR);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(statusLabel);

        return panel;
    }

    private JPanel createFooter() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 32, 28, 32));

        connectButton = new JButton("Connect to Server") {
            boolean hovered = false;
            {
                addMouseListener(new MouseAdapter() {
                    public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
                    public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                });
            }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = hovered ? ACCENT_HOVER : ACCENT;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                String text = getText();
                int tx = (getWidth()  - fm.stringWidth(text)) / 2;
                int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(text, tx, ty);
                g2.dispose();
            }
        };
        connectButton.setPreferredSize(new Dimension(0, 46));
        connectButton.setContentAreaFilled(false);
        connectButton.setBorderPainted(false);
        connectButton.setFocusPainted(false);
        connectButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        connectButton.setText("Connect to Server");

        connectButton.addActionListener(e -> attemptConnect());

        // Enter key triggers connect
        usernameField.addActionListener(e -> attemptConnect());

        panel.add(connectButton, BorderLayout.CENTER);
        return panel;
    }

    // ─── Helpers ────────────────────────────────────────────────────────────────

    private JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(TEXT_SECONDARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private JTextField createStyledField(String placeholder) {
        JTextField field = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_FIELD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        field.setOpaque(false);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT);
        field.setBorder(new CompoundBorder(
                new RoundedBorder(BORDER_COLOR, 10, 1),
                new EmptyBorder(8, 12, 8, 12)
        ));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setText(placeholder);
        field.setForeground(TEXT_MUTED);
        field.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (field.getText().equals(placeholder)) {
                    field.setText("");
                    field.setForeground(TEXT_PRIMARY);
                }
            }
            public void focusLost(FocusEvent e) {
                if (field.getText().isBlank()) {
                    field.setText(placeholder);
                    field.setForeground(TEXT_MUTED);
                }
            }
        });
        return field;
    }

    private JButton makeCloseButton() {
        JButton btn = new JButton("✕") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 40));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("✕", (getWidth() - fm.stringWidth("✕")) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(26, 26));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> { confirmed = false; dispose(); });
        return btn;
    }

    private void addDragBehaviour(JPanel panel) {
        final Point[] dragStart = {null};
        panel.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { dragStart[0] = e.getPoint(); }
            public void mouseReleased(MouseEvent e) { dragStart[0] = null; }
        });
        panel.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                if (dragStart[0] == null) return;
                Point winLoc = getLocation();
                setLocation(winLoc.x + e.getX() - dragStart[0].x,
                            winLoc.y + e.getY() - dragStart[0].y);
            }
        });
    }

    private void attemptConnect() {
        String host     = hostField.getText().trim();
        String portStr  = portField.getText().trim();
        String username = usernameField.getText().trim();

        if (host.isEmpty() || host.equals("localhost".equals(host) ? "" : "Server Host")) {
            showError("Please enter a server host.");
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showError("Port must be a number between 1 and 65535.");
            return;
        }
        if (username.isEmpty() || username.equals("Enter your username")) {
            showError("Please enter a username.");
            return;
        }
        if (!username.matches("[A-Za-z0-9_]+")) {
            showError("Username: letters, digits, and underscores only.");
            return;
        }

        resultHost     = host;
        resultPort     = port;
        resultUsername = username;
        resultRole     = (String) roleCombo.getSelectedItem();
        String roomCode = "";
        if ("Student".equals(resultRole)) {
            roomCode = roomCodeField.getText().trim();
            if (roomCode.isEmpty() || roomCode.equals("e.g. 123-456")) {
                showError("Please enter a Room Code to join.");
                return;
            }
        }
        resultRoomCode = roomCode;
        confirmed      = true;
        dispose();
    }

    private void showError(String msg) {
        statusLabel.setForeground(ERROR_COLOR);
        statusLabel.setText(msg);
    }

    // ─── Results ────────────────────────────────────────────────────────────────

    public boolean isConfirmed()  { return confirmed; }
    public String  getHost()      { return resultHost; }
    public int     getPort()      { return resultPort; }
    public String  getUsername()  { return resultUsername; }
    public String  getRole()      { return resultRole; }
    public String  getRoomCode()  { return resultRoomCode; }

    // ─── Inner: rounded border painter ───────────────────────────────────────────

    static class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int   radius;
        private final int   thickness;

        RoundedBorder(Color color, int radius, int thickness) {
            this.color     = color;
            this.radius    = radius;
            this.thickness = thickness;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) { return new Insets(thickness, thickness, thickness, thickness); }
    }
}
