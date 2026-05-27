package org.igirewallet.phaseonecapstoneproject.lab1;


public class WalletAccount extends Account {

    public WalletAccount() {
        super();
    }

    public WalletAccount(int accountId, String phoneNumber, double balance, String pin) {
        super(accountId, phoneNumber, balance, pin);
    }

    @Override
    public void deposit(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be greater than zero");
        }
        balance += amount;
    }

    @Override
    public void withdraw(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be greater than zero");
        }
        double fee = calculateWithdrawalFee(amount);
        double total = amount + fee;
        if (total > balance) {
            throw new IllegalArgumentException(
                    "Insufficient balance. Need " + total + " RWF (amount + fee " + fee + ")");
        }
        balance -= total;
    }

    public static double calculateWithdrawalFee(double amount) {
        if (amount <= 1000) {
            return 50;
        } else if (amount <= 5000) {
            return 100;
        } else if (amount <= 20000) {
            return 300;
        } else if (amount <= 100000) {
            return 500;
        } else {
            return 1000;
        }
    }

    public double getWithdrawalTotal(double amount) {
        return amount + calculateWithdrawalFee(amount);
    }

    @Override
    public void processTransaction(Transaction transaction) {
        addTransaction(transaction);
    }

    @Override
    public String toString() {
        return "WalletAccount{phone=" + phoneNumber + ", balance=" + balance + " RWF}";
    }
}
