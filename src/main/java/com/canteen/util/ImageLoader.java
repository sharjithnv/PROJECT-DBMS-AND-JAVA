package com.canteen.util;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * High-performance image loading and caching utility for the modern restaurant UI.
 * Handles high-DPI scaling, smooth rounded corner clipping, and elegant fallback placeholders.
 * Database and filesystem loading run asynchronously so Swing EDT never freezes.
 */
public final class ImageLoader {

    private static final Map<String, BufferedImage> CACHE = new ConcurrentHashMap<>();
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);

    private static final Color PLACEHOLDER_BG = new Color(0x22, 0x22, 0x28);
    private static final Color PLACEHOLDER_BORDER = new Color(0x38, 0x38, 0x42);
    private static final Color ACCENT_YELLOW = new Color(0xFF, 0xC9, 0x3C);
    private static final Color TEXT_MUTED = new Color(0x9A, 0x9A, 0xA2);

    private ImageLoader() {
    }

    /**
     * Loads an image asynchronously and sets the icon on the specified JLabel.
     */
    public static void loadImageAsync(String imageName, int targetWidth, int targetHeight, int cornerRadius, JLabel targetLabel) {
        loadImageAsync(imageName, targetWidth, targetHeight, cornerRadius, img -> {
            if (targetLabel != null) {
                targetLabel.setIcon(new ImageIcon(img));
                targetLabel.setText(null);
            }
        });
    }

    /**
     * Loads an image asynchronously with itemName and category hints and sets icon on JLabel.
     */
    public static void loadImageAsync(String imageName, String itemName, String category, int targetWidth, int targetHeight, int cornerRadius, JLabel targetLabel) {
        String key = (imageName != null && !imageName.trim().isEmpty()) ? imageName : (itemName != null ? itemName : "food");
        loadImageAsync(key, targetWidth, targetHeight, cornerRadius, targetLabel);
    }

    /**
     * Loads an image asynchronously and delivers it to the callback on the Swing EDT.
     * If already cached, immediately invokes callback.
     */
    public static void loadImageAsync(String imageName, int targetWidth, int targetHeight, int cornerRadius, Consumer<BufferedImage> callback) {
        String cacheKey = (imageName != null ? imageName : "placeholder") + "_" + targetWidth + "x" + targetHeight + "_r" + cornerRadius;
        BufferedImage cached = CACHE.get(cacheKey);
        if (cached != null) {
            callback.accept(cached);
            return;
        }

        EXECUTOR.submit(() -> {
            BufferedImage img = loadImageSync(imageName, targetWidth, targetHeight, cornerRadius);
            CACHE.put(cacheKey, img);
            SwingUtilities.invokeLater(() -> callback.accept(img));
        });
    }

    /**
     * Loads and renders an image synchronously. If file is missing, generates an elegant dark placeholder.
     */
    public static BufferedImage loadImageSync(String imageName, int targetWidth, int targetHeight, int cornerRadius) {
        String cacheKey = (imageName != null ? imageName : "placeholder") + "_" + targetWidth + "x" + targetHeight + "_r" + cornerRadius;
        BufferedImage cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        BufferedImage rawImage = null;
        if (imageName != null && !imageName.trim().isEmpty()) {
            String cleanName = imageName.trim();

            // 1. Try classpath: /images/food/<name> or /images/<name>
            try (InputStream in = ImageLoader.class.getResourceAsStream("/images/food/" + cleanName)) {
                if (in != null) {
                    rawImage = ImageIO.read(in);
                }
            } catch (Exception ignored) {
            }

            if (rawImage == null) {
                try (InputStream in = ImageLoader.class.getResourceAsStream("/images/" + cleanName)) {
                    if (in != null) {
                        rawImage = ImageIO.read(in);
                    }
                } catch (Exception ignored) {
                }
            }

            // 2. Try filesystem: src/main/resources/images/food/ or target/classes/images/food/
            if (rawImage == null) {
                File[] potentialLocations = new File[]{
                        new File("src/main/resources/images/food", cleanName),
                        new File("src/main/resources/images", cleanName),
                        new File("target/classes/images/food", cleanName),
                        new File("images/food", cleanName),
                        new File(cleanName)
                };

                for (File file : potentialLocations) {
                    if (file.exists() && file.isFile() && file.canRead()) {
                        try {
                            rawImage = ImageIO.read(file);
                            if (rawImage != null) break;
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        }

        BufferedImage result;
        if (rawImage != null) {
            result = renderProcessedImage(rawImage, targetWidth, targetHeight, cornerRadius);
        } else {
            result = renderPlaceholder(imageName, targetWidth, targetHeight, cornerRadius);
        }

        CACHE.put(cacheKey, result);
        return result;
    }

    /**
     * High-quality bicubic downsampling with rounded corner clipping.
     */
    private static BufferedImage renderProcessedImage(BufferedImage src, int width, int height, int cornerRadius) {
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = output.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // Clip to rounded rectangle
        if (cornerRadius > 0) {
            g2.setClip(new RoundRectangle2D.Float(0, 0, width, height, cornerRadius, cornerRadius));
        }

        // Center-crop / fill aspect ratio
        double srcAspect = (double) src.getWidth() / src.getHeight();
        double targetAspect = (double) width / height;

        int drawX = 0;
        int drawY = 0;
        int drawW = width;
        int drawH = height;

        if (srcAspect > targetAspect) {
            drawW = (int) (height * srcAspect);
            drawX = (width - drawW) / 2;
        } else {
            drawH = (int) (width / srcAspect);
            drawY = (height - drawH) / 2;
        }

        g2.drawImage(src, drawX, drawY, drawW, drawH, null);

        // Optional subtle inner border
        if (cornerRadius > 0) {
            g2.setClip(null);
            g2.setColor(new Color(255, 255, 255, 20));
            g2.draw(new RoundRectangle2D.Float(0, 0, width - 1, height - 1, cornerRadius, cornerRadius));
        }

        g2.dispose();
        return output;
    }

    /**
     * Generates a sleek, dark culinary placeholder with a warm yellow food icon and title.
     */
    private static BufferedImage renderPlaceholder(String label, int width, int height, int cornerRadius) {
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = output.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Background with subtle gradient
        GradientPaint gp = new GradientPaint(0, 0, new Color(0x28, 0x28, 0x30),
                0, height, new Color(0x1C, 0x1C, 0x22));
        g2.setPaint(gp);
        if (cornerRadius > 0) {
            g2.fill(new RoundRectangle2D.Float(0, 0, width, height, cornerRadius, cornerRadius));
            g2.setColor(PLACEHOLDER_BORDER);
            g2.draw(new RoundRectangle2D.Float(0, 0, width - 1, height - 1, cornerRadius, cornerRadius));
        } else {
            g2.fillRect(0, 0, width, height);
        }

        // Center dish icon
        int iconSize = Math.min(width, height) / 3;
        int centerX = width / 2;
        int centerY = (height / 2) - 10;

        g2.setColor(new Color(0xFF, 0xC9, 0x3C, 50));
        g2.fillOval(centerX - (iconSize / 2) - 8, centerY - (iconSize / 2) - 8, iconSize + 16, iconSize + 16);

        // Draw plate & cutlery silhouette
        g2.setColor(ACCENT_YELLOW);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawOval(centerX - (iconSize / 2), centerY - (iconSize / 2), iconSize, iconSize);
        g2.drawOval(centerX - (iconSize / 3), centerY - (iconSize / 3), (iconSize * 2) / 3, (iconSize * 2) / 3);

        // Fork & Knife accent lines
        int knifeX = centerX - (iconSize / 2) - 12;
        int forkX = centerX + (iconSize / 2) + 12;
        g2.drawLine(knifeX, centerY - (iconSize / 3), knifeX, centerY + (iconSize / 3));
        g2.drawLine(forkX, centerY - (iconSize / 3), forkX, centerY + (iconSize / 3));

        // Text title
        String displayTitle = "CHEF SPECIAL";
        if (label != null && !label.isEmpty()) {
            displayTitle = label.replace(".jpg", "").replace(".png", "").replace("_", " ").toUpperCase();
            if (displayTitle.length() > 20) {
                displayTitle = displayTitle.substring(0, 18) + "...";
            }
        }

        g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(11, Math.min(14, width / 22))));
        FontMetrics fm = g2.getFontMetrics();
        int textWidth = fm.stringWidth(displayTitle);
        int textX = (width - textWidth) / 2;
        int textY = centerY + (iconSize / 2) + 24;

        g2.setColor(TEXT_MUTED);
        g2.drawString(displayTitle, textX, textY);

        g2.dispose();
        return output;
    }
}
