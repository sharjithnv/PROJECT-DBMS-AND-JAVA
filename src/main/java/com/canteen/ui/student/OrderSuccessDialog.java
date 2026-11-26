package com.canteen.ui.student;

import com.canteen.model.Order;
import com.canteen.ui.theme.UITheme;
import com.canteen.util.QRUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Modern Dark Restaurant Dialog displaying order completion with generated Token Number
 * and high-contrast ZXing Collection QR Code #2.
 */
public class OrderSuccessDialog extends JDialog {

    private final Order order;
    private BufferedImage qrImage;

    public OrderSuccessDialog(Window parent, Order order) {
        super(parent, "Order Placed - Digital Pickup Token", ModalityType.APPLICATION_MODAL);
        this.order = order;
        UITheme.applySystemLookAndFeel();

        initComponents();
        setSize(520, 720);
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void initComponents() {
        JPanel content = new JPanel(new BorderLayout(15, 15));
        content.setBackground(UITheme.BG_DARK);
        content.setBorder(new EmptyBorder(25, 25, 25, 25));

        // Top Header
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);

        JLabel successIcon = new JLabel("ORDER PLACED SUCCESSFULLY", SwingConstants.CENTER);
        successIcon.setFont(UITheme.FONT_HEADER_LARGE);
        successIcon.setForeground(UITheme.SUCCESS);
        successIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subText = new JLabel("Present this QR Code or Token at the canteen handover counter.");
        subText.setFont(UITheme.FONT_BODY);
        subText.setForeground(UITheme.TEXT_SECONDARY);
        subText.setAlignmentX(Component.CENTER_ALIGNMENT);

        headerPanel.add(successIcon);
        headerPanel.add(Box.createVerticalStrut(5));
        headerPanel.add(subText);
        content.add(headerPanel, BorderLayout.NORTH);

        // Center: Card with Token & QR Code
        UITheme.CardPanel card = new UITheme.CardPanel(20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Token badge in large bold yellow font
        JPanel tokenBox = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        tokenBox.setOpaque(false);
        JLabel tokenTitle = new JLabel("PICKUP TOKEN:");
        tokenTitle.setFont(UITheme.FONT_BODY_BOLD);
        tokenTitle.setForeground(UITheme.TEXT_SECONDARY);

        JLabel tokenLabel = new JLabel(order.getTokenNumber() != null ? order.getTokenNumber() : "N/A");
        tokenLabel.setFont(new Font("Consolas", Font.BOLD, 22));
        tokenLabel.setForeground(UITheme.ACCENT_YELLOW);

        tokenBox.add(tokenTitle);
        tokenBox.add(tokenLabel);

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
        qrWhiteBox.setPreferredSize(new Dimension(220, 220));
        qrWhiteBox.setMaximumSize(new Dimension(220, 220));
        qrWhiteBox.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel qrLabel = new JLabel();
        try {
            String payload = order.getToken() != null ? order.getToken().getQrCodeData() : order.getTokenNumber();
            qrImage = QRUtil.generateQRCodeImage(payload, 200, 200);
            qrLabel.setIcon(new ImageIcon(qrImage));
        } catch (Exception e) {
            qrLabel.setText("QR Generation Error: " + e.getMessage());
            qrLabel.setForeground(UITheme.DANGER);
        }
        qrWhiteBox.add(qrLabel);

        JLabel qrCaption = new JLabel("QR #2: One-Time Collection QR (Non-Replayable)", SwingConstants.CENTER);
        qrCaption.setFont(UITheme.FONT_SMALL);
        qrCaption.setForeground(UITheme.TEXT_SECONDARY);
        qrCaption.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Order Summary Details
        JPanel detailsPanel = new JPanel(new GridLayout(4, 2, 8, 8));
        detailsPanel.setOpaque(false);
        detailsPanel.setBorder(new EmptyBorder(14, 10, 6, 10));

        detailsPanel.add(createLabel("Student:", true));
        detailsPanel.add(createLabel(order.getStudentName() + " (" + order.getStudentRollNo() + ")", false));

        detailsPanel.add(createLabel("Total Amount:", true));
        JLabel totalLabel = createLabel("₹" + order.getTotalAmount() + " [PAID]", false);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        totalLabel.setForeground(UITheme.ACCENT_YELLOW);
        detailsPanel.add(totalLabel);

        detailsPanel.add(createLabel("Items:", true));
        detailsPanel.add(createLabel(order.getItemsSummary(), false));

        detailsPanel.add(createLabel("Payment Ref:", true));
        detailsPanel.add(createLabel(order.getPayment() != null ? order.getPayment().getTransactionRef() : "N/A", false));

        card.add(tokenBox);
        card.add(Box.createVerticalStrut(10));
        card.add(qrWhiteBox);
        card.add(Box.createVerticalStrut(6));
        card.add(qrCaption);
        card.add(Box.createVerticalStrut(12));
        card.add(detailsPanel);

        content.add(card, BorderLayout.CENTER);

        // Bottom Actions
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setOpaque(false);

        UITheme.DarkButton saveQrBtn = new UITheme.DarkButton("Save QR Code Image");
        saveQrBtn.addActionListener(e -> saveQrCodeAction());

        UITheme.YellowButton closeBtn = new UITheme.YellowButton("Done / Close");
        closeBtn.addActionListener(e -> dispose());

        buttonPanel.add(saveQrBtn);
        buttonPanel.add(closeBtn);
        content.add(buttonPanel, BorderLayout.SOUTH);

        setContentPane(content);
    }

    private JLabel createLabel(String text, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(bold ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
        l.setForeground(bold ? UITheme.TEXT_SECONDARY : UITheme.TEXT_PRIMARY);
        return l;
    }

    private void saveQrCodeAction() {
        if (qrImage == null) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(order.getTokenNumber() + ".png"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File target = chooser.getSelectedFile();
                if (!target.getName().toLowerCase().endsWith(".png")) {
                    target = new File(target.getParentFile(), target.getName() + ".png");
                }
                QRUtil.saveQRCodeToFile(qrImage, target);
                JOptionPane.showMessageDialog(this, "QR Code saved successfully to:\n" + target.getAbsolutePath(),
                        "QR Code Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving QR Code: " + ex.getMessage(),
                        "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
