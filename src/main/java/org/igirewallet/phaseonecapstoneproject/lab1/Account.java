package org.igirewallet.phaseonecapstoneproject.lab1;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public abstract class Account {

    public static final int PIN_LENGTH = 5;

    protected int accountId;
    protected String phoneNumber;
    protected double balance;
    protected String pin;
    protected LocalDateTime createdAt;
    protected List<Transaction> transactionHistory;

    public Account() {
        this.transactionHistory = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
    }

    public Account(int accountId, String phoneNumber, double balance, String pin) {
        this.accountId = accountId;
        this.phoneNumber = phoneNumber;
        this.balance = balance;
        this.pin = pin;
        this.createdAt = LocalDateTime.now();
        this.transactionHistory = new ArrayList<>();
    }

    public abstract void deposit(double amount);

    public abstract void withdraw(double amount);

    public abstract void processTransaction(Transaction transaction);

    public void addTransaction(Transaction transaction) {
        transactionHistory.add(transaction);
    }

    public boolean verifyPin(String enteredPin) {
        return pin != null && pin.equals(enteredPin);
    }

    public static boolean isValidPinFormat(String pin) {
        return pin != null && pin.matches("\\d{" + PIN_LENGTH + "}");
    }

    public int getAccountId() {
        return accountId;
    }

    public void setAccountId(int accountId) {
        this.accountId = accountId;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }


    public String getAccountNumber() {
        return phoneNumber;
    }


    public void setAccountNumber(String accountNumber) {
        this.phoneNumber = accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        if (!isValidPinFormat(pin)) {
            throw new IllegalArgumentException("PIN must be exactly " + PIN_LENGTH + " digits");
        }
        this.pin = pin;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<Transaction> getTransactionHistory() {
        return transactionHistory;
    }

    @Override
    public String toString() {
        return "Account{" +
                "accountId=" + accountId +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", balance=" + balance +
                ", createdAt=" + createdAt +
                '}';
    }
}
