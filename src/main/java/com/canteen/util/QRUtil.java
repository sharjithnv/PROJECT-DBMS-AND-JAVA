package com.canteen.util;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageConfig;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * Utility for QR Code generation and ZXing decoding.
 */
public final class QRUtil {

    private QRUtil() {
        // Prevent instantiation
    }

    /**
     * Generates a high-contrast QR Code BufferedImage.
     *
     * @param data   data payload to encode
     * @param width  width in pixels
     * @param height height in pixels
     * @return rendered BufferedImage
     * @throws WriterException if encoding fails
     */
    public static BufferedImage generateQRCodeImage(String data, int width, int height) throws WriterException {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 2); // Thin clean border
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H); // High error correction

        BitMatrix bitMatrix = qrCodeWriter.encode(data, BarcodeFormat.QR_CODE, width, height, hints);

        // Modern custom colors: Deep Indigo foreground, clean white background
        MatrixToImageConfig config = new MatrixToImageConfig(0xFF1E293B, 0xFFFFFFFF);
        return MatrixToImageWriter.toBufferedImage(bitMatrix, config);
    }

    /**
     * Saves a generated QR Code to a PNG image file.
     */
    public static void saveQRCodeToFile(BufferedImage image, File destinationFile) throws IOException {
        ImageIO.write(image, "PNG", destinationFile);
    }

    /**
     * Decodes a QR code from a BufferedImage using ZXing MultiFormatReader.
     *
     * @param image image containing QR code
     * @return decoded text payload
     * @throws NotFoundException if no QR code could be detected
     */
    public static String decodeQRCode(BufferedImage image) throws NotFoundException {
        LuminanceSource source = new BufferedImageLuminanceSource(image);
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));

        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");

        Result result = new MultiFormatReader().decode(bitmap, hints);
        return result.getText();
    }

    /**
     * Decodes a QR code from an image file.
     */
    public static String decodeQRCode(File imageFile) throws IOException, NotFoundException {
        BufferedImage image = ImageIO.read(imageFile);
        if (image == null) {
            throw new IOException("Could not read image file: " + imageFile.getAbsolutePath());
        }
        return decodeQRCode(image);
    }

    /**
     * Extracts token number from either a raw token string or structured QR code payload.
     * Supported formats:
     * - Raw token: "TK-20261124-78A1B2"
     * - Structured payload: "CANTEEN-ORDER|TOKEN:TK-20261124-78A1B2|ID:5|..."
     *
     * @param scannedText text scanned or entered by admin
     * @return clean token number
     */
    public static String extractTokenNumber(String scannedText) {
        if (scannedText == null) return "";
        String trimmed = scannedText.trim();
        if (trimmed.startsWith("CANTEEN-ORDER")) {
            String[] segments = trimmed.split("\\|");
            for (String seg : segments) {
                if (seg.startsWith("TOKEN:")) {
                    return seg.substring(6).trim();
                }
            }
        }
        return trimmed;
    }

    /**
     * Builds standard QR payload for an order.
     */
    public static String buildQRPayload(String tokenNumber, int orderId, String studentInfo, String totalAmount, String itemsSummary) {
        return String.format("CANTEEN-ORDER|TOKEN:%s|ID:%d|STUDENT:%s|TOTAL:₹%s|ITEMS:%s",
                tokenNumber, orderId, studentInfo, totalAmount, itemsSummary);
    }
}

