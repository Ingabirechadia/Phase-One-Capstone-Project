package org.igirewallet.phaseonecapstoneproject.lab1;

import java.time.LocalDateTime;
import java.util.UUID;

public class Transaction {

    public static final String DEPOSIT = "DEPOSIT";
    public static final String WITHDRAW = "WITHDRAW";
    public static final String TRANSFER = "TRANSFER";
    public static final String SAVINGS_DEPOSIT = "SAVINGS_DEPOSIT";
    public static final String SAVINGS_WITHDRAW = "SAVINGS_WITHDRAW";
    public static final String LOAN = "LOAN";
    public static final String LOAN_REPAYMENT = "LOAN_REPAYMENT";

    private int transactionId;
    private String referenceId;
    private double amount;
    private String transactionType;
    private LocalDateTime timestamp;

    public Transaction() {
        this.referenceId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    public Transaction(double amount, String transactionType) {
        this.referenceId = UUID.randomUUID().toString();
        this.amount = amount;
        this.transactionType = transactionType;
        this.timestamp = LocalDateTime.now();
    }

    public Transaction(int transactionId, double amount, String transactionType) {
        this.transactionId = transactionId;
        this.amount = amount;
        this.transactionType = transactionType;
        this.referenceId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    public Transaction(String referenceId, double amount, String transactionType) {
        this.referenceId = referenceId;
        this.amount = amount;
        this.transactionType = transactionType;
        this.timestamp = LocalDateTime.now();
    }

    public int getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(int transactionId) {
        this.transactionId = transactionId;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | %.2f RWF | ref: %s | %s",
                transactionId > 0 ? transactionId : "-",
                transactionType,
                amount,
                referenceId.substring(0, 8) + "...",
                timestamp);
    }
}
