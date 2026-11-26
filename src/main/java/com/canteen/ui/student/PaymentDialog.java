package com.canteen.ui.student;

import com.canteen.model.Cart;
import com.canteen.model.Order;
import com.canteen.model.Payment;
import com.canteen.model.Student;
import com.canteen.service.OrderService;
import com.canteen.service.PaymentService;
import com.canteen.ui.theme.UITheme;
import com.canteen.util.QRUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Screen displaying Payment QR #1 with a 5-minute countdown timer and animated waiting status.
 * SECURITY: The student screen has NO button to mark payment SUCCESS.
 * It ONLY polls the database every 2 seconds for server-side payment confirmation.
 */
public class PaymentDialog extends JDialog {

    private final Student student;
    private final Order pendingOrder;
    private final Cart cart;
    private final OrderService orderService = new OrderService();
    private final PaymentService paymentService = new PaymentService();

    private Timer countdownTimer;
    private Timer pollingTimer;
    private Timer animationTimer;

    private int remainingSeconds = 300; // 5 minutes = 300 seconds
    private int dotCount = 0;

    private JLabel timerLabel;
    private JLabel waitingStatusLabel;
    private UITheme.DarkButton cancelBtn;
    private JPanel mainContentPanel;
    private CardLayout cardLayout;

    private boolean paymentConfirmed = false;
    private boolean isClosing = false;

    public PaymentDialog(Window parent, Student student, Order pendingOrder, Cart cart) {
        super(parent, "Scan QR #1 to Pay", ModalityType.APPLICATION_MODAL);
        this.student = student;
        this.pendingOrder = pendingOrder;
        this.cart = cart;
        UITheme.applySystemLookAndFeel();

        initComponents();
        setSize(500, 720);
        setLocationRelativeTo(parent);
        setResizable(false);

        startTimers();
    }

    private void initComponents() {
        cardLayout = new CardLayout();
        mainContentPanel = new JPanel(cardLayout);
        mainContentPanel.setBackground(UITheme.BG_DARK);

        // View 1: Payment QR and Waiting screen
        JPanel paymentView = buildPaymentView();
        mainContentPanel.add(paymentView, "PAYMENT_VIEW");

        setContentPane(mainContentPanel);

        // Close hook to safely cancel order if unpaid
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                cancelPaymentAction();
            }
        });
    }

    private JPanel buildPaymentView() {
        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBackground(UITheme.BG_DARK);
        content.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Header
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("PAYMENT AUTHORIZATION - QR #1", SwingConstants.CENTER);
        title.setFont(UITheme.FONT_HEADER_MEDIUM);
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Demo Payment alert label
        JPanel alertBanner = new JPanel(new BorderLayout());
        alertBanner.setBackground(new Color(0x28, 0x24, 0x14));
        alertBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x60, 0x50, 0x20), 1),
                new EmptyBorder(6, 12, 6, 12)
        ));
        JLabel alertText = new JLabel("<html><center><font color='#FFC93C'><b>DEMO PAYMENT SIMULATOR</b></font><br><font color='#D1D5DB'>Scan QR #1 using PaymentSimulatorApp to authorize.</font></center></html>", SwingConstants.CENTER);
        alertText.setFont(UITheme.FONT_SMALL);
        alertBanner.add(alertText, BorderLayout.CENTER);
        alertBanner.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Countdown Timer Label
        JPanel timerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        timerPanel.setOpaque(false);
        JLabel timerPrompt = new JLabel("Window Expires In:");
        timerPrompt.setFont(UITheme.FONT_BODY_BOLD);
        timerPrompt.setForeground(UITheme.TEXT_SECONDARY);

        timerLabel = new JLabel("05:00", SwingConstants.CENTER);
        timerLabel.setFont(new Font("Consolas", Font.BOLD, 18));
        timerLabel.setForeground(UITheme.ACCENT_YELLOW);

        timerPanel.add(timerPrompt);
        timerPanel.add(timerLabel);
        timerPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(alertBanner);
        header.add(Box.createVerticalStrut(8));
        header.add(timerPanel);

        content.add(header, BorderLayout.NORTH);

        // Center Card with White QR Container and Animated Waiting
        UITheme.CardPanel card = new UITheme.CardPanel(16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        // White rounded square container for high-contrast QR scannability
        JPanel qrWhiteBox = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.setupAntialiasing(g2);
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.dispose();
            }
        };
        qrWhiteBox.setOpaque(false);
        qrWhiteBox.setPreferredSize(new Dimension(210, 210));
        qrWhiteBox.setMaximumSize(new Dimension(210, 210));
        qrWhiteBox.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel qrImageLabel = new JLabel();
        try {
            String paymentPayload = orderService.getPaymentQrPayload(pendingOrder);
            BufferedImage qrImage = QRUtil.generateQRCodeImage(paymentPayload, 190, 190);
            qrImageLabel.setIcon(new ImageIcon(qrImage));
        } catch (Exception ex) {
            qrImageLabel.setText("QR Error: " + ex.getMessage());
            qrImageLabel.setForeground(UITheme.DANGER);
        }
        qrWhiteBox.add(qrImageLabel);

        JLabel qrCaption = new JLabel("Scan with UPI Payment Simulator App", SwingConstants.CENTER);
        qrCaption.setFont(UITheme.FONT_SMALL);
        qrCaption.setForeground(UITheme.TEXT_SECONDARY);
        qrCaption.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Order Summary Bar
        JPanel summaryPanel = new JPanel(new GridLayout(3, 2, 4, 4));
        summaryPanel.setOpaque(false);
        summaryPanel.setBorder(new EmptyBorder(10, 10, 6, 10));

        summaryPanel.add(createLabel("Order ID:", true));
        summaryPanel.add(createLabel("#" + pendingOrder.getOrderId(), false));

        summaryPanel.add(createLabel("Total Amount:", true));
        JLabel totalVal = createLabel("₹" + pendingOrder.getTotalAmount(), false);
        totalVal.setFont(new Font("Segoe UI", Font.BOLD, 15));
        totalVal.setForeground(UITheme.ACCENT_YELLOW);
        summaryPanel.add(totalVal);

        summaryPanel.add(createLabel("Items:", true));
        summaryPanel.add(createLabel(pendingOrder.getItemsSummary(), false));

        // Animated Waiting Status Panel
        JPanel statusBox = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        statusBox.setBackground(new Color(0x1E, 0x1E, 0x26));
        statusBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1),
                new EmptyBorder(6, 12, 6, 12)
        ));
        waitingStatusLabel = new JLabel("Waiting for payment...", SwingConstants.CENTER);
        waitingStatusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        waitingStatusLabel.setForeground(UITheme.ACCENT_YELLOW);
        statusBox.add(waitingStatusLabel);
        statusBox.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(qrWhiteBox);
        card.add(Box.createVerticalStrut(6));
        card.add(qrCaption);
        card.add(Box.createVerticalStrut(8));
        card.add(summaryPanel);
        card.add(Box.createVerticalStrut(8));
        card.add(statusBox);

        content.add(card, BorderLayout.CENTER);

        // Footer: ONLY Cancel Button. NO confirm or paid button!
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        footer.setOpaque(false);

        cancelBtn = new UITheme.DarkButton("Cancel Order");
        cancelBtn.setPreferredSize(new Dimension(160, 40));
        cancelBtn.addActionListener(e -> cancelPaymentAction());

        footer.add(cancelBtn);
        content.add(footer, BorderLayout.SOUTH);

        return content;
    }

    private JLabel createLabel(String text, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(bold ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
        l.setForeground(bold ? UITheme.TEXT_SECONDARY : UITheme.TEXT_PRIMARY);
        return l;
    }

    private void startTimers() {
        // 1. Countdown timer (1s)
        countdownTimer = new Timer(1000, e -> {
            remainingSeconds--;
            int mins = remainingSeconds / 60;
            int secs = remainingSeconds % 60;
            timerLabel.setText(String.format("%02d:%02d", mins, secs));

            if (remainingSeconds <= 60) {
                timerLabel.setForeground(UITheme.DANGER);
            }

            if (remainingSeconds <= 0) {
                stopAllTimers();
                handleTimeoutExpiration();
            }
        });
        countdownTimer.start();

        // 2. Animated waiting dots (500ms)
        animationTimer = new Timer(500, e -> {
            dotCount = (dotCount + 1) % 4;
            StringBuilder dots = new StringBuilder();
            for (int i = 0; i < dotCount; i++) {
                dots.append(".");
            }
            waitingStatusLabel.setText("Waiting for payment" + dots.toString());
        });
        animationTimer.start();

        // 3. Database Polling timer (every 2 seconds)
        pollingTimer = new Timer(2000, e -> pollPaymentStatus());
        pollingTimer.setInitialDelay(2000);
        pollingTimer.start();
    }

    private void stopAllTimers() {
        if (countdownTimer != null) countdownTimer.stop();
        if (animationTimer != null) animationTimer.stop();
        if (pollingTimer != null) pollingTimer.stop();
    }

    private void pollPaymentStatus() {
        if (paymentConfirmed || isClosing) return;

        SwingWorker<Payment, Void> worker = new SwingWorker<>() {
            @Override
            protected Payment doInBackground() throws Exception {
                String status = paymentService.getPaymentStatus(pendingOrder.getOrderId());
                if ("SUCCESS".equalsIgnoreCase(status)) {
                    return paymentService.getPaymentForOrder(pendingOrder.getOrderId());
                } else if ("FAILED".equalsIgnoreCase(status) || "CANCELLED".equalsIgnoreCase(status)) {
                    Payment p = new Payment();
                    p.setPaymentStatus(status);
                    return p;
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    Payment confirmedPayment = get();
                    if (confirmedPayment != null && confirmedPayment.isSuccessful()) {
                        paymentConfirmed = true;
                        stopAllTimers();
                        showPaymentSuccessView(confirmedPayment);
                    } else if (confirmedPayment != null && ("FAILED".equalsIgnoreCase(confirmedPayment.getPaymentStatus()) ||
                            "CANCELLED".equalsIgnoreCase(confirmedPayment.getPaymentStatus()))) {
                        stopAllTimers();
                        JOptionPane.showMessageDialog(PaymentDialog.this,
                                "Payment session ended or was cancelled.", "Order Cancelled", JOptionPane.WARNING_MESSAGE);
                        dispose();
                    }
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    /**
     * Displays green success transition view for 2 seconds, then generates token and opens Collection QR #2.
     */
    private void showPaymentSuccessView(Payment payment) {
        JPanel successPanel = new JPanel(new BorderLayout(15, 15));
        successPanel.setBackground(UITheme.BG_DARK);
        successPanel.setBorder(new EmptyBorder(30, 24, 30, 24));

        UITheme.CardPanel card = new UITheme.CardPanel(20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(new EmptyBorder(30, 24, 30, 24));

        JLabel checkIcon = new JLabel("✓", SwingConstants.CENTER);
        checkIcon.setFont(new Font("Segoe UI", Font.BOLD, 64));
        checkIcon.setForeground(UITheme.SUCCESS);
        checkIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel successTitle = new JLabel("Payment Successful!", SwingConstants.CENTER);
        successTitle.setFont(UITheme.FONT_HEADER_LARGE);
        successTitle.setForeground(UITheme.SUCCESS);
        successTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel amountLabel = new JLabel("₹" + payment.getAmount(), SwingConstants.CENTER);
        amountLabel.setFont(new Font("Segoe UI", Font.BOLD, 30));
        amountLabel.setForeground(UITheme.ACCENT_YELLOW);
        amountLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel txnLabel = new JLabel("Txn Ref: " + payment.getTransactionRef(), SwingConstants.CENTER);
        txnLabel.setFont(UITheme.FONT_SMALL);
        txnLabel.setForeground(UITheme.TEXT_SECONDARY);
        txnLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel redirectMsg = new JLabel("Generating Collection QR #2 and Pickup Token...", SwingConstants.CENTER);
        redirectMsg.setFont(UITheme.FONT_BODY);
        redirectMsg.setForeground(UITheme.TEXT_PRIMARY);
        redirectMsg.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(Box.createVerticalGlue());
        card.add(checkIcon);
        card.add(Box.createVerticalStrut(12));
        card.add(successTitle);
        card.add(Box.createVerticalStrut(8));
        card.add(amountLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(txnLabel);
        card.add(Box.createVerticalStrut(18));
        card.add(redirectMsg);
        card.add(Box.createVerticalGlue());

        successPanel.add(card, BorderLayout.CENTER);

        mainContentPanel.add(successPanel, "SUCCESS_VIEW");
        cardLayout.show(mainContentPanel, "SUCCESS_VIEW");

        // Wait 2 seconds, then transition to Collection QR #2
        Timer delayTimer = new Timer(2000, evt -> {
            ((Timer) evt.getSource()).stop();
            finalizeOrderAndShowCollectionQr();
        });
        delayTimer.setRepeats(false);
        delayTimer.start();
    }

    private void finalizeOrderAndShowCollectionQr() {
        SwingWorker<Order, Void> worker = new SwingWorker<>() {
            @Override
            protected Order doInBackground() throws Exception {
                return orderService.confirmPaidOrderAndGenerateToken(pendingOrder.getOrderId());
            }

            @Override
            protected void done() {
                try {
                    Order confirmedOrder = get();
                    cart.clear(); // Clear student cart
                    dispose(); // Close payment dialog

                    // Automatically open Collection QR #2 Screen
                    OrderSuccessDialog successDialog = new OrderSuccessDialog(getOwner(), confirmedOrder);
                    successDialog.setVisible(true);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PaymentDialog.this,
                            "Error generating collection token: " + ex.getMessage(),
                            "Token Error", JOptionPane.ERROR_MESSAGE);
                    dispose();
                }
            }
        };
        worker.execute();
    }

    private void handleTimeoutExpiration() {
        isClosing = true;
        cancelBtn.setEnabled(false);

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                orderService.cancelPendingOrder(pendingOrder.getOrderId(), "Payment timeout: 5 minutes expired");
                return null;
            }

            @Override
            protected void done() {
                JOptionPane.showMessageDialog(PaymentDialog.this,
                        "Payment Session Expired!\n\n5 minutes have elapsed without payment.\nYour order has been cancelled.",
                        "Payment Expired", JOptionPane.WARNING_MESSAGE);
                dispose();
            }
        };
        worker.execute();
    }

    private void cancelPaymentAction() {
        if (isClosing) return;
        isClosing = true;
        stopAllTimers();

        if (paymentConfirmed) {
            dispose();
            return;
        }

        cancelBtn.setEnabled(false);
        cancelBtn.setText("Cancelling...");

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                orderService.cancelPendingOrder(pendingOrder.getOrderId(), "Cancelled by student");
                return null;
            }

            @Override
            protected void done() {
                dispose();
            }
        };
        worker.execute();
    }

    @Override
    public void dispose() {
        stopAllTimers();
        super.dispose();
    }

    public boolean isPaymentConfirmed() {
        return paymentConfirmed;
    }
}
