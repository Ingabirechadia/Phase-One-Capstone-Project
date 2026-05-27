package org.igirewallet.phaseonecapstoneproject.lab3;

import org.igirewallet.phaseonecapstoneproject.lab1.SavingsAccount;
import org.igirewallet.phaseonecapstoneproject.lab1.Transaction;
import org.igirewallet.phaseonecapstoneproject.lab1.WalletAccount;
import org.igirewallet.phaseonecapstoneproject.lab2.AccountDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.CustomerDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.ProcessedRequestDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.TransactionDAO;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.*;

public class TransactionController {

    private static final int DUPLICATE_TRANSFER_DELAY_MINUTES = 5;

    private AccountDAO accountDAO = new AccountDAO();
    private TransactionDAO transactionDAO = new TransactionDAO();
    private CustomerDAO customerDAO = new CustomerDAO();
    private ProcessedRequestDAO processedRequestDAO = new ProcessedRequestDAO();
    private NotificationController notificationController = new NotificationController();

    private Set<String> processedReferenceIds = new HashSet<>();

    public TransactionController() {
        processedReferenceIds.addAll(processedRequestDAO.loadAll());
    }

    public TransactionController(NotificationController notificationController) {
        this();
        this.notificationController = notificationController;
    }

    public void setNotificationController(NotificationController notificationController) {
        this.notificationController = notificationController;
    }

    public boolean processDeposit(double amount, String phoneNumber, String pin) {
        String referenceId = generateReferenceId("DEP");

        if (isDuplicate(referenceId)) {
            notificationController.showToast("⚠️ DUPLICATE BLOCKED\nRef: " + referenceId, "warning");
            return false;
        }

        try {
            WalletAccount wallet = accountDAO.loadWallet(phoneNumber);

            if (!isValidPin(pin)) {
                notificationController.showToast("Invalid PIN. PIN must be 5 digits", "error");
                return false;
            }

            if (!wallet.verifyPin(pin)) {
                notificationController.showToast("❌ Invalid PIN", "error");
                return false;
            }

            wallet.deposit(amount);
            accountDAO.updateBalance(phoneNumber, "WALLET", wallet.getBalance());

            Transaction tx = new Transaction(referenceId, amount, Transaction.DEPOSIT);
            transactionDAO.save(tx, phoneNumber);
            processedRequestDAO.save(referenceId);
            processedReferenceIds.add(referenceId);

            notificationController.createTransactionNotification(
                    phoneNumber, "DEPOSIT", null, amount, referenceId, wallet.getBalance()
            );

            return true;
        } catch (Exception e) {
            notificationController.showToast("❌ Deposit failed: " + e.getMessage(), "error");
            return false;
        }
    }

    public boolean processWithdraw(double amount, String phoneNumber, String pin) {
        String referenceId = generateReferenceId("WIT");

        if (isDuplicate(referenceId)) {
            notificationController.showToast("⚠️ DUPLICATE BLOCKED\nRef: " + referenceId, "warning");
            return false;
        }

        try {
            WalletAccount wallet = accountDAO.loadWallet(phoneNumber);

            if (!isValidPin(pin)) {
                notificationController.showToast("Invalid PIN. PIN must be 5 digits", "error");
                return false;
            }

            if (!wallet.verifyPin(pin)) {
                notificationController.showToast("❌ Invalid PIN", "error");
                return false;
            }

            double fee = WalletAccount.calculateWithdrawalFee(amount);
            double total = amount + fee;

            if (total > wallet.getBalance()) {
                notificationController.showToast("❌ FAILED: Insufficient balance\nAttempted: " +
                        String.format("%,.0f", amount) + " RWF\nAvailable: " +
                        String.format("%,.0f", wallet.getBalance()) + " RWF", "error");
                return false;
            }

            wallet.withdraw(amount);
            accountDAO.updateBalance(phoneNumber, "WALLET", wallet.getBalance());

            Transaction tx = new Transaction(referenceId, amount, Transaction.WITHDRAW);
            transactionDAO.save(tx, phoneNumber);
            processedRequestDAO.save(referenceId);
            processedReferenceIds.add(referenceId);

            notificationController.createTransactionNotification(
                    phoneNumber, "WITHDRAWAL", null, amount, referenceId, wallet.getBalance()
            );

            return true;
        } catch (Exception e) {
            notificationController.showToast("❌ Withdrawal failed: " + e.getMessage(), "error");
            return false;
        }
    }

    public boolean processSendMoney(String fromPhone, String toPhone, double amount, String pin) {
        String referenceId = generateReferenceId("TXN");

        if (isDuplicate(referenceId)) {
            notificationController.showToast("⚠️ DUPLICATE BLOCKED\nRef: " + referenceId, "warning");
            return false;
        }

        if (fromPhone.equals(toPhone)) {
            notificationController.showToast("❌ Cannot send money to yourself", "error");
            return false;
        }

        try {
            WalletAccount sender = accountDAO.loadWallet(fromPhone);
            WalletAccount receiver = accountDAO.loadWallet(toPhone);

            if (receiver == null) {
                notificationController.showToast("❌ Recipient wallet not found", "error");
                return false;
            }

            if (!isValidPin(pin)) {
                notificationController.showToast("Invalid PIN. PIN must be 5 digits", "error");
                return false;
            }

            if (!sender.verifyPin(pin)) {
                notificationController.showToast("❌ Invalid PIN", "error");
                return false;
            }

            if (transactionDAO.hasRecentDuplicateTransfer(fromPhone, toPhone, amount, DUPLICATE_TRANSFER_DELAY_MINUTES)) {
                notificationController.showToast(
                        "Similar transfer blocked. Wait 5 minutes before sending the same amount to this recipient.",
                        "warning"
                );
                return false;
            }

            if (amount > sender.getBalance()) {
                notificationController.showToast("❌ FAILED: Insufficient balance\nAttempted: " +
                        String.format("%,.0f", amount) + " RWF\nAvailable: " +
                        String.format("%,.0f", sender.getBalance()) + " RWF", "error");
                return false;
            }

            String recipientName = customerDAO.findByPhone(toPhone)
                    .map(c -> c.getFullName())
                    .orElse(toPhone);

            String senderName = customerDAO.findByPhone(fromPhone)
                    .map(c -> c.getFullName())
                    .orElse(fromPhone);

            sender.setBalance(sender.getBalance() - amount);
            receiver.setBalance(receiver.getBalance() + amount);

            Transaction senderTx = new Transaction(referenceId, amount, "TRANSFER_SENT");
            Transaction receiverTx = new Transaction(referenceId + "_IN", amount, "TRANSFER_RECEIVED");

            try (java.sql.Connection conn = org.igirewallet.phaseonecapstoneproject.lab2.DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    accountDAO.updateBalance(fromPhone, "WALLET", sender.getBalance(), conn);
                    accountDAO.updateBalance(toPhone, "WALLET", receiver.getBalance(), conn);
                    transactionDAO.create(senderTx, fromPhone, conn);
                    transactionDAO.create(receiverTx, toPhone, conn);
                    processedRequestDAO.save(referenceId, conn);
                    conn.commit();
                    processedReferenceIds.add(referenceId);
                } catch (Exception ex) {
                    conn.rollback();
                    throw new RuntimeException("Database error during transfer", ex);
                }
            }

            notificationController.createTransactionNotification(
                    fromPhone, "SENT", recipientName, amount, referenceId, sender.getBalance()
            );

            notificationController.createTransactionNotification(
                    toPhone, "RECEIVED", senderName, amount, referenceId + "_IN", receiver.getBalance()
            );

            return true;
        } catch (Exception e) {
            notificationController.showToast("❌ Transfer failed: " + e.getMessage(), "error");
            return false;
        }
    }

    public boolean processSavingsDeposit(String phoneNumber, double amount, boolean lockFunds, String pin) {
        String referenceId = generateReferenceId("SAV");

        if (isDuplicate(referenceId)) {
            notificationController.showToast("⚠️ DUPLICATE BLOCKED\nRef: " + referenceId, "warning");
            return false;
        }

        try {
            WalletAccount wallet = accountDAO.loadWallet(phoneNumber);
            SavingsAccount savings = accountDAO.loadSavings(phoneNumber);

            if (wallet == null || savings == null) {
                notificationController.showToast("Wallet or savings account was not found", "error");
                return false;
            }

            if (!isValidPin(pin)) {
                notificationController.showToast("Invalid PIN. PIN must be 5 digits", "error");
                return false;
            }

            if (!wallet.verifyPin(pin)) {
                notificationController.showToast("❌ Invalid PIN", "error");
                return false;
            }

            if (amount > wallet.getBalance()) {
                notificationController.showToast("❌ Insufficient wallet balance", "error");
                return false;
            }

            wallet.setBalance(wallet.getBalance() - amount);
            savings.depositFromWallet(amount, lockFunds);

            Transaction tx = new Transaction(referenceId, amount, Transaction.SAVINGS_DEPOSIT);

            runInTransaction(conn -> {
                accountDAO.updateBalance(phoneNumber, "WALLET", wallet.getBalance(), conn);
                accountDAO.updateBalance(phoneNumber, "SAVINGS", savings.getBalance(), conn);
                if (lockFunds && savings.getLockStartDate() != null) {
                    accountDAO.updateSavingsLock(phoneNumber, savings.getLockStartDate(), conn);
                }
                transactionDAO.create(tx, phoneNumber, conn);
                processedRequestDAO.save(referenceId, conn);
            });
            processedReferenceIds.add(referenceId);

            String lockMsg = lockFunds ? "\n🔒 Locked for 7 days" : "";
            notificationController.showToast(
                    "🏦 SAVINGS DEPOSIT: " + String.format("%,.0f", amount) + " RWF" + lockMsg +
                            "\n💰 Savings Balance: " + String.format("%,.0f", savings.getBalance()) + " RWF",
                    "success"
            );

            return true;
        } catch (Exception e) {
            notificationController.showToast("❌ Savings deposit failed: " + e.getMessage(), "error");
            return false;
        }
    }

    public boolean processSavingsWithdraw(String phoneNumber, double amount, String pin) {
        String referenceId = generateReferenceId("SWD");

        if (isDuplicate(referenceId)) {
            notificationController.showToast("⚠️ DUPLICATE BLOCKED\nRef: " + referenceId, "warning");
            return false;
        }

        try {
            WalletAccount wallet = accountDAO.loadWallet(phoneNumber);
            SavingsAccount savings = accountDAO.loadSavings(phoneNumber);

            if (wallet == null || savings == null) {
                notificationController.showToast("Wallet or savings account was not found", "error");
                return false;
            }

            if (!isValidPin(pin)) {
                notificationController.showToast("Invalid PIN. PIN must be 5 digits", "error");
                return false;
            }

            if (!wallet.verifyPin(pin)) {
                notificationController.showToast("❌ Invalid PIN", "error");
                return false;
            }

            double penalty = savings.calculateEarlyPenalty(amount);
            double total = amount + penalty;

            if (total > savings.getBalance()) {
                notificationController.showToast("❌ Insufficient savings balance", "error");
                return false;
            }

            savings.withdraw(amount);
            wallet.setBalance(wallet.getBalance() + amount);

            Transaction tx = new Transaction(referenceId, amount, Transaction.SAVINGS_WITHDRAW);

            runInTransaction(conn -> {
                accountDAO.updateBalance(phoneNumber, "WALLET", wallet.getBalance(), conn);
                accountDAO.updateBalance(phoneNumber, "SAVINGS", savings.getBalance(), conn);
                transactionDAO.create(tx, phoneNumber, conn);
                processedRequestDAO.save(referenceId, conn);
            });
            processedReferenceIds.add(referenceId);

            String penaltyMsg = penalty > 0 ? "\n⚠️ Penalty: " + String.format("%,.0f", penalty) + " RWF" : "";
            notificationController.showToast(
                    "💸 SAVINGS WITHDRAWAL: " + String.format("%,.0f", amount) + " RWF" + penaltyMsg +
                            "\n💰 New Savings Balance: " + String.format("%,.0f", savings.getBalance()) + " RWF",
                    "info"
            );

            return true;
        } catch (Exception e) {
            notificationController.showToast("❌ Savings withdrawal failed: " + e.getMessage(), "error");
            return false;
        }
    }

    public boolean processLoanRequest(String phoneNumber, double amount, String pin) {
        String referenceId = generateReferenceId("LON");

        if (isDuplicate(referenceId)) {
            notificationController.showToast("⚠️ DUPLICATE BLOCKED\nRef: " + referenceId, "warning");
            return false;
        }

        try {
            WalletAccount wallet = accountDAO.loadWallet(phoneNumber);
            SavingsAccount savings = accountDAO.loadSavings(phoneNumber);

            if (!isValidPin(pin)) {
                notificationController.showToast("Invalid PIN. PIN must be 5 digits", "error");
                return false;
            }

            if (!wallet.verifyPin(pin)) {
                notificationController.showToast("❌ Invalid PIN", "error");
                return false;
            }

            double availableLoan = getHistoryBasedAvailableLoan(phoneNumber);
            if (availableLoan <= 0) {
                notificationController.showToast("Not eligible for loan\nBuild savings history first or repay your current loan.", "warning");
                return false;
            }

            if (amount > availableLoan) {
                notificationController.showToast("Loan amount exceeds available loan of " +
                        String.format("%,.0f RWF", availableLoan), "warning");
                return false;
            }

            double approved = amount;
            double amountToRepay = approved + savings.calculateLoanInterest(approved);
            savings.setLoanBalance(savings.getLoanBalance() + amountToRepay);
            if (savings.getLoanDueDate() == null) {
                savings.setLoanDueDate(java.time.LocalDateTime.now().plusMonths(SavingsAccount.getLoanTermMonths()));
            }
            wallet.setBalance(wallet.getBalance() + approved);

            Transaction tx = new Transaction(referenceId, approved, Transaction.LOAN);

            runInTransaction(conn -> {
                accountDAO.updateBalance(phoneNumber, "WALLET", wallet.getBalance(), conn);
                accountDAO.updateLoan(savings, conn);
                transactionDAO.create(tx, phoneNumber, conn);
                processedRequestDAO.save(referenceId, conn);
            });
            processedReferenceIds.add(referenceId);

            notificationController.createTransactionNotification(
                    phoneNumber, "LOAN", null, approved, referenceId, wallet.getBalance()
            );

            return true;
        } catch (Exception e) {
            notificationController.showToast("❌ Loan request failed: " + e.getMessage(), "error");
            return false;
        }
    }

    public boolean processLoanRepayment(String phoneNumber, double amount, String pin) {
        String referenceId = generateReferenceId("LRP");

        if (isDuplicate(referenceId)) {
            notificationController.showToast("Duplicate request blocked\nRef: " + referenceId, "warning");
            return false;
        }

        try {
            WalletAccount wallet = accountDAO.loadWallet(phoneNumber);
            SavingsAccount savings = accountDAO.loadSavings(phoneNumber);

            if (wallet == null || savings == null) {
                notificationController.showToast("Wallet or savings account was not found", "error");
                return false;
            }

            if (!isValidPin(pin)) {
                notificationController.showToast("Invalid PIN. PIN must be 5 digits", "error");
                return false;
            }

            if (!wallet.verifyPin(pin)) {
                notificationController.showToast("Invalid PIN", "error");
                return false;
            }

            if (amount <= 0) {
                notificationController.showToast("Repayment amount must be greater than zero", "error");
                return false;
            }

            if (savings.getLoanBalance() <= 0) {
                notificationController.showToast("No outstanding loan to repay", "info");
                return false;
            }

            double repayment = Math.min(amount, savings.getLoanBalance());
            if (repayment > wallet.getBalance()) {
                notificationController.showToast("Insufficient wallet balance for loan repayment", "error");
                return false;
            }

            wallet.setBalance(wallet.getBalance() - repayment);
            savings.repayLoan(repayment);
            Transaction tx = new Transaction(referenceId, repayment, Transaction.LOAN_REPAYMENT);

            runInTransaction(conn -> {
                accountDAO.updateBalance(phoneNumber, "WALLET", wallet.getBalance(), conn);
                accountDAO.updateLoan(savings, conn);
                transactionDAO.create(tx, phoneNumber, conn);
                processedRequestDAO.save(referenceId, conn);
            });
            processedReferenceIds.add(referenceId);

            notificationController.createTransactionNotification(
                    phoneNumber, "LOAN_REPAYMENT", null, repayment, referenceId, wallet.getBalance()
            );

            return true;
        } catch (Exception e) {
            notificationController.showToast("Loan repayment failed: " + e.getMessage(), "error");
            return false;
        }
    }

    public List<Transaction> getTransactionHistory(String phoneNumber) {
        return transactionDAO.findByPhone(phoneNumber);
    }

    public List<Transaction> getTransactionHistoryByDateRange(String phoneNumber, LocalDate from, LocalDate to) {
        return transactionDAO.findByDateRange(phoneNumber, from, to);
    }

    public Map<String, Double> getDailySummary(LocalDate date) {
        return transactionDAO.getDailySummary(date);
    }

    public double getHistoryBasedLoanLimit(String phoneNumber) {
        SavingsAccount savings = accountDAO.loadSavings(phoneNumber);
        double currentSavings = savings != null ? savings.getBalance() : 0;
        double totalDeposits = 0;
        double totalWithdrawals = 0;

        for (Transaction transaction : transactionDAO.findByPhone(phoneNumber)) {
            if (Transaction.SAVINGS_DEPOSIT.equals(transaction.getTransactionType())) {
                totalDeposits += transaction.getAmount();
            } else if (Transaction.SAVINGS_WITHDRAW.equals(transaction.getTransactionType())) {
                totalWithdrawals += transaction.getAmount();
            }
        }

        double activityBase = Math.max(totalDeposits, currentSavings);
        double savingsActivity = activityBase - (totalWithdrawals * 0.15);
        if (activityBase < SavingsAccount.getMinSavingsForLoan()) {
            return 0;
        }

        double historyLimit = savingsActivity * 0.35;
        double currentBalanceLimit = currentSavings * 0.50;
        double fairLimit = Math.max(historyLimit, currentBalanceLimit);
        return Math.max(0, Math.min(fairLimit, activityBase * 0.50));
    }

    public double getHistoryBasedAvailableLoan(String phoneNumber) {
        SavingsAccount savings = accountDAO.loadSavings(phoneNumber);
        double outstanding = savings != null ? savings.getLoanBalance() : 0;
        return Math.max(0, getHistoryBasedLoanLimit(phoneNumber) - outstanding);
    }

    public void exportToCSV(String phoneNumber, String filePath) {
        List<Transaction> transactions = getTransactionHistory(phoneNumber);

        try (java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.FileWriter(filePath))) {
            writer.println("Date,Reference ID,Type,Amount (RWF)");
            for (Transaction t : transactions) {
                writer.printf("%s,%s,%s,%.2f%n",
                        t.getTimestamp().toLocalDate(),
                        t.getReferenceId(),
                        t.getTransactionType(),
                        t.getAmount()
                );
            }
            notificationController.showToast("📄 Transactions exported to CSV", "success");
        } catch (Exception e) {
            notificationController.showToast("❌ Export failed: " + e.getMessage(), "error");
        }
    }

    private String generateReferenceId(String prefix) {
        String date = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        String unique = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return prefix + "-" + date + "-" + unique;
    }

    private boolean isDuplicate(String referenceId) {
        return processedReferenceIds.contains(referenceId) || processedRequestDAO.exists(referenceId);
    }

    private boolean isValidPin(String pin) {
        return WalletAccount.isValidPinFormat(pin);
    }

    private void runInTransaction(SqlWork work) {
        try (Connection conn = org.igirewallet.phaseonecapstoneproject.lab2.DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                work.execute(conn);
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            throw new RuntimeException("Database transaction failed", e);
        }
    }

    @FunctionalInterface
    private interface SqlWork {
        void execute(Connection conn) throws Exception;
    }
}
