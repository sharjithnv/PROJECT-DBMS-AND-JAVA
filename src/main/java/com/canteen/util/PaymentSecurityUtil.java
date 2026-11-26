package com.canteen.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utility for HMAC-SHA256 signature generation and validation for Payment QR #1.
 * Enforces cryptographic authenticity, tamper detection, and expiration validation.
 */
public final class PaymentSecurityUtil {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private PaymentSecurityUtil() {
    }

    /**
     * Computes HMAC-SHA256 hex string for the given data using the secret key.
     */
    public static String computeHmacSha256(String data, String secret) {
        if (data == null || secret == null) {
            throw new IllegalArgumentException("Data and secret must not be null for HMAC computation");
        }
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
            mac.init(secretKey);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hmacBytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute HMAC-SHA256", e);
        }
    }

    /**
     * Constant-time comparison to prevent timing attacks.
     */
    public static boolean verifyHmacSha256(String data, String expectedSignature, String secret) {
        if (data == null || expectedSignature == null || secret == null) {
            return false;
        }
        String calculated = computeHmacSha256(data, secret);
        return MessageDigest.isEqual(
                calculated.toUpperCase().getBytes(StandardCharsets.UTF_8),
                expectedSignature.toUpperCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Builds the QR #1 payload: "PAY|orderId|amount|paymentRef|expiry|signature"
     * where signature = HMAC-SHA256 of "PAY|orderId|amount|paymentRef|expiry".
     */
    public static String buildPaymentQrPayload(int orderId, BigDecimal amount, String paymentRef, long expiryEpochMillis, String secret) {
        String formattedAmount = amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        String payloadToSign = "PAY|" + orderId + "|" + formattedAmount + "|" + paymentRef + "|" + expiryEpochMillis;
        String signature = computeHmacSha256(payloadToSign, secret);
        return payloadToSign + "|" + signature;
    }

    /**
     * Parsed representation of a Payment QR #1 payload.
     */
    public static class ParsedPaymentQr {
        private final int orderId;
        private final BigDecimal amount;
        private final String paymentRef;
        private final long expiryEpochMillis;
        private final String signature;
        private final String dataToSign;

        public ParsedPaymentQr(int orderId, BigDecimal amount, String paymentRef, long expiryEpochMillis, String signature, String dataToSign) {
            this.orderId = orderId;
            this.amount = amount;
            this.paymentRef = paymentRef;
            this.expiryEpochMillis = expiryEpochMillis;
            this.signature = signature;
            this.dataToSign = dataToSign;
        }

        public int getOrderId() {
            return orderId;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public String getPaymentRef() {
            return paymentRef;
        }

        public long getExpiryEpochMillis() {
            return expiryEpochMillis;
        }

        public String getSignature() {
            return signature;
        }

        public String getDataToSign() {
            return dataToSign;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiryEpochMillis;
        }

        public boolean isSignatureValid(String secret) {
            return verifyHmacSha256(dataToSign, signature, secret);
        }
    }

    /**
     * Parses the QR #1 payload string into a structured ParsedPaymentQr.
     * Expected format: PAY|orderId|amount|paymentRef|expiry|signature
     */
    public static ParsedPaymentQr parsePaymentQrPayload(String qrPayload) {
        if (qrPayload == null || qrPayload.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment QR payload is empty or null");
        }
        String clean = qrPayload.trim();
        String[] parts = clean.split("\\|", -1);
        if (parts.length != 6) {
            throw new IllegalArgumentException("Invalid Payment QR format. Expected 6 parts separated by '|', got " + parts.length);
        }
        if (!"PAY".equalsIgnoreCase(parts[0])) {
            throw new IllegalArgumentException("Invalid payload prefix. Expected 'PAY', got '" + parts[0] + "'");
        }

        int orderId;
        try {
            orderId = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid Order ID in payload: " + parts[1]);
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(parts[2].trim()).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid Amount in payload: " + parts[2]);
        }

        String paymentRef = parts[3].trim();
        if (paymentRef.isEmpty()) {
            throw new IllegalArgumentException("Payment Ref is missing in payload");
        }

        long expiry;
        try {
            expiry = Long.parseLong(parts[4].trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid Expiry timestamp in payload: " + parts[4]);
        }

        String signature = parts[5].trim();
        if (signature.isEmpty()) {
            throw new IllegalArgumentException("Signature is missing in payload");
        }

        String dataToSign = parts[0] + "|" + parts[1] + "|" + parts[2] + "|" + parts[3] + "|" + parts[4];
        return new ParsedPaymentQr(orderId, amount, paymentRef, expiry, signature, dataToSign);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
}
