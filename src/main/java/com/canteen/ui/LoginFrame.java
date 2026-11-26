package com.canteen.ui;

import com.canteen.database.DBConnection;
import com.canteen.database.DatabaseInitializer;
import com.canteen.model.Admin;
import com.canteen.model.Student;
import com.canteen.service.AuthService;
import com.canteen.ui.admin.AdminDashboardFrame;
import com.canteen.ui.student.StudentDashboardFrame;
import com.canteen.ui.theme.UITheme;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * Modern split-layout Login and Registration Window.
 * Left half: Food hero banner with "CAMPUS CANTEEN - Pre-order. Pay. Collect once."
 * Right half: Charcoal login card with warm yellow accents and underline navigation tabs.
 */
public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();

    // Student Login Fields
    private UITheme.ModernTextField studentUserField;
    private UITheme.ModernPasswordField studentPassField;

    // Student Register Fields
    private UITheme.ModernTextField regRollField;
    private UITheme.ModernTextField regNameField;
    private UITheme.ModernTextField regEmailField;
    private UITheme.ModernTextField regPhoneField;
    private UITheme.ModernPasswordField regPassField;

    // Admin Login Fields
    private UITheme.ModernTextField adminUserField;
    private UITheme.ModernPasswordField adminPassField;

    // Tab Navigation & CardLayout
    private CardLayout cardLayout;
    private JPanel cardsPanel;
    private UITheme.NavTabButton studentTabBtn;
    private UITheme.NavTabButton registerTabBtn;
    private UITheme.NavTabButton adminTabBtn;

    // DB Status Label
    private JLabel dbStatusLabel;

    public LoginFrame() {
        super("Campus Canteen - Pre-Order & Digital Handover");
        UITheme.applySystemLookAndFeel();
        initComponents();
        setSize(1040, 680);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        checkDatabaseStatusAsync();
    }

    private void initComponents() {
        JPanel root = new JPanel(new GridLayout(1, 2, 0, 0));
        root.setBackground(UITheme.BG_DARKEST);

        // 1. Left Half: Hero Banner
        root.add(buildHeroPanel());

        // 2. Right Half: Auth Card
        root.add(buildAuthCardPanel());

        setContentPane(root);
    }

    private JPanel buildHeroPanel() {
        return new HeroBannerPanel();
    }

    /**
     * Custom panel that renders login_hero.jpg with a dark culinary vignette overlay and typographic branding.
     */
    private static class HeroBannerPanel extends JPanel {
        private BufferedImage heroImage;

        public HeroBannerPanel() {
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(40, 44, 40, 44));

            try (InputStream is = getClass().getResourceAsStream("/images/login_hero.jpg")) {
                if (is != null) {
                    heroImage = ImageIO.read(is);
                }
            } catch (Exception ignored) {
            }

            // Top Brand Badge
            JPanel topBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            topBadge.setOpaque(false);

            JLabel tagLabel = new JLabel("CAMPUS DINING EXPERIENCES");
            tagLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
            tagLabel.setForeground(UITheme.ACCENT_YELLOW);
            topBadge.add(tagLabel);
            add(topBadge, BorderLayout.NORTH);

            // Center Typographic Content
            JPanel centerContent = new JPanel();
            centerContent.setLayout(new BoxLayout(centerContent, BoxLayout.Y_AXIS));
            centerContent.setOpaque(false);

            JLabel mainHeading = new JLabel("CAMPUS CANTEEN");
            mainHeading.setFont(new Font("Segoe UI", Font.BOLD, 36));
            mainHeading.setForeground(Color.WHITE);

            JLabel tagline = new JLabel("Pre-order. Pay. Collect once.");
            tagline.setFont(new Font("Segoe UI", Font.BOLD, 20));
            tagline.setForeground(UITheme.ACCENT_YELLOW);

            JLabel desc = new JLabel("<html><div style='width: 320px; line-height: 1.6; color: #D1D5DB; font-size: 13px;'>"
                    + "Skip the rush hour counter queues with digital pre-ordering, "
                    + "instant simulated gateway authorization, and secure single-use "
                    + "token handover verification.</div></html>");

            // Key Highlights
            JPanel featuresPanel = new JPanel();
            featuresPanel.setLayout(new BoxLayout(featuresPanel, BoxLayout.Y_AXIS));
            featuresPanel.setOpaque(false);
            featuresPanel.setBorder(new EmptyBorder(24, 0, 0, 0));

            featuresPanel.add(createFeatureItem("Zero Queue Pre-Ordering with Live Kitchen Sync"));
            featuresPanel.add(Box.createVerticalStrut(10));
            featuresPanel.add(createFeatureItem("Dual-QR Security (Payment QR #1 + Collection QR #2)"));
            featuresPanel.add(Box.createVerticalStrut(10));
            featuresPanel.add(createFeatureItem("One-Time Handover Guarantee (Strictly Non-Replayable)"));

            centerContent.add(Box.createVerticalGlue());
            centerContent.add(mainHeading);
            centerContent.add(Box.createVerticalStrut(8));
            centerContent.add(tagline);
            centerContent.add(Box.createVerticalStrut(16));
            centerContent.add(desc);
            centerContent.add(featuresPanel);
            centerContent.add(Box.createVerticalGlue());

            add(centerContent, BorderLayout.CENTER);

            // Footer Note
            JLabel footerLabel = new JLabel("OOPs + DBMS College Project • Java 17 & MySQL 8");
            footerLabel.setFont(UITheme.FONT_SMALL);
            footerLabel.setForeground(new Color(0x9A, 0x9A, 0xA2));
            add(footerLabel, BorderLayout.SOUTH);
        }

        private static JPanel createFeatureItem(String text) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            row.setOpaque(false);

            JLabel dot = new JLabel("•");
            dot.setFont(new Font("Segoe UI", Font.BOLD, 18));
            dot.setForeground(UITheme.ACCENT_YELLOW);

            JLabel label = new JLabel(text);
            label.setFont(UITheme.FONT_BODY);
            label.setForeground(new Color(0xF3, 0xF4, 0xF6));

            row.add(dot);
            row.add(label);
            return row;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            UITheme.setupAntialiasing(g2);

            int w = getWidth();
            int h = getHeight();

            if (heroImage != null) {
                // Scaled cover fill
                double scale = Math.max((double) w / heroImage.getWidth(), (double) h / heroImage.getHeight());
                int sw = (int) (heroImage.getWidth() * scale);
                int sh = (int) (heroImage.getHeight() * scale);
                int sx = (w - sw) / 2;
                int sy = (h - sh) / 2;
                g2.drawImage(heroImage, sx, sy, sw, sh, null);
            } else {
                g2.setColor(new Color(0x1A, 0x1A, 0x22));
                g2.fillRect(0, 0, w, h);
            }

            // Dark gradient vignette overlay
            GradientPaint overlay = new GradientPaint(
                    0, 0, new Color(18, 18, 20, 210),
                    0, h, new Color(12, 12, 14, 245)
            );
            g2.setPaint(overlay);
            g2.fillRect(0, 0, w, h);

            // Subtle warm amber accent glow on top left
            RadialGradientPaint glow = new RadialGradientPaint(
                    w * 0.2f, h * 0.15f, (float) w * 0.8f,
                    new float[]{0.0f, 1.0f},
                    new Color[]{new Color(255, 201, 60, 45), new Color(0, 0, 0, 0)}
            );
            g2.setPaint(glow);
            g2.fillRect(0, 0, w, h);

            g2.dispose();
        }
    }

    private JPanel buildAuthCardPanel() {
        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(UITheme.BG_DARK);
        container.setBorder(new EmptyBorder(36, 40, 24, 40));

        // Top Navigation Tabs (Styled as yellow underlines)
        JPanel tabHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        tabHeader.setOpaque(false);
        tabHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER));

        studentTabBtn = new UITheme.NavTabButton("Student Sign In", true);
        registerTabBtn = new UITheme.NavTabButton("New Student", false);
        adminTabBtn = new UITheme.NavTabButton("Staff Console", false);

        studentTabBtn.addActionListener(e -> switchTab("STUDENT"));
        registerTabBtn.addActionListener(e -> switchTab("REGISTER"));
        adminTabBtn.addActionListener(e -> switchTab("ADMIN"));

        tabHeader.add(studentTabBtn);
        tabHeader.add(registerTabBtn);
        tabHeader.add(adminTabBtn);

        container.add(tabHeader, BorderLayout.NORTH);

        // Center: Card Views
        cardLayout = new CardLayout();
        cardsPanel = new JPanel(cardLayout);
        cardsPanel.setOpaque(false);
        cardsPanel.setBorder(new EmptyBorder(20, 0, 10, 0));

        cardsPanel.add(buildStudentLoginView(), "STUDENT");
        cardsPanel.add(buildStudentRegisterView(), "REGISTER");
        cardsPanel.add(buildAdminLoginView(), "ADMIN");

        container.add(cardsPanel, BorderLayout.CENTER);

        // Bottom: Database Status Footer
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(12, 0, 0, 0));

        dbStatusLabel = new JLabel("Checking MySQL connection...", SwingConstants.LEFT);
        dbStatusLabel.setFont(UITheme.FONT_SMALL);
        dbStatusLabel.setForeground(UITheme.TEXT_SECONDARY);

        JButton dbSettingsBtn = new JButton("DB Config");
        dbSettingsBtn.setFont(UITheme.FONT_SMALL);
        dbSettingsBtn.setFocusPainted(false);
        dbSettingsBtn.setContentAreaFilled(false);
        dbSettingsBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1),
                new EmptyBorder(4, 10, 4, 10)
        ));
        dbSettingsBtn.setForeground(UITheme.TEXT_SECONDARY);
        dbSettingsBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        dbSettingsBtn.addActionListener(e -> showDbSettingsDialog());

        footer.add(dbStatusLabel, BorderLayout.CENTER);
        footer.add(dbSettingsBtn, BorderLayout.EAST);

        container.add(footer, BorderLayout.SOUTH);

        return container;
    }

    private void switchTab(String tabName) {
        studentTabBtn.setActive("STUDENT".equals(tabName));
        registerTabBtn.setActive("REGISTER".equals(tabName));
        adminTabBtn.setActive("ADMIN".equals(tabName));
        cardLayout.show(cardsPanel, tabName);
    }

    private JPanel buildStudentLoginView() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        JLabel welcome = new JLabel("Welcome Back");
        welcome.setFont(UITheme.FONT_HEADER_LARGE);
        welcome.setForeground(UITheme.TEXT_PRIMARY);

        JLabel sub = new JLabel("Enter your campus credentials to start ordering.");
        sub.setFont(UITheme.FONT_BODY);
        sub.setForeground(UITheme.TEXT_SECONDARY);

        JLabel rollLbl = new JLabel("ROLL NUMBER OR EMAIL");
        rollLbl.setFont(UITheme.FONT_SMALL_BOLD);
        rollLbl.setForeground(UITheme.TEXT_SECONDARY);

        studentUserField = new UITheme.ModernTextField("23CS101");
        studentUserField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel passLbl = new JLabel("PASSWORD");
        passLbl.setFont(UITheme.FONT_SMALL_BOLD);
        passLbl.setForeground(UITheme.TEXT_SECONDARY);

        studentPassField = new UITheme.ModernPasswordField("student123");
        studentPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        studentPassField.addActionListener(e -> studentLoginAction());

        UITheme.YellowButton loginBtn = new UITheme.YellowButton("Sign In to Order");
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginBtn.addActionListener(e -> studentLoginAction());

        // Quick demo hint
        JPanel demoBox = new JPanel(new FlowLayout(FlowLayout.CENTER));
        demoBox.setOpaque(false);
        demoBox.setBorder(new EmptyBorder(12, 0, 0, 0));
        JLabel demoHint = new JLabel("<html><center><font color='#9A9AA2'>Demo Students: <b>23CS101</b> or <b>23IT205</b> • Password: <b>student123</b></font></center></html>");
        demoHint.setFont(UITheme.FONT_SMALL);
        demoBox.add(demoHint);

        p.add(welcome);
        p.add(Box.createVerticalStrut(4));
        p.add(sub);
        p.add(Box.createVerticalStrut(24));
        p.add(rollLbl);
        p.add(Box.createVerticalStrut(6));
        p.add(studentUserField);
        p.add(Box.createVerticalStrut(14));
        p.add(passLbl);
        p.add(Box.createVerticalStrut(6));
        p.add(studentPassField);
        p.add(Box.createVerticalStrut(24));
        p.add(loginBtn);
        p.add(demoBox);
        p.add(Box.createVerticalGlue());

        return p;
    }

    private JPanel buildStudentRegisterView() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        JLabel welcome = new JLabel("Create Student Account");
        welcome.setFont(UITheme.FONT_HEADER_LARGE);
        welcome.setForeground(UITheme.TEXT_PRIMARY);

        JLabel sub = new JLabel("Register to pre-order food and access QR tokens.");
        sub.setFont(UITheme.FONT_BODY);
        sub.setForeground(UITheme.TEXT_SECONDARY);

        p.add(welcome);
        p.add(Box.createVerticalStrut(4));
        p.add(sub);
        p.add(Box.createVerticalStrut(14));

        p.add(createFieldLabel("COLLEGE ROLL NUMBER"));
        p.add(Box.createVerticalStrut(4));
        regRollField = new UITheme.ModernTextField();
        regRollField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        p.add(regRollField);
        p.add(Box.createVerticalStrut(8));

        p.add(createFieldLabel("FULL NAME"));
        p.add(Box.createVerticalStrut(4));
        regNameField = new UITheme.ModernTextField();
        regNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        p.add(regNameField);
        p.add(Box.createVerticalStrut(8));

        p.add(createFieldLabel("CAMPUS EMAIL"));
        p.add(Box.createVerticalStrut(4));
        regEmailField = new UITheme.ModernTextField();
        regEmailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        p.add(regEmailField);
        p.add(Box.createVerticalStrut(8));

        p.add(createFieldLabel("PHONE NUMBER"));
        p.add(Box.createVerticalStrut(4));
        regPhoneField = new UITheme.ModernTextField();
        regPhoneField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        p.add(regPhoneField);
        p.add(Box.createVerticalStrut(8));

        p.add(createFieldLabel("PASSWORD"));
        p.add(Box.createVerticalStrut(4));
        regPassField = new UITheme.ModernPasswordField();
        regPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        p.add(regPassField);
        p.add(Box.createVerticalStrut(16));

        UITheme.YellowButton regBtn = new UITheme.YellowButton("Create Student Account");
        regBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        regBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        regBtn.addActionListener(e -> studentRegisterAction());
        p.add(regBtn);

        return p;
    }

    private JPanel buildAdminLoginView() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        JLabel welcome = new JLabel("Canteen Staff Console");
        welcome.setFont(UITheme.FONT_HEADER_LARGE);
        welcome.setForeground(UITheme.TEXT_PRIMARY);

        JLabel sub = new JLabel("Log in to verify collection tokens, scan QRs, and manage food items.");
        sub.setFont(UITheme.FONT_BODY);
        sub.setForeground(UITheme.TEXT_SECONDARY);

        JLabel userLbl = new JLabel("STAFF USERNAME");
        userLbl.setFont(UITheme.FONT_SMALL_BOLD);
        userLbl.setForeground(UITheme.TEXT_SECONDARY);

        adminUserField = new UITheme.ModernTextField("admin");
        adminUserField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel passLbl = new JLabel("PASSWORD");
        passLbl.setFont(UITheme.FONT_SMALL_BOLD);
        passLbl.setForeground(UITheme.TEXT_SECONDARY);

        adminPassField = new UITheme.ModernPasswordField("admin123");
        adminPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        adminPassField.addActionListener(e -> adminLoginAction());

        UITheme.YellowButton loginBtn = new UITheme.YellowButton("Sign In to Staff Console");
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginBtn.addActionListener(e -> adminLoginAction());

        JPanel demoBox = new JPanel(new FlowLayout(FlowLayout.CENTER));
        demoBox.setOpaque(false);
        demoBox.setBorder(new EmptyBorder(12, 0, 0, 0));
        JLabel demoHint = new JLabel("<html><center><font color='#9A9AA2'>Default Staff: <b>admin</b> • Password: <b>admin123</b></font></center></html>");
        demoHint.setFont(UITheme.FONT_SMALL);
        demoBox.add(demoHint);

        p.add(welcome);
        p.add(Box.createVerticalStrut(4));
        p.add(sub);
        p.add(Box.createVerticalStrut(24));
        p.add(userLbl);
        p.add(Box.createVerticalStrut(6));
        p.add(adminUserField);
        p.add(Box.createVerticalStrut(14));
        p.add(passLbl);
        p.add(Box.createVerticalStrut(6));
        p.add(adminPassField);
        p.add(Box.createVerticalStrut(24));
        p.add(loginBtn);
        p.add(demoBox);
        p.add(Box.createVerticalGlue());

        return p;
    }

    private JLabel createFieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.FONT_SMALL_BOLD);
        l.setForeground(UITheme.TEXT_SECONDARY);
        return l;
    }

    private void studentLoginAction() {
        String identifier = studentUserField.getText().trim();
        String pass = new String(studentPassField.getPassword());

        if (identifier.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your Roll Number / Email and password.", "Required Fields", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<Student, Void> worker = new SwingWorker<>() {
            @Override
            protected Student doInBackground() throws Exception {
                return authService.loginStudent(identifier, pass);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    Student s = get();
                    if (s != null) {
                        dispose();
                        StudentDashboardFrame frame = new StudentDashboardFrame(s);
                        frame.setVisible(true);
                    } else {
                        JOptionPane.showMessageDialog(LoginFrame.this,
                                "Invalid student credentials.\n\nPlease check roll number/password or register a new account.",
                                "Authentication Failed", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LoginFrame.this, "Login error: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void studentRegisterAction() {
        String roll = regRollField.getText().trim();
        String name = regNameField.getText().trim();
        String email = regEmailField.getText().trim();
        String phone = regPhoneField.getText().trim();
        String pass = new String(regPassField.getPassword());

        if (roll.isEmpty() || name.isEmpty() || email.isEmpty() || phone.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All registration fields are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Student s = new Student();
        s.setRollNo(roll);
        s.setFullName(name);
        s.setEmail(email);
        s.setPhone(phone);

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return authService.registerStudent(s, pass);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    boolean ok = get();
                    if (ok) {
                        JOptionPane.showMessageDialog(LoginFrame.this,
                                "Registration successful! You may now sign in using Roll No: " + roll,
                                "Account Created", JOptionPane.INFORMATION_MESSAGE);
                        studentUserField.setText(roll);
                        studentPassField.setText(pass);
                        switchTab("STUDENT");
                    } else {
                        JOptionPane.showMessageDialog(LoginFrame.this, "Registration failed. Roll number or email may already be in use.",
                                "Error", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LoginFrame.this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void adminLoginAction() {
        String user = adminUserField.getText().trim();
        String pass = new String(adminPassField.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter admin username and password.", "Required Fields", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<Admin, Void> worker = new SwingWorker<>() {
            @Override
            protected Admin doInBackground() throws Exception {
                return authService.loginAdmin(user, pass);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    Admin a = get();
                    if (a != null) {
                        dispose();
                        AdminDashboardFrame frame = new AdminDashboardFrame(a);
                        frame.setVisible(true);
                    } else {
                        JOptionPane.showMessageDialog(LoginFrame.this,
                                "Invalid administrator credentials.",
                                "Authentication Failed", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LoginFrame.this, "Login error: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void checkDatabaseStatusAsync() {
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return DBConnection.testConnection();
            }

            @Override
            protected void done() {
                try {
                    boolean connected = get();
                    if (connected) {
                        dbStatusLabel.setText("● Connected to MySQL (" + DBConnection.getHost() + ":" + DBConnection.getPort() + "/" + DBConnection.getDbName() + ")");
                        dbStatusLabel.setForeground(UITheme.SUCCESS);
                    } else {
                        String err = DBConnection.getLastError();
                        dbStatusLabel.setText("● Disconnected (" + (err != null ? err : "Check config.properties") + ")");
                        dbStatusLabel.setForeground(UITheme.DANGER);
                    }
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private void showDbSettingsDialog() {
        JTextField hostField = new JTextField(DBConnection.getHost());
        JTextField portField = new JTextField(String.valueOf(DBConnection.getPort()));
        JTextField dbField = new JTextField(DBConnection.getDbName());
        JTextField userField = new JTextField(DBConnection.getUser());
        JPasswordField passField = new JPasswordField(DBConnection.getPassword());

        Object[] msg = {
                "MySQL Host:", hostField,
                "MySQL Port:", portField,
                "Database Name:", dbField,
                "Username:", userField,
                "Password:", passField
        };

        int option = JOptionPane.showConfirmDialog(this, msg, "MySQL Connection Settings", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            try {
                int port = Integer.parseInt(portField.getText().trim());
                DBConnection.setCredentials(
                        hostField.getText().trim(),
                        port,
                        dbField.getText().trim(),
                        userField.getText().trim(),
                        new String(passField.getPassword())
                );
                SwingWorker<Boolean, Void> initWorker = new SwingWorker<>() {
                    @Override
                    protected Boolean doInBackground() {
                        return DatabaseInitializer.initializeIfRequired();
                    }

                    @Override
                    protected void done() {
                        checkDatabaseStatusAsync();
                    }
                };
                initWorker.execute();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid settings: " + ex.getMessage());
            }
        }
    }
}
