package com.canteen.ui.student;

import com.canteen.model.*;
import com.canteen.service.CardPayment;
import com.canteen.service.OrderService;
import com.canteen.service.PaymentMethod;
import com.canteen.service.UpiPayment;
import com.canteen.ui.theme.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modern Dark Restaurant Checkout Dialog.
 * Select payment method (Demo UPI / Campus Smart Card), enter kitchen notes, and proceed to Payment QR #1.
 */
public class CheckoutDialog extends JDialog {

    private final Student student;
    private final Cart cart;
    private final OrderService orderService = new OrderService();
    private boolean checkoutSuccess = false;

    private JRadioButton upiRadio;
    private JRadioButton cardRadio;
    private UITheme.ModernTextField notesField;
    private UITheme.YellowButton proceedButton;
    private JLabel totalAmountLabel;

    public CheckoutDialog(Window parent, Student student, Cart cart) {
        super(parent, "Confirm Order & Payment Method", ModalityType.APPLICATION_MODAL);
        this.student = student;
        this.cart = cart;
        UITheme.applySystemLookAndFeel();
        initComponents();
        setSize(480, 520);
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void initComponents() {
        JPanel content = new JPanel(new BorderLayout(15, 15));
        content.setBackground(UITheme.BG_DARK);
        content.setBorder(new EmptyBorder(24, 24, 24, 24));

        // Header
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("CHECKOUT & PAYMENT");
        title.setFont(UITheme.FONT_HEADER_LARGE);
        title.setForeground(UITheme.TEXT_PRIMARY);

        JLabel sub = new JLabel("Choose payment mode to generate Payment QR #1 authorization.");
        sub.setFont(UITheme.FONT_BODY);
        sub.setForeground(UITheme.TEXT_SECONDARY);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(sub);
        content.add(header, BorderLayout.NORTH);

        // Center card
        UITheme.CardPanel card = new UITheme.CardPanel(16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        // Bill Summary Bar
        JPanel summaryBox = new JPanel(new BorderLayout());
        summaryBox.setOpaque(false);
        summaryBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                new EmptyBorder(0, 0, 12, 0)
        ));

        JLabel totalTxt = new JLabel("Total Payable:");
        totalTxt.setFont(UITheme.FONT_BODY_BOLD);
        totalTxt.setForeground(UITheme.TEXT_SECONDARY);

        totalAmountLabel = new JLabel("₹" + cart.getTotalAmount());
        totalAmountLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        totalAmountLabel.setForeground(UITheme.ACCENT_YELLOW);

        summaryBox.add(totalTxt, BorderLayout.WEST);
        summaryBox.add(totalAmountLabel, BorderLayout.EAST);
        card.add(summaryBox);
        card.add(Box.createVerticalStrut(14));

        // Payment Options
        JLabel methodLabel = new JLabel("SELECT PAYMENT MODE");
        methodLabel.setFont(UITheme.FONT_SMALL_BOLD);
        methodLabel.setForeground(UITheme.TEXT_SECONDARY);
        card.add(methodLabel);
        card.add(Box.createVerticalStrut(10));

        upiRadio = new JRadioButton("Demo UPI (Google Pay / PhonePe / Paytm)", true);
        upiRadio.setFont(UITheme.FONT_BODY_BOLD);
        upiRadio.setForeground(UITheme.TEXT_PRIMARY);
        upiRadio.setOpaque(false);
        upiRadio.setFocusPainted(false);

        cardRadio = new JRadioButton("Campus Dining Smart Card", false);
        cardRadio.setFont(UITheme.FONT_BODY_BOLD);
        cardRadio.setForeground(UITheme.TEXT_PRIMARY);
        cardRadio.setOpaque(false);
        cardRadio.setFocusPainted(false);

        ButtonGroup group = new ButtonGroup();
        group.add(upiRadio);
        group.add(cardRadio);

        card.add(upiRadio);
        card.add(Box.createVerticalStrut(8));
        card.add(cardRadio);
        card.add(Box.createVerticalStrut(16));

        // Special Instructions
        JLabel notesLabel = new JLabel("KITCHEN SPECIAL NOTES (OPTIONAL)");
        notesLabel.setFont(UITheme.FONT_SMALL_BOLD);
        notesLabel.setForeground(UITheme.TEXT_SECONDARY);
        card.add(notesLabel);
        card.add(Box.createVerticalStrut(6));

        notesField = new UITheme.ModernTextField();
        notesField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        card.add(notesField);

        content.add(card, BorderLayout.CENTER);

        // Footer Actions
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        footer.setOpaque(false);

        UITheme.DarkButton cancelBtn = new UITheme.DarkButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());

        proceedButton = new UITheme.YellowButton("Proceed to Payment (QR #1)");
        proceedButton.addActionListener(e -> proceedToPaymentAction());

        footer.add(cancelBtn);
        footer.add(proceedButton);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
    }

    private void proceedToPaymentAction() {
        proceedButton.setEnabled(false);
        proceedButton.setText("Creating Order...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        PaymentMethod selectedMethod = upiRadio.isSelected() ? new UpiPayment() : new CardPayment();
        String paymentMode = selectedMethod.getModeCode();
        String notes = notesField.getText().trim();

        SwingWorker<Order, Void> worker = new SwingWorker<>() {
            @Override
            protected Order doInBackground() throws Exception {
                return orderService.createPendingOrder(student, cart, notes, paymentMode);
            }

            @Override
            protected void done() {
                proceedButton.setEnabled(true);
                proceedButton.setText("Proceed to Payment (QR #1)");
                setCursor(Cursor.getDefaultCursor());

                try {
                    Order pendingOrder = get();
                    dispose(); // Close checkout dialog

                    // Launch Payment screen with QR #1 and 5-minute countdown (poll-only)
                    PaymentDialog paymentDialog = new PaymentDialog(getOwner(), student, pendingOrder, cart);
                    paymentDialog.setVisible(true);

                    if (paymentDialog.isPaymentConfirmed()) {
                        checkoutSuccess = true;
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(CheckoutDialog.this,
                            "Failed to initiate order: " + cause.getMessage(),
                            "Order Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    public boolean isCheckoutSuccess() {
        return checkoutSuccess;
    }
}
