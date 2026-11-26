package com.canteen.simulator;

import com.canteen.database.DBConnection;
import com.canteen.exception.PaymentFailedException;
import com.canteen.service.PaymentConfirmation;
import com.canteen.service.PaymentService;
import com.canteen.ui.theme.UITheme;
import com.canteen.util.PaymentSecurityUtil;
import com.canteen.util.PaymentSecurityUtil.ParsedPaymentQr;
import com.canteen.util.QRUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.io.File;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Standalone UPI Payment Simulator Application ("Campus Pay").
 * Simulates a student's mobile payment app (Google Pay / PhonePe / Paytm / Campus UPI).
 * Scans or loads QR #1, audits the HMAC-SHA256 signature, and confirms payment server-side.
 */
public class PaymentSimulatorApp extends JFrame {

    private final PaymentService paymentService = new PaymentService();

    private JTextArea payloadArea;
    private JLabel orderIdLabel;
    private JLabel amountLabel;
    private JLabel paymentRefLabel;
    private JLabel expiryLabel;
    private JLabel signatureStatusLabel;
    private JTextField payerIdField;
    private UITheme.RoundedButton payNowBtn;
    private UITheme.RoundedButton parseBtn;

    private ParsedPaymentQr currentParsed = null;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            DBConnection.loadConfiguration();
            PaymentSimulatorApp app = new PaymentSimulatorApp();
            app.setVisible(true);
        });
    }

    public PaymentSimulatorApp() {
        super("Campus Pay - Mobile UPI Payment Simulator");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(540, 720);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        JPanel content = new JPanel(new BorderLayout(14, 14));
        content.setBackground(UITheme.BG_LIGHT);
        content.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Header Banner
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel appTitle = new JLabel("Campus Pay - UPI Simulator", SwingConstants.CENTER);
        appTitle.setFont(UITheme.FONT_HEADER_LARGE);
        appTitle.setForeground(UITheme.PRIMARY);
        appTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Simulate external mobile UPI payment for Canteen Orders", SwingConstants.CENTER);
        subtitle.setFont(UITheme.FONT_BODY);
        subtitle.setForeground(UITheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(appTitle);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        content.add(header, BorderLayout.NORTH);

        // Center Scrollable Body
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        // Card 1: Input QR #1
        UITheme.CardPanel inputCard = new UITheme.CardPanel(14);
        inputCard.setLayout(new BoxLayout(inputCard, BoxLayout.Y_AXIS));
        inputCard.setBorder(new EmptyBorder(14, 14, 14, 14));

        JLabel step1Label = new JLabel("Step 1: Scan or Paste Payment QR #1 Payload");
        step1Label.setFont(UITheme.FONT_BODY_BOLD);
        step1Label.setForeground(UITheme.TEXT_PRIMARY);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        btnRow.setOpaque(false);

        UITheme.RoundedButton loadFileBtn = new UITheme.RoundedButton("📁 Load QR Image", UITheme.PRIMARY_LIGHT, UITheme.BORDER, UITheme.PRIMARY);
        loadFileBtn.setFont(UITheme.FONT_SMALL);
        loadFileBtn.addActionListener(e -> loadQrImageAction());

        UITheme.RoundedButton pasteBtn = new UITheme.RoundedButton("📋 Paste Clipboard", UITheme.CARD_BG, UITheme.BORDER, UITheme.TEXT_PRIMARY);
        pasteBtn.setFont(UITheme.FONT_SMALL);
        pasteBtn.addActionListener(e -> pasteClipboardAction());

        btnRow.add(loadFileBtn);
        btnRow.add(pasteBtn);

        payloadArea = new JTextArea(4, 30);
        payloadArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        payloadArea.setLineWrap(true);
        payloadArea.setWrapStyleWord(true);
        payloadArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1),
                new EmptyBorder(6, 6, 6, 6)
        ));

        parseBtn = new UITheme.RoundedButton("🔍 Parse & Audit Payload", UITheme.PRIMARY, UITheme.PRIMARY_HOVER, Color.WHITE);
        parseBtn.setFont(UITheme.FONT_BODY_BOLD);
        parseBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        parseBtn.addActionListener(e -> parsePayloadAction());

        inputCard.add(step1Label);
        inputCard.add(Box.createVerticalStrut(8));
        inputCard.add(btnRow);
        inputCard.add(Box.createVerticalStrut(6));
        inputCard.add(new JScrollPane(payloadArea));
        inputCard.add(Box.createVerticalStrut(10));
        inputCard.add(parseBtn);

        body.add(inputCard);
        body.add(Box.createVerticalStrut(12));

        // Card 2: Details & Audit
        UITheme.CardPanel detailsCard = new UITheme.CardPanel(14);
        detailsCard.setLayout(new BoxLayout(detailsCard, BoxLayout.Y_AXIS));
        detailsCard.setBorder(new EmptyBorder(14, 14, 14, 14));

        JLabel step2Label = new JLabel("Step 2: Order Details & Cryptographic Audit");
        step2Label.setFont(UITheme.FONT_BODY_BOLD);
        step2Label.setForeground(UITheme.TEXT_PRIMARY);

        JPanel grid = new JPanel(new GridLayout(5, 2, 8, 8));
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(8, 4, 8, 4));

        grid.add(createLabel("Order ID:", true));
        orderIdLabel = createLabel("-", false);
        grid.add(orderIdLabel);

        grid.add(createLabel("Amount Payable:", true));
        amountLabel = createLabel("-", false);
        amountLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        amountLabel.setForeground(UITheme.PRIMARY);
        grid.add(amountLabel);

        grid.add(createLabel("Payment Reference:", true));
        paymentRefLabel = createLabel("-", false);
        grid.add(paymentRefLabel);

        grid.add(createLabel("Window Expiry:", true));
        expiryLabel = createLabel("-", false);
        grid.add(expiryLabel);

        grid.add(createLabel("HMAC Signature:", true));
        signatureStatusLabel = createLabel("Not verified", false);
        grid.add(signatureStatusLabel);

        // Payer info
        JPanel payerRow = new JPanel(new BorderLayout(8, 4));
        payerRow.setOpaque(false);
        payerRow.setBorder(new EmptyBorder(6, 4, 0, 4));
        JLabel payerPrompt = new JLabel("Payer UPI ID / Account:");
        payerPrompt.setFont(UITheme.FONT_BODY_BOLD);
        payerIdField = new JTextField("student.aarav@okcampus");
        payerIdField.setFont(UITheme.FONT_BODY);
        payerRow.add(payerPrompt, BorderLayout.WEST);
        payerRow.add(payerIdField, BorderLayout.CENTER);

        detailsCard.add(step2Label);
        detailsCard.add(Box.createVerticalStrut(6));
        detailsCard.add(grid);
        detailsCard.add(payerRow);

        body.add(detailsCard);
        content.add(body, BorderLayout.CENTER);

        // Footer: Big Pay Now Button
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        footer.setOpaque(false);

        payNowBtn = new UITheme.RoundedButton("Pay Now (Authorize UPI Payment)", UITheme.SUCCESS, UITheme.SUCCESS_HOVER, Color.WHITE);
        payNowBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        payNowBtn.setPreferredSize(new Dimension(380, 46));
        payNowBtn.setEnabled(false);
        payNowBtn.addActionListener(e -> executePaymentAction());

        footer.add(payNowBtn);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
    }

    private JLabel createLabel(String text, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(bold ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
        l.setForeground(bold ? UITheme.TEXT_SECONDARY : UITheme.TEXT_PRIMARY);
        return l;
    }

    private void loadQrImageAction() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Saved Payment QR #1 Image");
        chooser.setFileFilter(new FileNameExtensionFilter("QR Code Images (*.png, *.jpg)", "png", "jpg", "jpeg"));

        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File selectedFile = chooser.getSelectedFile();
            try {
                String decoded = QRUtil.decodeQRCode(selectedFile);
                if (decoded != null && !decoded.trim().isEmpty()) {
                    payloadArea.setText(decoded.trim());
                    parsePayloadAction();
                } else {
                    JOptionPane.showMessageDialog(this, "Could not decode any QR code from the selected image.",
                            "Decode Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to read image: " + ex.getMessage(),
                        "File Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void pasteClipboardAction() {
        try {
            String data = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (data != null && !data.trim().isEmpty()) {
                payloadArea.setText(data.trim());
                parsePayloadAction();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not read text from clipboard: " + ex.getMessage(),
                    "Clipboard Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void parsePayloadAction() {
        String payload = payloadArea.getText().trim();
        if (payload.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please paste or scan a Payment QR payload first.",
                    "Empty Payload", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            currentParsed = PaymentSecurityUtil.parsePaymentQrPayload(payload);

            orderIdLabel.setText("#" + currentParsed.getOrderId());
            amountLabel.setText("₹" + currentParsed.getAmount());
            paymentRefLabel.setText(currentParsed.getPaymentRef());

            // Check Expiry
            if (currentParsed.isExpired()) {
                expiryLabel.setText("EXPIRED at " + new Date(currentParsed.getExpiryEpochMillis()));
                expiryLabel.setForeground(UITheme.DANGER);
            } else {
                long remainingSec = (currentParsed.getExpiryEpochMillis() - System.currentTimeMillis()) / 1000;
                expiryLabel.setText(String.format("Valid (%dm %ds remaining)", remainingSec / 60, remainingSec % 60));
                expiryLabel.setForeground(UITheme.SUCCESS);
            }

            // Audit HMAC-SHA256 Signature
            String secret = DBConnection.getProperty("payment.hmac.secret", "CanteenSecurePaymentSecretKey2026!@#");
            boolean sigOk = currentParsed.isSignatureValid(secret);
            if (sigOk) {
                signatureStatusLabel.setText("✓ Valid HMAC-SHA256 Signature");
                signatureStatusLabel.setForeground(UITheme.SUCCESS);
            } else {
                signatureStatusLabel.setText("✗ TAMPERED / BAD SIGNATURE");
                signatureStatusLabel.setForeground(UITheme.DANGER);
            }

            // Enable Pay button only if payload was structurally parsed
            payNowBtn.setEnabled(true);

        } catch (Exception ex) {
            currentParsed = null;
            payNowBtn.setEnabled(false);
            orderIdLabel.setText("-");
            amountLabel.setText("-");
            paymentRefLabel.setText("-");
            expiryLabel.setText("-");
            signatureStatusLabel.setText("Parse Error: " + ex.getMessage());
            signatureStatusLabel.setForeground(UITheme.DANGER);

            JOptionPane.showMessageDialog(this, "Failed to parse QR #1 payload:\n" + ex.getMessage(),
                    "Invalid Payload Format", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void executePaymentAction() {
        if (currentParsed == null) {
            JOptionPane.showMessageDialog(this, "No valid QR payload loaded.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String rawPayload = payloadArea.getText().trim();
        String payerRef = payerIdField.getText().trim();
        if (payerRef.isEmpty()) {
            payerRef = "student@campuspay";
        }

        payNowBtn.setEnabled(false);
        parseBtn.setEnabled(false);
        payNowBtn.setText("Authorizing UPI Payment...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        final String finalPayer = payerRef;
        SwingWorker<PaymentConfirmation, Void> worker = new SwingWorker<>() {
            @Override
            protected PaymentConfirmation doInBackground() throws Exception {
                // Server-side confirmation through PaymentGateway:
                // Verifies signature, expiry, status = PENDING, amount, and updates payment_status = SUCCESS atomically
                return paymentService.confirmPayment(rawPayload, finalPayer);
            }

            @Override
            protected void done() {
                payNowBtn.setEnabled(true);
                parseBtn.setEnabled(true);
                payNowBtn.setText("Pay Now (Authorize UPI Payment)");
                setCursor(Cursor.getDefaultCursor());

                try {
                    PaymentConfirmation confirmation = get();

                    // Show celebratory success dialog
                    String msg = "Payment Authorized Successfully!\n\n" +
                            "• Order ID: #" + confirmation.getOrderId() + "\n" +
                            "• Amount Paid: ₹" + confirmation.getAmount() + "\n" +
                            "• Transaction Ref: " + confirmation.getTransactionRef() + "\n" +
                            "• Payer ID: " + confirmation.getPayerRef() + "\n" +
                            "• Timestamp: " + confirmation.getPaymentDate() + "\n\n" +
                            "Status is now SUCCESS in the database.\n" +
                            "The student canteen screen will automatically detect this and display Collection QR #2!";

                    JOptionPane.showMessageDialog(PaymentSimulatorApp.this, msg,
                            "Payment Successful (Campus Pay)", JOptionPane.INFORMATION_MESSAGE);

                    // Reset form
                    payloadArea.setText("");
                    currentParsed = null;
                    orderIdLabel.setText("-");
                    amountLabel.setText("-");
                    paymentRefLabel.setText("-");
                    expiryLabel.setText("-");
                    signatureStatusLabel.setText("Paid");
                    payNowBtn.setEnabled(false);

                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String errorMsg = cause.getMessage();

                    JOptionPane.showMessageDialog(PaymentSimulatorApp.this,
                            "Payment Declined by Gateway!\n\nReason: " + errorMsg,
                            "Payment Rejected", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
}
