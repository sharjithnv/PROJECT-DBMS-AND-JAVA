package com.canteen.ui.admin;

import com.canteen.dao.DashboardDAO;
import com.canteen.dao.StudentDAO;
import com.canteen.exception.AlreadyCollectedException;
import com.canteen.exception.InvalidTokenException;
import com.canteen.model.*;
import com.canteen.service.HandoverService;
import com.canteen.service.MenuService;
import com.canteen.service.OrderService;
import com.canteen.ui.theme.UITheme;
import com.canteen.util.QRUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Modern Dark Restaurant Admin Console & Handover Counter.
 * Includes ZXing QR Code verification, single-use handover check, KPI stat cards,
 * alternating dark table rows, yellow headers, and Food Menu CRUD with image support.
 */
public class AdminDashboardFrame extends JFrame {

    private final Admin admin;
    private final HandoverService handoverService = new HandoverService();
    private final OrderService orderService = new OrderService();
    private final MenuService menuService = new MenuService();
    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final StudentDAO studentDAO = new StudentDAO();

    // Verification Tab Components
    private UITheme.ModernTextField tokenInputField;
    private JLabel verifyStatusBanner;
    private UITheme.CardPanel orderDetailsCard;
    private UITheme.YellowButton confirmHandoverBtn;
    private Order verifiedOrder;

    // Order table in Verify Card
    private DefaultTableModel verifyItemsTableModel;

    // Analytics Components
    private JLabel statOrdersLabel;
    private JLabel statRevenueLabel;
    private JLabel statPendingLabel;
    private JLabel statCollectedLabel;

    // Menu CRUD Components
    private DefaultTableModel menuTableModel;
    private JTable menuTable;
    private List<FoodItem> currentMenuList = new ArrayList<>();

    // Orders Management Components
    private DefaultTableModel ordersTableModel;
    private JTable ordersTable;
    private JComboBox<String> orderStatusFilter;
    private UITheme.ModernTextField orderSearchField;
    private List<Order> currentOrdersList = new ArrayList<>();

    // Student Directory Components
    private DefaultTableModel studentsTableModel;
    private JTable studentsTable;

    public AdminDashboardFrame(Admin admin) {
        super("Campus Canteen - Staff Console & Handover Counter");
        this.admin = admin;
        UITheme.applySystemLookAndFeel();

        initComponents();
        setSize(1240, 800);
        setMinimumSize(new Dimension(1050, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Initial background data loads
        refreshDashboardStatsAsync();
        loadMenuItemsAsync();
        loadOrdersAsync();
        loadStudentsAsync();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_DARK);

        // Header Navigation
        root.add(buildTopHeader(), BorderLayout.NORTH);

        // Tabbed Center (Dark styled tabs)
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UITheme.FONT_HEADER_SMALL);
        tabbedPane.setBackground(UITheme.BG_PANEL);
        tabbedPane.setForeground(UITheme.TEXT_PRIMARY);

        tabbedPane.addTab("  Scan & Verify Handover  ", buildVerificationTab());
        tabbedPane.addTab("  Dashboard & Analytics  ", buildAnalyticsTab());
        tabbedPane.addTab("  Food Menu (CRUD)  ", buildMenuCrudTab());
        tabbedPane.addTab("  Live Orders List  ", buildOrdersTab());
        tabbedPane.addTab("  Student Directory  ", buildStudentsTab());

        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.BG_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                new EmptyBorder(10, 24, 10, 24)
        ));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);

        JLabel logoBadge = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.setupAntialiasing(g2);
                g2.setColor(UITheme.ACCENT_YELLOW);
                g2.fillOval(0, 0, 32, 32);
                g2.setColor(UITheme.ACCENT_DARK_TEXT);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
                FontMetrics fm = g2.getFontMetrics();
                String txt = "AD";
                g2.drawString(txt, (32 - fm.stringWidth(txt)) / 2, 21);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(32, 32);
            }
        };

        JLabel title = new JLabel("CANTEEN STAFF CONSOLE & HANDOVER COUNTER");
        title.setFont(UITheme.FONT_HEADER_MEDIUM);
        title.setForeground(Color.WHITE);

        brand.add(logoBadge);
        brand.add(title);

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        userPanel.setOpaque(false);

        JLabel userLabel = new JLabel("Staff: " + admin.getDisplayTitle());
        userLabel.setFont(UITheme.FONT_BODY_BOLD);
        userLabel.setForeground(UITheme.TEXT_PRIMARY);

        UITheme.DarkButton logoutBtn = new UITheme.DarkButton("Logout");
        logoutBtn.addActionListener(e -> logoutAction());

        userPanel.add(userLabel);
        userPanel.add(logoutBtn);

        header.add(brand, BorderLayout.WEST);
        header.add(userPanel, BorderLayout.EAST);
        return header;
    }

    // ==============================================================
    // TAB 1: SCAN & VERIFY QR HANDOVER (CORE REQUIREMENT)
    // ==============================================================
    private JPanel buildVerificationTab() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(UITheme.BG_DARK);
        panel.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Scanner Input Box
        UITheme.CardPanel scanCard = new UITheme.CardPanel(16);
        scanCard.setLayout(new BorderLayout(12, 12));
        scanCard.setBackground(UITheme.CARD_BG);
        scanCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel topPrompt = new JPanel(new BorderLayout());
        topPrompt.setOpaque(false);

        JLabel promptTitle = new JLabel("COLLECTION TOKEN & QR HANDOVER VERIFICATION");
        promptTitle.setFont(UITheme.FONT_HEADER_MEDIUM);
        promptTitle.setForeground(UITheme.TEXT_PRIMARY);

        JLabel promptSub = new JLabel("USB Scanners type directly and submit on Enter. You can also paste token or load a QR image file.");
        promptSub.setFont(UITheme.FONT_BODY);
        promptSub.setForeground(UITheme.TEXT_SECONDARY);

        topPrompt.add(promptTitle, BorderLayout.NORTH);
        topPrompt.add(promptSub, BorderLayout.SOUTH);
        scanCard.add(topPrompt, BorderLayout.NORTH);

        // Input Line
        JPanel inputRow = new JPanel(new BorderLayout(12, 0));
        inputRow.setOpaque(false);

        tokenInputField = new UITheme.ModernTextField();
        tokenInputField.setFont(new Font("Consolas", Font.BOLD, 18));
        tokenInputField.setPreferredSize(new Dimension(300, 44));
        tokenInputField.putClientProperty("JTextField.placeholderText", "Scan barcode/QR or enter token (e.g. TK-20261125-XXXXXX)...");
        tokenInputField.addActionListener(e -> verifyTokenAction());

        UITheme.YellowButton verifyBtn = new UITheme.YellowButton("Verify Token");
        verifyBtn.addActionListener(e -> verifyTokenAction());

        UITheme.DarkButton loadQrImageBtn = new UITheme.DarkButton("Load QR Image (ZXing)");
        loadQrImageBtn.addActionListener(e -> loadQrImageAction());

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnGroup.setOpaque(false);
        btnGroup.add(verifyBtn);
        btnGroup.add(loadQrImageBtn);

        inputRow.add(tokenInputField, BorderLayout.CENTER);
        inputRow.add(btnGroup, BorderLayout.EAST);
        scanCard.add(inputRow, BorderLayout.CENTER);

        // Status Banner
        verifyStatusBanner = new JLabel("Ready to scan. Please present student order token.", SwingConstants.CENTER);
        verifyStatusBanner.setFont(UITheme.FONT_BODY_BOLD);
        verifyStatusBanner.setOpaque(true);
        verifyStatusBanner.setBackground(new Color(0x28, 0x24, 0x14));
        verifyStatusBanner.setForeground(UITheme.ACCENT_YELLOW);
        verifyStatusBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x55, 0x44, 0x18), 1),
                new EmptyBorder(10, 14, 10, 14)
        ));
        scanCard.add(verifyStatusBanner, BorderLayout.SOUTH);

        panel.add(scanCard, BorderLayout.NORTH);

        // Order Details Card
        orderDetailsCard = new UITheme.CardPanel(16);
        orderDetailsCard.setLayout(new BorderLayout(12, 12));
        orderDetailsCard.setBackground(UITheme.CARD_BG);
        orderDetailsCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel detailsTitle = new JLabel("VERIFIED ORDER DETAILS");
        detailsTitle.setFont(UITheme.FONT_HEADER_SMALL);
        detailsTitle.setForeground(UITheme.TEXT_PRIMARY);
        orderDetailsCard.add(detailsTitle, BorderLayout.NORTH);

        // Items Table
        String[] cols = {"Item Name", "Unit Price", "Quantity", "Subtotal"};
        verifyItemsTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        JTable verifyTable = new JTable(verifyItemsTableModel);
        verifyTable.setRowHeight(32);
        verifyTable.setFont(UITheme.FONT_BODY);
        verifyTable.setBackground(UITheme.INPUT_BG);
        verifyTable.setForeground(UITheme.TEXT_PRIMARY);
        verifyTable.setGridColor(UITheme.BORDER);
        verifyTable.getTableHeader().setFont(UITheme.FONT_HEADER_SMALL);
        verifyTable.getTableHeader().setBackground(UITheme.BG_PANEL);
        verifyTable.getTableHeader().setForeground(UITheme.ACCENT_YELLOW);

        JScrollPane scroll = new JScrollPane(verifyTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(UITheme.INPUT_BG);
        scroll.getVerticalScrollBar().setUI(new UITheme.DarkScrollBarUI());
        orderDetailsCard.add(scroll, BorderLayout.CENTER);

        // Bottom Handover Confirmation Action
        JPanel bottomAction = new JPanel(new BorderLayout(12, 12));
        bottomAction.setOpaque(false);

        JLabel hintText = new JLabel("<html>⚠️ <font color='#F59E0B'><b>ONE-TIME QR GUARANTEE:</b></font> <font color='#D1D5DB'>Confirming handover marks token as COLLECTED permanently.<br>A second scan will be instantly rejected with the exact collection timestamp.</font></html>");
        hintText.setFont(UITheme.FONT_SMALL);

        confirmHandoverBtn = new UITheme.YellowButton("✔ CONFIRM HANDOVER");
        confirmHandoverBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        confirmHandoverBtn.setEnabled(false);
        confirmHandoverBtn.addActionListener(e -> confirmHandoverAction());

        bottomAction.add(hintText, BorderLayout.WEST);
        bottomAction.add(confirmHandoverBtn, BorderLayout.EAST);
        orderDetailsCard.add(bottomAction, BorderLayout.SOUTH);

        panel.add(orderDetailsCard, BorderLayout.CENTER);

        return panel;
    }

    private void verifyTokenAction() {
        String input = tokenInputField.getText().trim();
        if (input.isEmpty()) {
            setStatusBanner("Please enter or scan a token number.", UITheme.WARNING_LIGHT, UITheme.WARNING);
            return;
        }

        String token = QRUtil.extractTokenNumber(input);
        tokenInputField.setText(token);

        try {
            verifiedOrder = handoverService.verifyToken(token);

            verifyItemsTableModel.setRowCount(0);
            for (OrderItem it : verifiedOrder.getItems()) {
                verifyItemsTableModel.addRow(new Object[]{
                        it.getItemName(),
                        "₹" + it.getUnitPrice(),
                        it.getQuantity(),
                        "₹" + it.getSubtotal()
                });
            }

            String msg = String.format("✔ VALID TOKEN: Order #%d | Student: %s (%s) | Total: ₹%s | Payment: SUCCESS",
                    verifiedOrder.getOrderId(), verifiedOrder.getStudentName(), verifiedOrder.getStudentRollNo(), verifiedOrder.getTotalAmount());
            setStatusBanner(msg, UITheme.SUCCESS_LIGHT, UITheme.SUCCESS);

            confirmHandoverBtn.setEnabled(true);

        } catch (AlreadyCollectedException ex) {
            verifiedOrder = null;
            verifyItemsTableModel.setRowCount(0);
            confirmHandoverBtn.setEnabled(false);
            setStatusBanner("⛔ " + ex.getMessage(), UITheme.DANGER_LIGHT, UITheme.DANGER);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Handover Rejected - QR Already Used", JOptionPane.WARNING_MESSAGE);

        } catch (InvalidTokenException ex) {
            verifiedOrder = null;
            verifyItemsTableModel.setRowCount(0);
            confirmHandoverBtn.setEnabled(false);
            setStatusBanner("❌ " + ex.getMessage(), UITheme.DANGER_LIGHT, UITheme.DANGER);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid / Unpaid Token", JOptionPane.ERROR_MESSAGE);

        } catch (SQLException ex) {
            setStatusBanner("Database error: " + ex.getMessage(), UITheme.DANGER_LIGHT, UITheme.DANGER);
        }
    }

    private void confirmHandoverAction() {
        if (verifiedOrder == null) return;

        int choice = JOptionPane.showConfirmDialog(this,
                "Confirm physical handover of Order #" + verifiedOrder.getOrderId() + " to student " + verifiedOrder.getStudentName() + "?\n\n" +
                        "This token will be permanently marked COLLECTED.",
                "Confirm Handover", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) return;

        confirmHandoverBtn.setEnabled(false);
        try {
            boolean success = handoverService.confirmHandover(verifiedOrder.getTokenNumber(), admin.getAdminId());
            if (success) {
                setStatusBanner("🎉 Order #" + verifiedOrder.getOrderId() + " Handover Confirmed! Token is now EXPIRED/USED.",
                        UITheme.SUCCESS_LIGHT, UITheme.SUCCESS);
                JOptionPane.showMessageDialog(this, "Handover confirmed successfully!\nOrder status marked as COLLECTED.",
                        "Handover Complete", JOptionPane.INFORMATION_MESSAGE);

                tokenInputField.setText("");
                verifiedOrder = null;
                verifyItemsTableModel.setRowCount(0);

                refreshDashboardStatsAsync();
                loadOrdersAsync();
            }
        } catch (AlreadyCollectedException ex) {
            setStatusBanner("⛔ " + ex.getMessage(), UITheme.DANGER_LIGHT, UITheme.DANGER);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Handover Rejected", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            setStatusBanner("Handover failed: " + ex.getMessage(), UITheme.DANGER_LIGHT, UITheme.DANGER);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadQrImageAction() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Saved QR Code Image");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                String decoded = QRUtil.decodeQRCode(file);
                String extractedToken = QRUtil.extractTokenNumber(decoded);
                tokenInputField.setText(extractedToken);
                verifyTokenAction();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Could not decode QR code from image:\n" + ex.getMessage(),
                        "QR Decode Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void setStatusBanner(String text, Color bg, Color fg) {
        verifyStatusBanner.setText(text);
        verifyStatusBanner.setBackground(bg);
        verifyStatusBanner.setForeground(fg);
    }

    // ==============================================================
    // TAB 2: DASHBOARD & ANALYTICS
    // ==============================================================
    private JPanel buildAnalyticsTab() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(UITheme.BG_DARK);
        panel.setBorder(new EmptyBorder(25, 25, 25, 25));

        // Metric Cards Grid
        JPanel metricsGrid = new JPanel(new GridLayout(2, 2, 20, 20));
        metricsGrid.setOpaque(false);

        statOrdersLabel = new JLabel("0", SwingConstants.CENTER);
        statRevenueLabel = new JLabel("₹0.00", SwingConstants.CENTER);
        statPendingLabel = new JLabel("0", SwingConstants.CENTER);
        statCollectedLabel = new JLabel("0", SwingConstants.CENTER);

        metricsGrid.add(createMetricCard("Today's Total Orders", statOrdersLabel, UITheme.TEXT_PRIMARY));
        metricsGrid.add(createMetricCard("Today's Revenue", statRevenueLabel, UITheme.ACCENT_YELLOW));
        metricsGrid.add(createMetricCard("Pending Handover", statPendingLabel, UITheme.WARNING));
        metricsGrid.add(createMetricCard("Collected Orders", statCollectedLabel, UITheme.SUCCESS));

        panel.add(metricsGrid, BorderLayout.CENTER);

        // Bottom Bar with Refresh
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        UITheme.YellowButton refreshBtn = new UITheme.YellowButton("↻ Refresh Analytics");
        refreshBtn.addActionListener(e -> refreshDashboardStatsAsync());
        bottom.add(refreshBtn);

        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createMetricCard(String title, JLabel valueLabel, Color accentColor) {
        UITheme.CardPanel card = new UITheme.CardPanel(18);
        card.setLayout(new BorderLayout(10, 10));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(new EmptyBorder(24, 20, 24, 20));

        JLabel titleLbl = new JLabel(title, SwingConstants.CENTER);
        titleLbl.setFont(UITheme.FONT_HEADER_SMALL);
        titleLbl.setForeground(UITheme.TEXT_SECONDARY);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 36));
        valueLabel.setForeground(accentColor);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private void refreshDashboardStatsAsync() {
        SwingWorker<DashboardStats, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardStats doInBackground() throws Exception {
                return dashboardDAO.getTodayStats();
            }

            @Override
            protected void done() {
                try {
                    DashboardStats s = get();
                    statOrdersLabel.setText(String.valueOf(s.getTotalOrdersToday()));
                    statRevenueLabel.setText("₹" + s.getTotalRevenueToday());
                    statPendingLabel.setText(String.valueOf(s.getPendingOrders()));
                    statCollectedLabel.setText(String.valueOf(s.getCollectedOrdersToday()));
                } catch (Exception ex) {
                    System.err.println("Dashboard stats load error: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    // ==============================================================
    // TAB 3: FOOD MENU CRUD
    // ==============================================================
    private JPanel buildMenuCrudTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(UITheme.BG_DARK);
        panel.setBorder(new EmptyBorder(18, 24, 18, 24));

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        toolbar.setOpaque(false);

        UITheme.YellowButton addBtn = new UITheme.YellowButton("+ Add Food Item");
        addBtn.addActionListener(e -> addFoodItemAction());

        UITheme.DarkButton editBtn = new UITheme.DarkButton("Edit Selected");
        editBtn.addActionListener(e -> editFoodItemAction());

        UITheme.DarkButton toggleBtn = new UITheme.DarkButton("Toggle Availability");
        toggleBtn.addActionListener(e -> toggleFoodAvailabilityAction());

        UITheme.DarkButton deleteBtn = new UITheme.DarkButton("Delete Item", UITheme.DANGER_LIGHT, new Color(0x55, 0x22, 0x22), UITheme.DANGER);
        deleteBtn.addActionListener(e -> deleteFoodItemAction());

        UITheme.DarkButton refreshBtn = new UITheme.DarkButton("↻ Refresh");
        refreshBtn.addActionListener(e -> loadMenuItemsAsync());

        toolbar.add(addBtn);
        toolbar.add(editBtn);
        toolbar.add(toggleBtn);
        toolbar.add(deleteBtn);
        toolbar.add(refreshBtn);

        panel.add(toolbar, BorderLayout.NORTH);

        // Menu Table
        String[] cols = {"ID", "Name", "Category", "Price", "Available", "Image File", "Description"};
        menuTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        menuTable = new JTable(menuTableModel);
        menuTable.setRowHeight(34);
        menuTable.setFont(UITheme.FONT_BODY);
        menuTable.setBackground(UITheme.CARD_BG);
        menuTable.setForeground(UITheme.TEXT_PRIMARY);
        menuTable.setGridColor(UITheme.BORDER);
        menuTable.setSelectionBackground(new Color(0x32, 0x32, 0x42));
        menuTable.setSelectionForeground(UITheme.ACCENT_YELLOW);
        menuTable.getTableHeader().setFont(UITheme.FONT_HEADER_SMALL);
        menuTable.getTableHeader().setBackground(UITheme.BG_PANEL);
        menuTable.getTableHeader().setForeground(UITheme.ACCENT_YELLOW);

        menuTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        menuTable.getColumnModel().getColumn(1).setPreferredWidth(160);
        menuTable.getColumnModel().getColumn(2).setPreferredWidth(90);
        menuTable.getColumnModel().getColumn(3).setPreferredWidth(70);
        menuTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        menuTable.getColumnModel().getColumn(5).setPreferredWidth(120);
        menuTable.getColumnModel().getColumn(6).setPreferredWidth(260);

        JScrollPane scroll = new JScrollPane(menuTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(UITheme.CARD_BG);
        scroll.getVerticalScrollBar().setUI(new UITheme.DarkScrollBarUI());
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private void loadMenuItemsAsync() {
        SwingWorker<List<FoodItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<FoodItem> doInBackground() throws Exception {
                return menuService.getAllMenuItemsForAdmin();
            }

            @Override
            protected void done() {
                try {
                    currentMenuList = get();
                    menuTableModel.setRowCount(0);
                    for (FoodItem f : currentMenuList) {
                        menuTableModel.addRow(new Object[]{
                                f.getItemId(),
                                f.getName(),
                                f.getCategory(),
                                "₹" + f.getPrice(),
                                f.isAvailable() ? "YES" : "NO",
                                f.getImageUrl() != null ? f.getImageUrl() : "None",
                                f.getDescription()
                        });
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(AdminDashboardFrame.this, "Error loading menu: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void addFoodItemAction() {
        FoodItemDialog dialog = new FoodItemDialog(this, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            FoodItem created = dialog.getCreatedItem();
            try {
                menuService.addFoodItem(created);
                JOptionPane.showMessageDialog(this, "Food item '" + created.getName() + "' added successfully!");
                loadMenuItemsAsync();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void editFoodItemAction() {
        int row = menuTable.getSelectedRow();
        if (row < 0 || row >= currentMenuList.size()) {
            JOptionPane.showMessageDialog(this, "Please select a food item to edit.");
            return;
        }

        FoodItem item = currentMenuList.get(row);
        FoodItemDialog dialog = new FoodItemDialog(this, item);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            try {
                menuService.updateFoodItem(item);
                JOptionPane.showMessageDialog(this, "Food item updated successfully!");
                loadMenuItemsAsync();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void toggleFoodAvailabilityAction() {
        int row = menuTable.getSelectedRow();
        if (row < 0 || row >= currentMenuList.size()) {
            JOptionPane.showMessageDialog(this, "Please select a food item to toggle availability.");
            return;
        }

        FoodItem item = currentMenuList.get(row);
        boolean newStatus = !item.isAvailable();
        try {
            menuService.toggleAvailability(item.getItemId(), newStatus);
            loadMenuItemsAsync();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    private void deleteFoodItemAction() {
        int row = menuTable.getSelectedRow();
        if (row < 0 || row >= currentMenuList.size()) {
            JOptionPane.showMessageDialog(this, "Please select a food item to delete.");
            return;
        }

        FoodItem item = currentMenuList.get(row);
        int ans = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete '" + item.getName() + "'?\n(Past orders containing this item will safely retain item snapshot).",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (ans == JOptionPane.YES_OPTION) {
            try {
                menuService.deleteFoodItem(item.getItemId());
                loadMenuItemsAsync();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            }
        }
    }

    // ==============================================================
    // TAB 4: ORDERS & STATUS ADVANCEMENT
    // ==============================================================
    private JPanel buildOrdersTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(UITheme.BG_DARK);
        panel.setBorder(new EmptyBorder(18, 24, 18, 24));

        // Filter Bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);

        JLabel filterLbl = new JLabel("Status:");
        filterLbl.setFont(UITheme.FONT_BODY_BOLD);
        filterLbl.setForeground(UITheme.TEXT_SECONDARY);

        orderStatusFilter = new JComboBox<>(new String[]{"ALL", "PLACED", "PREPARING", "READY", "COLLECTED", "CANCELLED"});
        orderStatusFilter.setFont(UITheme.FONT_BODY);
        orderStatusFilter.setBackground(UITheme.INPUT_BG);
        orderStatusFilter.setForeground(UITheme.TEXT_PRIMARY);
        orderStatusFilter.addActionListener(e -> loadOrdersAsync());

        JLabel searchLbl = new JLabel("Search:");
        searchLbl.setFont(UITheme.FONT_BODY_BOLD);
        searchLbl.setForeground(UITheme.TEXT_SECONDARY);

        orderSearchField = new UITheme.ModernTextField();
        orderSearchField.setPreferredSize(new Dimension(180, 36));
        orderSearchField.putClientProperty("JTextField.placeholderText", "Token or Student...");
        orderSearchField.addActionListener(e -> loadOrdersAsync());

        UITheme.DarkButton searchBtn = new UITheme.DarkButton("Filter");
        searchBtn.addActionListener(e -> loadOrdersAsync());

        UITheme.YellowButton updateStatusBtn = new UITheme.YellowButton("Update Status");
        updateStatusBtn.addActionListener(e -> updateOrderStatusAction());

        filterBar.add(filterLbl);
        filterBar.add(orderStatusFilter);
        filterBar.add(searchLbl);
        filterBar.add(orderSearchField);
        filterBar.add(searchBtn);
        filterBar.add(updateStatusBtn);

        panel.add(filterBar, BorderLayout.NORTH);

        // Orders Table
        String[] cols = {"Order ID", "Date", "Token Number", "Student", "Items Summary", "Total", "Status"};
        ordersTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        ordersTable = new JTable(ordersTableModel);
        ordersTable.setRowHeight(34);
        ordersTable.setFont(UITheme.FONT_BODY);
        ordersTable.setBackground(UITheme.CARD_BG);
        ordersTable.setForeground(UITheme.TEXT_PRIMARY);
        ordersTable.setGridColor(UITheme.BORDER);
        ordersTable.setSelectionBackground(new Color(0x32, 0x32, 0x42));
        ordersTable.setSelectionForeground(UITheme.ACCENT_YELLOW);
        ordersTable.getTableHeader().setFont(UITheme.FONT_HEADER_SMALL);
        ordersTable.getTableHeader().setBackground(UITheme.BG_PANEL);
        ordersTable.getTableHeader().setForeground(UITheme.ACCENT_YELLOW);

        ordersTable.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                String val = value != null ? value.toString() : "";
                return new UITheme.BadgeLabel(val, val);
            }
        });

        JScrollPane scroll = new JScrollPane(ordersTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(UITheme.CARD_BG);
        scroll.getVerticalScrollBar().setUI(new UITheme.DarkScrollBarUI());
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private void loadOrdersAsync() {
        String filter = (String) orderStatusFilter.getSelectedItem();
        String search = orderSearchField.getText().trim();

        SwingWorker<List<Order>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Order> doInBackground() throws Exception {
                return orderService.getAllOrders(filter, search);
            }

            @Override
            protected void done() {
                try {
                    currentOrdersList = get();
                    ordersTableModel.setRowCount(0);
                    for (Order o : currentOrdersList) {
                        ordersTableModel.addRow(new Object[]{
                                "#" + o.getOrderId(),
                                o.getCreatedAt() != null ? o.getCreatedAt().toString().substring(0, 16) : "",
                                o.getTokenNumber(),
                                o.getStudentName() + " (" + o.getStudentRollNo() + ")",
                                o.getItemsSummary(),
                                "₹" + o.getTotalAmount(),
                                o.getStatus()
                        });
                    }
                } catch (Exception ex) {
                    System.err.println("Load orders error: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void updateOrderStatusAction() {
        int row = ordersTable.getSelectedRow();
        if (row < 0 || row >= currentOrdersList.size()) {
            JOptionPane.showMessageDialog(this, "Please select an order to update status.");
            return;
        }

        Order o = currentOrdersList.get(row);
        String[] statuses = {"PLACED", "PREPARING", "READY", "COLLECTED", "CANCELLED"};
        String selected = (String) JOptionPane.showInputDialog(this,
                "Select new status for Order #" + o.getOrderId() + " (" + o.getTokenNumber() + "):",
                "Update Order Status", JOptionPane.QUESTION_MESSAGE, null, statuses, o.getStatus());

        if (selected != null && !selected.equals(o.getStatus())) {
            try {
                orderService.updateOrderStatus(o.getOrderId(), selected);
                loadOrdersAsync();
                refreshDashboardStatsAsync();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            }
        }
    }

    // ==============================================================
    // TAB 5: STUDENT DIRECTORY
    // ==============================================================
    private JPanel buildStudentsTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(UITheme.BG_DARK);
        panel.setBorder(new EmptyBorder(18, 24, 18, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("REGISTERED CAMPUS STUDENTS");
        title.setFont(UITheme.FONT_HEADER_SMALL);
        title.setForeground(UITheme.TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);

        UITheme.DarkButton refBtn = new UITheme.DarkButton("↻ Refresh");
        refBtn.addActionListener(e -> loadStudentsAsync());
        header.add(refBtn, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        String[] cols = {"Student ID", "Roll Number", "Full Name", "Email", "Phone", "Registered At"};
        studentsTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        studentsTable = new JTable(studentsTableModel);
        studentsTable.setRowHeight(32);
        studentsTable.setFont(UITheme.FONT_BODY);
        studentsTable.setBackground(UITheme.CARD_BG);
        studentsTable.setForeground(UITheme.TEXT_PRIMARY);
        studentsTable.setGridColor(UITheme.BORDER);
        studentsTable.setSelectionBackground(new Color(0x32, 0x32, 0x42));
        studentsTable.setSelectionForeground(UITheme.ACCENT_YELLOW);
        studentsTable.getTableHeader().setFont(UITheme.FONT_HEADER_SMALL);
        studentsTable.getTableHeader().setBackground(UITheme.BG_PANEL);
        studentsTable.getTableHeader().setForeground(UITheme.ACCENT_YELLOW);

        JScrollPane scroll = new JScrollPane(studentsTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(UITheme.CARD_BG);
        scroll.getVerticalScrollBar().setUI(new UITheme.DarkScrollBarUI());
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private void loadStudentsAsync() {
        SwingWorker<List<Student>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Student> doInBackground() throws Exception {
                return studentDAO.findAll();
            }

            @Override
            protected void done() {
                try {
                    List<Student> list = get();
                    studentsTableModel.setRowCount(0);
                    for (Student s : list) {
                        studentsTableModel.addRow(new Object[]{
                                s.getStudentId(),
                                s.getRollNo(),
                                s.getFullName(),
                                s.getEmail(),
                                s.getPhone(),
                                s.getCreatedAt() != null ? s.getCreatedAt().toString().substring(0, 16) : ""
                        });
                    }
                } catch (Exception ex) {
                    System.err.println("Load students error: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void logoutAction() {
        int ans = JOptionPane.showConfirmDialog(this, "Are you sure you want to log out of the admin console?",
                "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (ans == JOptionPane.YES_OPTION) {
            dispose();
            com.canteen.ui.LoginFrame loginFrame = new com.canteen.ui.LoginFrame();
            loginFrame.setVisible(true);
        }
    }
}
