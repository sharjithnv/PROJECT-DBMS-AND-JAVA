package com.canteen.ui.student;

import com.canteen.model.Order;
import com.canteen.service.OrderService;
import com.canteen.ui.theme.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Modern Dark Restaurant Order History Dialog.
 * Shows past orders with status chips and lets students open the Collection QR for paid orders.
 */
public class OrderHistoryDialog extends JDialog {

    private final int studentId;
    private final OrderService orderService = new OrderService();
    private DefaultTableModel tableModel;
    private JTable ordersTable;
    private List<Order> currentOrders = new ArrayList<>();

    public OrderHistoryDialog(Window parent, int studentId) {
        super(parent, "My Orders & Pickup Tokens", ModalityType.APPLICATION_MODAL);
        this.studentId = studentId;
        UITheme.applySystemLookAndFeel();

        initComponents();
        setSize(920, 560);
        setLocationRelativeTo(parent);
        loadOrdersAsync();
    }

    private void initComponents() {
        JPanel content = new JPanel(new BorderLayout(15, 15));
        content.setBackground(UITheme.BG_DARK);
        content.setBorder(new EmptyBorder(22, 24, 22, 24));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("MY ORDERS & PICKUP TOKENS");
        title.setFont(UITheme.FONT_HEADER_LARGE);
        title.setForeground(UITheme.TEXT_PRIMARY);

        JLabel sub = new JLabel("View previous orders and show collection QR tokens to canteen staff.");
        sub.setFont(UITheme.FONT_BODY);
        sub.setForeground(UITheme.TEXT_SECONDARY);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(sub);

        UITheme.DarkButton refreshBtn = new UITheme.DarkButton("Refresh");
        refreshBtn.addActionListener(e -> loadOrdersAsync());

        header.add(titleBox, BorderLayout.WEST);
        header.add(refreshBtn, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        // Table
        String[] cols = {"Order ID", "Date", "Token Number", "Items Ordered", "Total", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        ordersTable = new JTable(tableModel);
        ordersTable.setRowHeight(36);
        ordersTable.setFont(UITheme.FONT_BODY);
        ordersTable.setBackground(UITheme.CARD_BG);
        ordersTable.setForeground(UITheme.TEXT_PRIMARY);
        ordersTable.setGridColor(UITheme.BORDER);
        ordersTable.setSelectionBackground(new Color(0x32, 0x32, 0x42));
        ordersTable.setSelectionForeground(UITheme.ACCENT_YELLOW);
        ordersTable.getTableHeader().setFont(UITheme.FONT_HEADER_SMALL);
        ordersTable.getTableHeader().setBackground(UITheme.BG_PANEL);
        ordersTable.getTableHeader().setForeground(UITheme.ACCENT_YELLOW);
        ordersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Column widths
        ordersTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        ordersTable.getColumnModel().getColumn(1).setPreferredWidth(130);
        ordersTable.getColumnModel().getColumn(2).setPreferredWidth(170);
        ordersTable.getColumnModel().getColumn(3).setPreferredWidth(280);
        ordersTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        ordersTable.getColumnModel().getColumn(5).setPreferredWidth(110);

        // Status Renderer
        ordersTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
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
        content.add(scroll, BorderLayout.CENTER);

        // Bottom Actions
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        footer.setOpaque(false);

        UITheme.YellowButton viewQrBtn = new UITheme.YellowButton("View QR Code & Token");
        viewQrBtn.addActionListener(e -> viewSelectedOrderQR());

        UITheme.DarkButton closeBtn = new UITheme.DarkButton("Close");
        closeBtn.addActionListener(e -> dispose());

        footer.add(viewQrBtn);
        footer.add(closeBtn);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
    }

    private void loadOrdersAsync() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<List<Order>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Order> doInBackground() throws Exception {
                return orderService.getStudentOrderHistory(studentId);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    currentOrders = get();
                    tableModel.setRowCount(0);
                    for (Order o : currentOrders) {
                        tableModel.addRow(new Object[]{
                                "#" + o.getOrderId(),
                                o.getCreatedAt() != null ? o.getCreatedAt().toString().substring(0, 16) : "",
                                o.getTokenNumber() != null ? o.getTokenNumber() : "-",
                                o.getItemsSummary(),
                                "₹" + o.getTotalAmount(),
                                o.getStatus()
                        });
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(OrderHistoryDialog.this, "Failed loading order history: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void viewSelectedOrderQR() {
        int selectedRow = ordersTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= currentOrders.size()) {
            JOptionPane.showMessageDialog(this, "Please select an order from the table to view its QR code.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Order order = currentOrders.get(selectedRow);

        // Strict enforcement: Collection QR can never be opened for unpaid or cancelled orders
        try {
            com.canteen.model.CollectionToken token = orderService.getCollectionTokenForPaidOrder(order.getOrderId());
            if (token == null) {
                JOptionPane.showMessageDialog(this,
                        "Order #" + order.getOrderId() + " does not have an active Collection QR.\nStatus: " + order.getStatus(),
                        "No Collection QR", JOptionPane.WARNING_MESSAGE);
                return;
            }
            order.setToken(token);
            OrderSuccessDialog dialog = new OrderSuccessDialog(this, order);
            dialog.setVisible(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Collection QR Blocked", JOptionPane.ERROR_MESSAGE);
        }
    }
}
