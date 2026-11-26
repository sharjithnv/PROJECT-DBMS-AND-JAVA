package com.canteen.model;

/**
 * DTO carrying simulated payment inputs during checkout.
 */
public class PaymentDetails {
    private String paymentMode;    // DEMO_UPI, CAMPUS_CARD
    private String demoUpiId;      // e.g. student@oksbi
    private String cardNo;         // e.g. 1002-4455-8899
    private String cardPin;        // 4 digit pin
    private String specialNotes;   // optional notes for canteen staff

    public PaymentDetails() {
    }

    public PaymentDetails(String paymentMode, String demoUpiId, String cardNo, String cardPin, String specialNotes) {
        this.paymentMode = paymentMode;
        this.demoUpiId = demoUpiId;
        this.cardNo = cardNo;
        this.cardPin = cardPin;
        this.specialNotes = specialNotes;
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = paymentMode;
    }

    public String getDemoUpiId() {
        return demoUpiId;
    }

    public void setDemoUpiId(String demoUpiId) {
        this.demoUpiId = demoUpiId;
    }

    public String getCardNo() {
        return cardNo;
    }

    public void setCardNo(String cardNo) {
        this.cardNo = cardNo;
    }

    public String getCardPin() {
        return cardPin;
    }

    public void setCardPin(String cardPin) {
        this.cardPin = cardPin;
    }

    public String getSpecialNotes() {
        return specialNotes;
    }

    public void setSpecialNotes(String specialNotes) {
        this.specialNotes = specialNotes;
    }
}

