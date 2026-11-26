package com.canteen.ui.admin;

import com.canteen.model.FoodItem;
import com.canteen.ui.theme.UITheme;
import com.canteen.util.ImageLoader;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Modal dialog for creating or updating a food item in the menu catalog.
 * Features dark theme, "Choose Image" file chooser, and live preview thumbnail.
 */
public class FoodItemDialog extends JDialog {

    private final FoodItem itemToEdit;
    private boolean saved = false;

    private UITheme.ModernTextField nameField;
    private JTextArea descArea;
    private UITheme.ModernTextField priceField;
    private JComboBox<String> categoryCombo;
    private JCheckBox availableCheck;
    private JTextField imageUrlField;
    private JLabel imagePreviewLabel;
    private String selectedImageFileName;

    public FoodItemDialog(Window parent, FoodItem itemToEdit) {
        super(parent, itemToEdit == null ? "Add Food Item" : "Edit Food Item", ModalityType.APPLICATION_MODAL);
        this.itemToEdit = itemToEdit;
        UITheme.applySystemLookAndFeel();

        initComponents();
        setSize(560, 640);
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void initComponents() {
        JPanel content = new JPanel(new BorderLayout(14, 14));
        content.setBackground(UITheme.BG_DARK);
        content.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Form Card
        UITheme.CardPanel formCard = new UITheme.CardPanel(16);
        formCard.setLayout(new GridBagLayout());
        formCard.setBackground(UITheme.CARD_BG);
        formCard.setBorder(new EmptyBorder(16, 16, 16, 16));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;

        // Name
        formCard.add(createLabel("Item Name:"), gbc);
        gbc.gridx = 1;
        nameField = new UITheme.ModernTextField(itemToEdit != null ? itemToEdit.getName() : "");
        formCard.add(nameField, gbc);

        // Category
        gbc.gridx = 0;
        gbc.gridy++;
        formCard.add(createLabel("Category:"), gbc);
        gbc.gridx = 1;
        categoryCombo = new JComboBox<>(new String[]{"Breakfast", "Meals", "Snacks", "Beverages", "Desserts"});
        categoryCombo.setFont(UITheme.FONT_BODY);
        categoryCombo.setBackground(UITheme.INPUT_BG);
        categoryCombo.setForeground(UITheme.TEXT_PRIMARY);
        if (itemToEdit != null) {
            categoryCombo.setSelectedItem(itemToEdit.getCategory());
        }
        formCard.add(categoryCombo, gbc);

        // Price
        gbc.gridx = 0;
        gbc.gridy++;
        formCard.add(createLabel("Price (₹):"), gbc);
        gbc.gridx = 1;
        priceField = new UITheme.ModernTextField(itemToEdit != null ? itemToEdit.getPrice().toPlainString() : "50.00");
        formCard.add(priceField, gbc);

        // Description
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formCard.add(createLabel("Description:"), gbc);
        gbc.gridx = 1;
        descArea = new JTextArea(itemToEdit != null ? itemToEdit.getDescription() : "", 3, 20);
        descArea.setFont(UITheme.FONT_BODY);
        descArea.setBackground(UITheme.INPUT_BG);
        descArea.setForeground(UITheme.TEXT_PRIMARY);
        descArea.setCaretColor(UITheme.ACCENT_YELLOW);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setBorder(new EmptyBorder(6, 8, 6, 8));

        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        formCard.add(descScroll, gbc);

        // Image Selection & Live Preview
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.anchor = GridBagConstraints.CENTER;
        formCard.add(createLabel("Food Image:"), gbc);
        gbc.gridx = 1;

        JPanel imgRow = new JPanel(new BorderLayout(8, 0));
        imgRow.setOpaque(false);

        selectedImageFileName = itemToEdit != null ? itemToEdit.getImageUrl() : "";
        imageUrlField = new JTextField(selectedImageFileName);
        imageUrlField.setFont(UITheme.FONT_SMALL);
        imageUrlField.setEditable(false);
        imageUrlField.setBackground(UITheme.INPUT_BG);
        imageUrlField.setForeground(UITheme.TEXT_SECONDARY);
        imageUrlField.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));

        UITheme.DarkButton browseBtn = new UITheme.DarkButton("Choose Image...");
        browseBtn.setFont(UITheme.FONT_SMALL_BOLD);
        browseBtn.addActionListener(e -> chooseImageFile());

        imgRow.add(imageUrlField, BorderLayout.CENTER);
        imgRow.add(browseBtn, BorderLayout.EAST);
        formCard.add(imgRow, gbc);

        // Live Preview Thumbnail
        gbc.gridx = 0;
        gbc.gridy++;
        formCard.add(createLabel("Preview:"), gbc);
        gbc.gridx = 1;

        imagePreviewLabel = new JLabel();
        imagePreviewLabel.setPreferredSize(new Dimension(160, 100));
        imagePreviewLabel.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        imagePreviewLabel.setHorizontalAlignment(SwingConstants.CENTER);
        updateImagePreview(selectedImageFileName);
        formCard.add(imagePreviewLabel, gbc);

        // Available Checkbox
        gbc.gridx = 0;
        gbc.gridy++;
        formCard.add(createLabel("Status:"), gbc);
        gbc.gridx = 1;
        availableCheck = new JCheckBox("Available in active canteen menu", itemToEdit == null || itemToEdit.isAvailable());
        availableCheck.setFont(UITheme.FONT_BODY_BOLD);
        availableCheck.setForeground(UITheme.TEXT_PRIMARY);
        availableCheck.setOpaque(false);
        formCard.add(availableCheck, gbc);

        content.add(formCard, BorderLayout.CENTER);

        // Footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        footer.setOpaque(false);

        UITheme.DarkButton cancelBtn = new UITheme.DarkButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());

        UITheme.YellowButton saveBtn = new UITheme.YellowButton("Save Food Item");
        saveBtn.addActionListener(e -> saveAction());

        footer.add(cancelBtn);
        footer.add(saveBtn);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
    }

    private JLabel createLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.FONT_BODY_BOLD);
        l.setForeground(UITheme.TEXT_SECONDARY);
        return l;
    }

    private void chooseImageFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Food Item Image (JPG, PNG)");
        chooser.setFileFilter(new FileNameExtensionFilter("Image files (*.jpg, *.png, *.jpeg)", "jpg", "jpeg", "png"));

        // Default to food images directory if present
        File foodDir = new File("src/main/resources/images/food");
        if (foodDir.exists()) {
            chooser.setCurrentDirectory(foodDir);
        }

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selected = chooser.getSelectedFile();
            try {
                // If selected outside food directory, copy to src/main/resources/images/food/
                File targetDir = new File("src/main/resources/images/food");
                if (!targetDir.exists()) {
                    targetDir.mkdirs();
                }

                String fileName = selected.getName().toLowerCase().replaceAll("\\s+", "_");
                File destFile = new File(targetDir, fileName);
                if (!selected.getAbsolutePath().equalsIgnoreCase(destFile.getAbsolutePath())) {
                    Files.copy(selected.toPath(), destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }

                // Also copy to target/classes/images/food if target directory exists
                File targetClassesDir = new File("target/classes/images/food");
                if (targetClassesDir.exists()) {
                    Files.copy(destFile.toPath(), new File(targetClassesDir, fileName).toPath(), StandardCopyOption.REPLACE_EXISTING);
                }

                selectedImageFileName = fileName;
                imageUrlField.setText(fileName);
                updateImagePreview(fileName);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Could not process image file: " + ex.getMessage(),
                        "Image Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void updateImagePreview(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            imagePreviewLabel.setIcon(null);
            imagePreviewLabel.setText("No image selected");
            imagePreviewLabel.setForeground(UITheme.TEXT_MUTED);
            return;
        }

        ImageLoader.loadImageAsync(fileName, nameField != null ? nameField.getText() : "Food",
                categoryCombo != null ? (String) categoryCombo.getSelectedItem() : "Meals",
                160, 100, 8, imagePreviewLabel);
    }

    private void saveAction() {
        String name = nameField.getText().trim();
        String priceStr = priceField.getText().trim();
        String desc = descArea.getText().trim();
        String cat = (String) categoryCombo.getSelectedItem();
        boolean avail = availableCheck.isSelected();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Item name cannot be empty.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal price;
        try {
            price = new BigDecimal(priceStr);
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                throw new NumberFormatException();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Price must be a valid positive number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (itemToEdit != null) {
            itemToEdit.setName(name);
            itemToEdit.setCategory(cat);
            itemToEdit.setPrice(price);
            itemToEdit.setDescription(desc);
            itemToEdit.setAvailable(avail);
            itemToEdit.setImageUrl(selectedImageFileName);
        }

        saved = true;
        dispose();
    }

    public boolean isSaved() {
        return saved;
    }

    public FoodItem getCreatedItem() {
        if (!saved) return null;
        FoodItem item = new FoodItem();
        item.setName(nameField.getText().trim());
        item.setCategory((String) categoryCombo.getSelectedItem());
        item.setPrice(new BigDecimal(priceField.getText().trim()));
        item.setDescription(descArea.getText().trim());
        item.setAvailable(availableCheck.isSelected());
        item.setImageUrl(selectedImageFileName);
        item.setIconType("FOOD");
        return item;
    }
}
