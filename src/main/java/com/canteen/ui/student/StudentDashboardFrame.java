package com.canteen.ui.student;

import com.canteen.model.*;
import com.canteen.service.MenuService;
import com.canteen.ui.theme.UITheme;
import com.canteen.util.ImageLoader;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.List;

/**
 * Modern Dark Restaurant Student Dashboard.
 * Features:
 * - Top Bar: "CAMPUS CANTEEN", navigation tabs (Menu, My Orders, Profile), student info & Logout
 * - Hero Banner: "BEST QUALITY FOOD", search box, category chips (All, Breakfast, Snacks, Meals, Beverages)
 * - Responsive Card GRID (3-4 cards/row, scrollable, strictly no horizontal scrollbar)
 * - Food Card: Rounded photo (asynchronous load + placeholder), category badge, name, description, yellow price, [ - ] qty [ + ] controls
 * - Two-way synchronized Cart sidebar with item count, subtotal, large yellow bill total, and checkout button.
 */
public class StudentDashboardFrame extends JFrame {

    private final Student student;
    private final Cart cart = new Cart();
    private final MenuService menuService = new MenuService();

    // Top Navigation
    private UITheme.NavTabButton navMenuTab;
    private UITheme.NavTabButton navOrdersTab;
    private UITheme.NavTabButton navProfileTab;

    // Menu Explorer
    private UITheme.ModernTextField searchField;
    private final List<UITheme.CategoryChip> categoryChips = new ArrayList<>();
    private String activeCategory = "All";
    private ResponsiveCardGridPanel menuGridPanel;
    private JScrollPane menuScrollPane;
    private List<FoodItem> currentMenuItems = new ArrayList<>();

    // Map tracking active card UI controls for instant two-way synchronization
    private final Map<Integer, CardQtyHolder> cardHoldersMap = new HashMap<>();

    // Cart Components
    private DefaultTableModel cartTableModel;
    private JTable cartTable;
    private JLabel cartTotalLabel;
    private JLabel cartCountLabel;
    private UITheme.YellowButton checkoutButton;

    private static class CardQtyHolder {
        final JLabel qtyLabel;
        final JButton minusBtn;

        CardQtyHolder(JLabel qtyLabel, JButton minusBtn) {
            this.qtyLabel = qtyLabel;
            this.minusBtn = minusBtn;
        }
    }

    public StudentDashboardFrame(Student student) {
        super("Campus Canteen - Student Ordering Portal");
        this.student = student;
        UITheme.applySystemLookAndFeel();
        initComponents();
        setSize(1240, 800);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loadMenuAsync();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_DARK);

        // 1. Top Bar
        root.add(buildTopBar(), BorderLayout.NORTH);

        // 2. Main Body: Split between Menu Explorer and Cart Sidebar
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildMenuExplorerPanel(), buildCartSidebarPanel());
        splitPane.setResizeWeight(0.70);
        splitPane.setDividerSize(6);
        splitPane.setBorder(null);
        splitPane.setBackground(UITheme.BG_DARK);

        root.add(splitPane, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildTopBar() {
        JPanel nav = new JPanel(new BorderLayout());
        nav.setBackground(UITheme.BG_PANEL);
        nav.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                new EmptyBorder(8, 24, 8, 24)
        ));

        // Brand / Logo (Utensil & Warm Yellow Typography)
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);

        // Stylized circular logo badge
        JLabel logoBadge = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.setupAntialiasing(g2);
                g2.setColor(UITheme.ACCENT_YELLOW);
                g2.fillOval(0, 0, 32, 32);
                g2.setColor(UITheme.ACCENT_DARK_TEXT);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                String txt = "CC";
                g2.drawString(txt, (32 - fm.stringWidth(txt)) / 2, 21);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(32, 32);
            }
        };

        JLabel logoText = new JLabel("CAMPUS CANTEEN");
        logoText.setFont(UITheme.FONT_HEADER_LARGE);
        logoText.setForeground(Color.WHITE);

        brand.add(logoBadge);
        brand.add(logoText);

        // Center Navigation Tabs with Yellow Underline on Active
        JPanel navCenter = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        navCenter.setOpaque(false);

        navMenuTab = new UITheme.NavTabButton("Menu", true);
        navOrdersTab = new UITheme.NavTabButton("My Orders", false);
        navProfileTab = new UITheme.NavTabButton("Profile", false);

        navMenuTab.addActionListener(e -> {
            navMenuTab.setActive(true);
            navOrdersTab.setActive(false);
            navProfileTab.setActive(false);
        });

        navOrdersTab.addActionListener(e -> {
            navOrdersTab.setActive(true);
            navMenuTab.setActive(false);
            navProfileTab.setActive(false);
            OrderHistoryDialog dialog = new OrderHistoryDialog(this, student.getStudentId());
            dialog.setVisible(true);
            // Return active highlight to menu after closing
            navMenuTab.setActive(true);
            navOrdersTab.setActive(false);
        });

        navProfileTab.addActionListener(e -> {
            navProfileTab.setActive(true);
            showProfileDialog();
            navMenuTab.setActive(true);
            navProfileTab.setActive(false);
        });

        navCenter.add(navMenuTab);
        navCenter.add(navOrdersTab);
        navCenter.add(navProfileTab);

        // Right Actions (Student Info + Logout)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        actions.setOpaque(false);

        JLabel studentBadge = new JLabel(student.getFullName() + " (" + student.getRollNo() + ")");
        studentBadge.setFont(UITheme.FONT_BODY_BOLD);
        studentBadge.setForeground(UITheme.TEXT_PRIMARY);

        UITheme.DarkButton logoutBtn = new UITheme.DarkButton("Logout");
        logoutBtn.addActionListener(e -> logoutAction());

        actions.add(studentBadge);
        actions.add(logoutBtn);

        nav.add(brand, BorderLayout.WEST);
        nav.add(navCenter, BorderLayout.CENTER);
        nav.add(actions, BorderLayout.EAST);

        return nav;
    }

    private JPanel buildMenuExplorerPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(UITheme.BG_DARK);
        panel.setBorder(new EmptyBorder(16, 20, 16, 12));

        // 1. Top Hero Banner Strip ("BEST QUALITY FOOD" + Search + Category Chips)
        panel.add(buildHeroStrip(), BorderLayout.NORTH);

        // 2. Responsive Grid of Food Cards
        menuGridPanel = new ResponsiveCardGridPanel();

        menuScrollPane = new JScrollPane(menuGridPanel);
        menuScrollPane.setBorder(null);
        menuScrollPane.setBackground(UITheme.BG_DARK);
        menuScrollPane.getViewport().setBackground(UITheme.BG_DARK);
        menuScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        menuScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        menuScrollPane.getVerticalScrollBar().setUI(new UITheme.DarkScrollBarUI());
        menuScrollPane.getVerticalScrollBar().setUnitIncrement(18);

        // Relayout cards when viewport resizes to maintain 3-4 cards per row
        menuScrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                menuGridPanel.recalculateColumns(menuScrollPane.getViewport().getWidth());
            }
        });

        panel.add(menuScrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel buildHeroStrip() {
        UITheme.CardPanel hero = new UITheme.CardPanel(16);
        hero.setLayout(new BorderLayout(12, 12));
        hero.setBackground(UITheme.CARD_BG);
        hero.setBorder(new EmptyBorder(16, 20, 16, 20));

        // Title and Subtitle
        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel heroTitle = new JLabel("BEST QUALITY FOOD");
        heroTitle.setFont(UITheme.FONT_HEADER_LARGE);
        heroTitle.setForeground(UITheme.TEXT_PRIMARY);

        JLabel heroSub = new JLabel("Freshly prepared chef specialties, snacks, and beverages for campus dining.");
        heroSub.setFont(UITheme.FONT_BODY);
        heroSub.setForeground(UITheme.TEXT_SECONDARY);

        titleBox.add(heroTitle);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(heroSub);

        // Filter & Search Controls
        JPanel controlsRow = new JPanel(new BorderLayout(14, 8));
        controlsRow.setOpaque(false);

        // Search Input
        searchField = new UITheme.ModernTextField();
        searchField.setFont(UITheme.FONT_BODY);
        searchField.setPreferredSize(new Dimension(240, 36));
        searchField.putClientProperty("JTextField.placeholderText", "Search food by name or description...");
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                filterMenuLocally();
            }
        });

        // Category Chips
        JPanel chipsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chipsPanel.setOpaque(false);

        String[] categories = {"All", "Breakfast", "Meals", "Snacks", "Beverages"};
        for (String cat : categories) {
            UITheme.CategoryChip chip = new UITheme.CategoryChip(cat, cat.equals(activeCategory));
            chip.addActionListener(e -> {
                activeCategory = cat;
                for (UITheme.CategoryChip c : categoryChips) {
                    c.setSelectedState(c.getText().equals(activeCategory));
                }
                filterMenuLocally();
            });
            categoryChips.add(chip);
            chipsPanel.add(chip);
        }

        controlsRow.add(chipsPanel, BorderLayout.WEST);
        controlsRow.add(searchField, BorderLayout.EAST);

        hero.add(titleBox, BorderLayout.NORTH);
        hero.add(controlsRow, BorderLayout.SOUTH);

        return hero;
    }

    private JPanel buildCartSidebarPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(UITheme.BG_DARK);
        panel.setBorder(new EmptyBorder(16, 8, 16, 20));

        UITheme.CardPanel cartCard = new UITheme.CardPanel(16);
        cartCard.setLayout(new BorderLayout(10, 12));
        cartCard.setBackground(UITheme.CARD_BG);
        cartCard.setBorder(new EmptyBorder(18, 18, 18, 18));

        // Cart Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("YOUR ORDER");
        title.setFont(UITheme.FONT_HEADER_MEDIUM);
        title.setForeground(UITheme.TEXT_PRIMARY);

        cartCountLabel = new JLabel("0 items");
        cartCountLabel.setFont(UITheme.FONT_SMALL_BOLD);
        cartCountLabel.setForeground(UITheme.ACCENT_YELLOW);

        header.add(title, BorderLayout.WEST);
        header.add(cartCountLabel, BorderLayout.EAST);
        cartCard.add(header, BorderLayout.NORTH);

        // Cart Table (Dark themed)
        String[] cols = {"Item", "Qty", "Price"};
        cartTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        cartTable = new JTable(cartTableModel);
        cartTable.setRowHeight(34);
        cartTable.setFont(UITheme.FONT_BODY);
        cartTable.setBackground(UITheme.INPUT_BG);
        cartTable.setForeground(UITheme.TEXT_PRIMARY);
        cartTable.setGridColor(UITheme.BORDER);
        cartTable.setSelectionBackground(new Color(0x32, 0x32, 0x42));
        cartTable.setSelectionForeground(UITheme.ACCENT_YELLOW);
        cartTable.getTableHeader().setFont(UITheme.FONT_HEADER_SMALL);
        cartTable.getTableHeader().setBackground(UITheme.BG_PANEL);
        cartTable.getTableHeader().setForeground(UITheme.ACCENT_YELLOW);

        cartTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(50);
        cartTable.getColumnModel().getColumn(2).setPreferredWidth(70);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        cartTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);

        JScrollPane scroll = new JScrollPane(cartTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(UITheme.INPUT_BG);
        scroll.getVerticalScrollBar().setUI(new UITheme.DarkScrollBarUI());
        cartCard.add(scroll, BorderLayout.CENTER);

        // Cart Bottom Controls & Summary
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setOpaque(false);

        // Action Buttons: Less, More, Remove
        JPanel qtyButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        qtyButtons.setOpaque(false);

        UITheme.DarkButton decBtn = new UITheme.DarkButton("- Less");
        decBtn.addActionListener(e -> modifySelectedCartQuantity(-1));

        UITheme.DarkButton incBtn = new UITheme.DarkButton("+ More");
        incBtn.addActionListener(e -> modifySelectedCartQuantity(1));

        UITheme.DarkButton remBtn = new UITheme.DarkButton("Remove", UITheme.DANGER_LIGHT, new Color(0x55, 0x22, 0x22), UITheme.DANGER);
        remBtn.addActionListener(e -> removeSelectedCartItem());

        qtyButtons.add(decBtn);
        qtyButtons.add(incBtn);
        qtyButtons.add(remBtn);
        bottomPanel.add(qtyButtons);
        bottomPanel.add(Box.createVerticalStrut(10));

        // Total Summary Box
        JPanel totalBox = new JPanel(new BorderLayout());
        totalBox.setOpaque(false);
        totalBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
                new EmptyBorder(12, 0, 12, 0)
        ));

        JLabel totalText = new JLabel("Bill Total Payable:");
        totalText.setFont(UITheme.FONT_BODY_BOLD);
        totalText.setForeground(UITheme.TEXT_SECONDARY);

        cartTotalLabel = new JLabel("₹0.00");
        cartTotalLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        cartTotalLabel.setForeground(UITheme.ACCENT_YELLOW);

        totalBox.add(totalText, BorderLayout.WEST);
        totalBox.add(cartTotalLabel, BorderLayout.EAST);
        bottomPanel.add(totalBox);
        bottomPanel.add(Box.createVerticalStrut(6));

        // Checkout Button (Warm Yellow, enabled only when cart has items)
        checkoutButton = new UITheme.YellowButton("Proceed to Checkout");
        checkoutButton.setEnabled(false);
        checkoutButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        checkoutButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        checkoutButton.addActionListener(e -> openCheckoutDialog());
        bottomPanel.add(checkoutButton);

        cartCard.add(bottomPanel, BorderLayout.SOUTH);
        panel.add(cartCard, BorderLayout.CENTER);

        return panel;
    }

    private void loadMenuAsync() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<List<FoodItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<FoodItem> doInBackground() throws Exception {
                return menuService.getAllMenuItemsForAdmin();
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    currentMenuItems = get();
                    filterMenuLocally();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(StudentDashboardFrame.this,
                            "Failed to load canteen menu: " + ex.getMessage(),
                            "Menu Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void filterMenuLocally() {
        String query = searchField.getText().trim().toLowerCase();

        List<FoodItem> filtered = new ArrayList<>();
        for (FoodItem item : currentMenuItems) {
            boolean matchCat = activeCategory.equals("All") || item.getCategory().equalsIgnoreCase(activeCategory);
            boolean matchQuery = query.isEmpty() ||
                    item.getName().toLowerCase().contains(query) ||
                    (item.getDescription() != null && item.getDescription().toLowerCase().contains(query));

            if (matchCat && matchQuery) {
                filtered.add(item);
            }
        }
        renderMenuCards(filtered);
    }

    private void renderMenuCards(List<FoodItem> items) {
        menuGridPanel.removeAll();
        cardHoldersMap.clear();

        if (items.isEmpty()) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            empty.setBorder(new EmptyBorder(40, 0, 0, 0));
            JLabel lbl = new JLabel("No food items match your filter criteria.");
            lbl.setFont(UITheme.FONT_BODY);
            lbl.setForeground(UITheme.TEXT_SECONDARY);
            empty.add(lbl);
            menuGridPanel.add(empty);
        } else {
            for (FoodItem item : items) {
                menuGridPanel.add(createFoodCard(item));
            }
        }

        menuGridPanel.recalculateColumns(menuScrollPane != null ? menuScrollPane.getViewport().getWidth() : 800);
        menuGridPanel.revalidate();
        menuGridPanel.repaint();
    }

    private JPanel createFoodCard(FoodItem item) {
        UITheme.CardPanel card = new UITheme.CardPanel(14);
        card.setLayout(new BorderLayout(0, 8));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(new EmptyBorder(10, 10, 12, 10));

        // 1. Food Photo on Top (Rounded top corners, high-DPI scaling)
        JLabel photoLabel = new JLabel();
        photoLabel.setPreferredSize(new Dimension(260, 140));
        photoLabel.setMinimumSize(new Dimension(200, 140));
        photoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        photoLabel.setOpaque(false);

        // Asynchronous load with smooth placeholder
        ImageLoader.loadImageAsync(item.getImageUrl(), item.getName(), item.getCategory(), 280, 140, 12, photoLabel);
        card.add(photoLabel, BorderLayout.NORTH);

        // 2. Middle Body: Category badge, Item Name, and Word-wrapped Description
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Category Tag
        JLabel catTag = new JLabel(item.getCategory().toUpperCase());
        catTag.setFont(new Font("Segoe UI", Font.BOLD, 10));
        catTag.setForeground(UITheme.ACCENT_YELLOW);

        // Name
        JLabel nameLabel = new JLabel(item.getName());
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        nameLabel.setForeground(UITheme.TEXT_PRIMARY);

        // Description (Word-wrapped, never cut off)
        JTextArea descArea = new JTextArea(item.getDescription() != null ? item.getDescription() : "");
        descArea.setFont(UITheme.FONT_SMALL);
        descArea.setForeground(UITheme.TEXT_SECONDARY);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setEditable(false);
        descArea.setFocusable(false);
        descArea.setOpaque(false);
        descArea.setRows(2);
        descArea.setBorder(new EmptyBorder(4, 0, 4, 0));

        body.add(catTag);
        body.add(Box.createVerticalStrut(2));
        body.add(nameLabel);
        body.add(Box.createVerticalStrut(4));
        body.add(descArea);
        card.add(body, BorderLayout.CENTER);

        // 3. Bottom Row: Price in Yellow + [ - ] qty [ + ] controls
        JPanel bottomRow = new JPanel(new BorderLayout(8, 0));
        bottomRow.setOpaque(false);
        bottomRow.setBorder(new EmptyBorder(4, 4, 0, 4));

        JLabel priceLabel = new JLabel("₹" + item.getPrice());
        priceLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        priceLabel.setForeground(UITheme.ACCENT_YELLOW);
        bottomRow.add(priceLabel, BorderLayout.WEST);

        if (item.isAvailable()) {
            JPanel counterBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            counterBox.setOpaque(false);

            int currentQty = cart.getQuantityForItem(item.getItemId());

            // [ - ] button using custom Java2D drawn icon (never broken emoji/box)
            UITheme.QtyButton minusBtn = new UITheme.QtyButton(false);
            minusBtn.setEnabled(currentQty > 0);

            // Quantity Display Label
            JLabel qtyLabel = new JLabel(String.valueOf(currentQty), SwingConstants.CENTER);
            qtyLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            qtyLabel.setPreferredSize(new Dimension(28, 28));
            qtyLabel.setForeground(UITheme.TEXT_PRIMARY);

            // [ + ] button
            UITheme.QtyButton plusBtn = new UITheme.QtyButton(true);

            minusBtn.addActionListener(e -> {
                cart.decrementItem(item);
                int q = cart.getQuantityForItem(item.getItemId());
                qtyLabel.setText(String.valueOf(q));
                minusBtn.setEnabled(q > 0);
                refreshCartUI();
            });

            plusBtn.addActionListener(e -> {
                cart.addItem(item);
                int q = cart.getQuantityForItem(item.getItemId());
                qtyLabel.setText(String.valueOf(q));
                minusBtn.setEnabled(true);
                refreshCartUI();
            });

            counterBox.add(minusBtn);
            counterBox.add(qtyLabel);
            counterBox.add(plusBtn);

            cardHoldersMap.put(item.getItemId(), new CardQtyHolder(qtyLabel, minusBtn));
            bottomRow.add(counterBox, BorderLayout.EAST);
        } else {
            // Unavailable badge
            JLabel unavailBadge = new JLabel("Unavailable");
            unavailBadge.setFont(UITheme.FONT_SMALL_BOLD);
            unavailBadge.setForeground(UITheme.DANGER);
            bottomRow.add(unavailBadge, BorderLayout.EAST);
        }

        card.add(bottomRow, BorderLayout.SOUTH);
        return card;
    }

    private void refreshCartUI() {
        cartTableModel.setRowCount(0);
        for (CartItem it : cart.getItems()) {
            cartTableModel.addRow(new Object[]{
                    it.getFoodItem().getName(),
                    it.getQuantity(),
                    "₹" + it.getSubtotal()
            });
        }

        cartCountLabel.setText(cart.getTotalCount() + " items");
        cartTotalLabel.setText("₹" + cart.getTotalAmount());
        checkoutButton.setEnabled(!cart.isEmpty());

        syncAllCardQuantities();
    }

    private void syncAllCardQuantities() {
        for (Map.Entry<Integer, CardQtyHolder> entry : cardHoldersMap.entrySet()) {
            int itemId = entry.getKey();
            CardQtyHolder holder = entry.getValue();
            int q = cart.getQuantityForItem(itemId);
            holder.qtyLabel.setText(String.valueOf(q));
            holder.minusBtn.setEnabled(q > 0);
        }
    }

    private void modifySelectedCartQuantity(int delta) {
        int selected = cartTable.getSelectedRow();
        if (selected < 0) return;

        List<CartItem> list = new ArrayList<>(cart.getItems());
        if (selected < list.size()) {
            CartItem it = list.get(selected);
            int newQty = it.getQuantity() + delta;
            cart.updateQuantity(it.getFoodItem().getItemId(), newQty);
            refreshCartUI();
            if (cartTable.getRowCount() > 0) {
                int nextSel = Math.min(selected, cartTable.getRowCount() - 1);
                cartTable.setRowSelectionInterval(nextSel, nextSel);
            }
        }
    }

    private void removeSelectedCartItem() {
        int selected = cartTable.getSelectedRow();
        if (selected < 0) return;

        List<CartItem> list = new ArrayList<>(cart.getItems());
        if (selected < list.size()) {
            CartItem it = list.get(selected);
            cart.removeItem(it.getFoodItem().getItemId());
            refreshCartUI();
        }
    }

    private void openCheckoutDialog() {
        if (cart.isEmpty()) return;
        CheckoutDialog dialog = new CheckoutDialog(this, student, cart);
        dialog.setVisible(true);
        if (dialog.isCheckoutSuccess()) {
            refreshCartUI();
        }
    }

    private void showProfileDialog() {
        JPanel p = new JPanel(new GridLayout(4, 2, 8, 8));
        p.setBackground(UITheme.CARD_BG);
        p.setBorder(new EmptyBorder(16, 16, 16, 16));

        p.add(createProfileLabel("Roll Number:", true));
        p.add(createProfileLabel(student.getRollNo(), false));
        p.add(createProfileLabel("Full Name:", true));
        p.add(createProfileLabel(student.getFullName(), false));
        p.add(createProfileLabel("Email:", true));
        p.add(createProfileLabel(student.getEmail(), false));
        p.add(createProfileLabel("Phone:", true));
        p.add(createProfileLabel(student.getPhone(), false));

        JOptionPane.showMessageDialog(this, p, "Student Profile", JOptionPane.PLAIN_MESSAGE);
    }

    private JLabel createProfileLabel(String text, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(bold ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
        l.setForeground(bold ? UITheme.ACCENT_YELLOW : UITheme.TEXT_PRIMARY);
        return l;
    }

    private void logoutAction() {
        int ans = JOptionPane.showConfirmDialog(this, "Are you sure you want to log out?",
                "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (ans == JOptionPane.YES_OPTION) {
            dispose();
            com.canteen.ui.LoginFrame loginFrame = new com.canteen.ui.LoginFrame();
            loginFrame.setVisible(true);
        }
    }

    /**
     * Responsive Card Grid Panel that recalculates columns (3-4 cards per row)
     * based on viewport width, completely eliminating horizontal scrollbars.
     */
    public static class ResponsiveCardGridPanel extends JPanel implements Scrollable {
        private int columns = 3;

        public ResponsiveCardGridPanel() {
            super(new GridLayout(0, 3, 14, 14));
            setOpaque(false);
            setBorder(new EmptyBorder(4, 4, 14, 4));
        }

        public void recalculateColumns(int viewportWidth) {
            int targetCols = 3;
            if (viewportWidth >= 1050) {
                targetCols = 4;
            } else if (viewportWidth >= 680) {
                targetCols = 3;
            } else {
                targetCols = 2;
            }

            if (targetCols != this.columns) {
                this.columns = targetCols;
                setLayout(new GridLayout(0, targetCols, 14, 14));
                revalidate();
                repaint();
            }
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 80;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true; // Enforces exact width matching viewport, preventing horizontal scrollbars
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
