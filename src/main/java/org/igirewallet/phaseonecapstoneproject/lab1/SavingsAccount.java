package org.igirewallet.phaseonecapstoneproject.lab1;


import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class SavingsAccount extends Account {

    private static final int LOCK_PERIOD_DAYS = 7;
    private static final double INTEREST_RATE = 0.05;
    private static final double EARLY_WITHDRAWAL_PENALTY_RATE = 0.03;

    private static final double LOAN_TO_SAVINGS_RATIO = 0.50;
    private static final double MIN_SAVINGS_FOR_LOAN = 10_000;
    private static final double LOAN_INTEREST_RATE = 0.08;
    private static final int LOAN_TERM_MONTHS = 1;

    private LocalDateTime lockStartDate;
    private boolean lockedDepositActive;

    private double loanBalance;
    private LocalDateTime loanDueDate;

    public SavingsAccount() {
        super();
    }

    public SavingsAccount(int accountId, String phoneNumber, double balance, String pin) {
        super(accountId, phoneNumber, balance, pin);
    }


    public static double getMinSavingsForLoan() {
        return MIN_SAVINGS_FOR_LOAN;
    }

    public static double getLoanInterestRate() {
        return LOAN_INTEREST_RATE;
    }

    public static int getLoanTermMonths() {
        return LOAN_TERM_MONTHS;
    }

    public double getLoanBalance() {
        return loanBalance;
    }

    public void setLoanBalance(double loanBalance) {
        this.loanBalance = loanBalance;
    }

    public LocalDateTime getLoanDueDate() {
        return loanDueDate;
    }

    public void setLoanDueDate(LocalDateTime loanDueDate) {
        this.loanDueDate = loanDueDate;
    }


    public double getMaxEligibleLoanAmount() {
        if (balance < MIN_SAVINGS_FOR_LOAN) {
            return 0;
        }
        return balance * LOAN_TO_SAVINGS_RATIO;
    }

    public double getAvailableLoanAmount() {
        return Math.max(0, getMaxEligibleLoanAmount() - loanBalance);
    }

    public boolean isEligibleForLoan() {
        return getAvailableLoanAmount() > 0;
    }


    public double requestLoan(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Loan amount must be greater than zero");
        }
        if (balance < MIN_SAVINGS_FOR_LOAN) {
            throw new IllegalArgumentException(
                    "Minimum savings balance of " + MIN_SAVINGS_FOR_LOAN + " RWF required for a loan");
        }
        if (amount > getAvailableLoanAmount()) {
            throw new IllegalArgumentException(
                    "Loan exceeds limit. Available: " + getAvailableLoanAmount() + " RWF (based on savings balance)");
        }
        loanBalance += amount + calculateLoanInterest(amount);
        if (loanDueDate == null) {
            loanDueDate = LocalDateTime.now().plusMonths(LOAN_TERM_MONTHS);
        }
        return amount;
    }

    public double calculateLoanInterest(double amount) {
        return amount * LOAN_INTEREST_RATE;
    }


    public void repayLoan(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Repayment amount must be greater than zero");
        }
        if (loanBalance <= 0) {
            throw new IllegalArgumentException("No outstanding loan to repay");
        }
        if (amount > loanBalance) {
            throw new IllegalArgumentException(
                    "Repayment exceeds outstanding loan. Owed: " + loanBalance + " RWF");
        }
        loanBalance -= amount;
        if (loanBalance == 0) {
            loanDueDate = null;
        }
    }



    public void depositFromWallet(double amount, boolean lockFunds) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        balance += amount;
        if (lockFunds) {
            lockStartDate = LocalDateTime.now();
            lockedDepositActive = true;
        }
    }

    public boolean isLockMatured() {
        if (!lockedDepositActive || lockStartDate == null) {
            return true;
        }
        long days = ChronoUnit.DAYS.between(lockStartDate, LocalDateTime.now());
        return days >= LOCK_PERIOD_DAYS;
    }

    public long daysUntilUnlock() {
        if (!lockedDepositActive || lockStartDate == null) {
            return 0;
        }
        long elapsed = ChronoUnit.DAYS.between(lockStartDate, LocalDateTime.now());
        return Math.max(0, LOCK_PERIOD_DAYS - elapsed);
    }

    public double calculateEarlyPenalty(double amount) {
        if (isLockMatured()) {
            return 0;
        }
        return amount * EARLY_WITHDRAWAL_PENALTY_RATE;
    }

    public double applyInterest() {
        if (balance <= 0) {
            return 0;
        }
        if (lockedDepositActive && !isLockMatured()) {
            return 0;
        }
        double interest = balance * INTEREST_RATE;
        balance += interest;
        lockedDepositActive = false;
        lockStartDate = null;
        return interest;
    }

    @Override
    public void deposit(double amount) {
        depositFromWallet(amount, false);
    }

    @Override
    public void withdraw(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be greater than zero");
        }
        double penalty = calculateEarlyPenalty(amount);
        double total = amount + penalty;
        if (total > balance) {
            throw new IllegalArgumentException(
                    "Insufficient savings balance. Need " + total + " RWF (incl. penalty " + penalty + ")");
        }
        balance -= total;
        if (balance == 0) {
            lockedDepositActive = false;
            lockStartDate = null;
        }
    }

    public double withdrawToWalletAmount(double amount) {
        withdraw(amount);
        return amount;
    }

    @Override
    public void processTransaction(Transaction transaction) {
        addTransaction(transaction);
    }

    public LocalDateTime getLockStartDate() {
        return lockStartDate;
    }

    public void setLockStartDate(LocalDateTime lockStartDate) {
        this.lockStartDate = lockStartDate;
    }

    public boolean isLockedDepositActive() {
        return lockedDepositActive;
    }

    public void setLockedDepositActive(boolean lockedDepositActive) {
        this.lockedDepositActive = lockedDepositActive;
    }

    @Override
    public String toString() {
        String lockInfo = lockedDepositActive
                ? (isLockMatured() ? " [lock matured]" : " [locked " + daysUntilUnlock() + " days left]")
                : "";
        String loanInfo = loanBalance > 0 ? ", loan owed=" + loanBalance + " RWF" : "";
        return "SavingsAccount{phone=" + phoneNumber + ", balance=" + balance + " RWF"
                + ", loan limit=" + getMaxEligibleLoanAmount() + " RWF" + loanInfo + lockInfo + "}";
    }
}

