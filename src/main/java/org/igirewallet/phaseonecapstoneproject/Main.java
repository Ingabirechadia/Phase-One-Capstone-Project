package org.igirewallet.phaseonecapstoneproject;



import org.igirewallet.phaseonecapstoneproject.lab1.*;
import org.igirewallet.phaseonecapstoneproject.lab2.AccountDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.CustomerDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.DBConnection;
import org.igirewallet.phaseonecapstoneproject.lab2.ProcessedRequestDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.TransactionDAO;

import java.util.*;

public class Main {

    private static final Scanner sc = new Scanner(System.in);
    private static final CustomerDAO customerDAO = new CustomerDAO();
    private static final AccountDAO accountDAO = new AccountDAO();
    private static final TransactionDAO transactionDAO = new TransactionDAO();
    private static final ProcessedRequestDAO processedRequestDAO = new ProcessedRequestDAO();

    private static final Map<String, Account> accountCache = new HashMap<>();
    private static final Set<String> processedReferenceIds = new HashSet<>();
    private static final List<Transaction> sessionTransactions = new ArrayList<>();

    private static String loggedInPhone;
    private static WalletAccount activeWallet;
    private static SavingsAccount activeSavings;

    private static String savingsKey(String phone) {
        return phone + "#SAVINGS";
    }

    public static void main(String[] args) {
        System.out.println("=============================");
        System.out.println("    IGIREWALLET ");
        System.out.println("=============================");

        try {
            DBConnection.getConnection();
            processedReferenceIds.addAll(processedRequestDAO.loadAll());
            refreshCacheFromDb();
            System.out.println("Database connected. Tables ready.");
        } catch (Exception e) {
            System.err.println("Cannot start without database: " + e.getMessage());
            return;
        }

        while (true) {
            printMenu();
            int choice = readInt("Choose option: ");

            switch (choice) {
                case 1 -> login();
                case 2 -> createAccount();
                case 3 -> requireLogin(() -> deposit());
                case 4 -> requireLogin(() -> withdraw());
                case 5 -> requireLogin(() -> sendMoney());
                case 6 -> requireLogin(() -> savingsDeposit());
                case 7 -> requireLogin(() -> savingsWithdraw());
                case 8 -> requireLogin(() -> viewBalance());
                case 9 -> requireLogin(() -> viewTransactions());
                case 10 -> requireLogin(() -> requestLoan());
                case 11 -> requireLogin(() -> repayLoan());
                case 12 -> logout();
                case 13 -> {
                    System.out.println("Thank you for using Igirewallet. Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option. Try again.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n--- MAIN MENU ---");
        if (loggedInPhone != null) {
            System.out.println("Logged in: " + loggedInPhone);
        }
        System.out.println("1. Login (phone + PIN)");
        System.out.println("2. Create Account");
        System.out.println("3. Deposit");
        System.out.println("4. Withdraw");
        System.out.println("5. Send Money");
        System.out.println("6. Savings Deposit (Wallet -> Savings)");
        System.out.println("7. Savings Withdraw (Savings -> Wallet)");
        System.out.println("8. View Balance");
        System.out.println("9. View Transactions");
        System.out.println("10. Request Loan (based on savings balance)");
        System.out.println("11. Repay Loan");
        System.out.println("12. Logout");
        System.out.println("13. Exit");
    }

    private static void logout() {
        if (loggedInPhone == null) {
            System.out.println("You are not logged in.");
            return;
        }
        String phone = loggedInPhone;
        loggedInPhone = null;
        activeWallet = null;
        activeSavings = null;
        sessionTransactions.clear();
        System.out.println("Logged out successfully. Goodbye, " + phone + ".");
    }

    private static void requireLogin(Runnable action) {
        if (loggedInPhone == null) {
            System.out.println("Please login first (option 1).");
            return;
        }
        if (!verifyPinForTransaction()) {
            return;
        }
        action.run();
    }


    private static void login() {
        if (loggedInPhone != null) {
            System.out.println("Already logged in as " + loggedInPhone + ". Logout first (option 12).");
            return;
        }

        System.out.println("\n--- LOGIN ---");
        String phone = readLine("Phone number: ");
        String pin = readLine(" PIN: ");

        if (!Account.isValidPinFormat(pin)) {
            System.out.println("PIN must be exactly 5 digits.");
            return;
        }

        if (!accountDAO.walletExists(phone)) {
            System.out.println("No wallet found for this phone. Use option 2 to create an account.");
            return;
        }

        if (!accountDAO.validatePin(phone, pin, DBConnection.TYPE_WALLET)) {
            System.out.println("Incorrect PIN. Access denied.");
            return;
        }

        loggedInPhone = phone;
        activeWallet = loadWalletFromCache(phone);
        activeSavings = loadSavingsFromCache(phone);
        System.out.println("Login successful. Welcome!");
        System.out.println(activeWallet);
        System.out.println(activeSavings);
    }

    private static void createAccount() {
        if (loggedInPhone != null) {
            System.out.println("Logout first (option 12) before creating another account.");
            return;
        }

        System.out.println("\n--- CREATE ACCOUNT ---");
        System.out.println("One phone number = one wallet (MoMo style).");

        String phone = readLine("Phone number: ");
        if (accountDAO.walletExists(phone) || customerDAO.exists(phone)) {
            System.out.println("This phone number is already registered.");
            return;
        }

        String pin = readLine("Choose 5-digit PIN: ");
        if (!Account.isValidPinFormat(pin)) {
            System.out.println("PIN must be exactly 5 digits.");
            return;
        }

        String confirmPin = readLine("Confirm PIN: ");
        if (!pin.equals(confirmPin)) {
            System.out.println("PINs do not match. Account not created.");
            return;
        }

        registerNewUser(phone, pin);
    }

    private static void registerNewUser(String phone, String pin) {
        String name = readLine("Full name: ");
        String email = readLine("Email: ");

        Customer customer = new Customer(name, email, phone);
        customerDAO.save(customer);

        accountDAO.insertAccount(phone, DBConnection.TYPE_WALLET, pin, 0);
        accountDAO.insertAccount(phone, DBConnection.TYPE_SAVINGS, pin, 0);

        WalletAccount wallet = new WalletAccount(0, phone, 0, pin);
        SavingsAccount savings = new SavingsAccount(0, phone, 0, pin);

        accountCache.put(phone, wallet);
        accountCache.put(savingsKey(phone), savings);

        loggedInPhone = phone;
        activeWallet = wallet;
        activeSavings = savings;

        refreshCacheFromDb();
        activeWallet = loadWalletFromCache(phone);
        activeSavings = loadSavingsFromCache(phone);

        System.out.println("Account created successfully.");
        System.out.println("Wallet + linked savings ready. You are now logged in.");
        System.out.println(activeWallet);
        System.out.println(activeSavings);
    }

    private static boolean verifyPinForTransaction() {
        String pin = readLine("Enter PIN to confirm transaction: ");
        if (!activeWallet.verifyPin(pin)) {
            System.out.println("Wrong PIN. Transaction cancelled.");
            return false;
        }
        return true;
    }

    private static void deposit() {
        double amount = readDouble("Deposit amount (RWF): ");
        String ref = UUID.randomUUID().toString();

        if (!beginTransaction(ref)) {
            return;
        }

        try {
            activeWallet.deposit(amount);
            persistWallet();
            recordTransaction(ref, amount, Transaction.DEPOSIT, loggedInPhone);
            System.out.println("Deposit successful. New balance: " + activeWallet.getBalance() + " RWF");
        } catch (Exception e) {
            System.out.println("Deposit failed: " + e.getMessage());
        }
    }

    private static void withdraw() {
        double amount = readDouble("Withdraw amount (RWF): ");
        double fee = WalletAccount.calculateWithdrawalFee(amount);
        System.out.printf("Withdrawal fee: %.2f RWF | Total debit: %.2f RWF%n", fee, amount + fee);

        String ref = UUID.randomUUID().toString();
        if (!beginTransaction(ref)) {
            return;
        }

        try {
            activeWallet.withdraw(amount);
            persistWallet();
            recordTransaction(ref, amount, Transaction.WITHDRAW, loggedInPhone);
            System.out.println("Withdrawal successful. New balance: " + activeWallet.getBalance() + " RWF");
        } catch (Exception e) {
            System.out.println("Withdrawal failed: " + e.getMessage());
        }
    }

    private static void sendMoney() {
        String toPhone = readLine("Recipient phone number: ");
        double amount = readDouble("Amount to send (RWF): ");

        if (toPhone.equals(loggedInPhone)) {
            System.out.println("Cannot send money to yourself.");
            return;
        }

        if (!accountDAO.walletExists(toPhone)) {
            System.out.println("Recipient wallet not found.");
            return;
        }

        if (transactionDAO.hasRecentDuplicateTransfer(loggedInPhone, toPhone, amount, 5)) {
            System.out.println("Similar transfer blocked. Wait 5 minutes before sending the same amount to this recipient.");
            return;
        }

        WalletAccount receiver = loadWalletFromCache(toPhone);
        if (receiver == null) {
            receiver = accountDAO.loadWallet(toPhone);
            accountCache.put(toPhone, receiver);
        }

        String ref = UUID.randomUUID().toString();
        if (!beginTransaction(ref)) {
            return;
        }

        try {
            debitWallet(amount);
            receiver.deposit(amount);

            persistWallet();
            accountDAO.updateBalance(toPhone, DBConnection.TYPE_WALLET, receiver.getBalance());

            recordTransaction(ref, amount, "TRANSFER_SENT", loggedInPhone);
            Transaction recvTx = new Transaction(ref + "_IN", amount, "TRANSFER_RECEIVED");
            transactionDAO.save(recvTx, toPhone);

            System.out.println("Transfer successful to " + toPhone);
            System.out.println("Your balance: " + activeWallet.getBalance() + " RWF");
        } catch (Exception e) {
            System.out.println("Transfer failed: " + e.getMessage());
        }
    }


    private static void savingsDeposit() {
        double amount = readDouble("Amount to move from wallet to savings (RWF): ");
        boolean lock = readLine("Lock savings for 7 days? Early withdrawal penalty 10% (y/n): ")
                .equalsIgnoreCase("y");

        String ref = UUID.randomUUID().toString();
        if (!beginTransaction(ref)) {
            return;
        }

        try {
            debitWallet(amount);
            activeSavings.depositFromWallet(amount, lock);

            persistWallet();
            persistSavings();

            recordTransaction(ref, amount, Transaction.SAVINGS_DEPOSIT, loggedInPhone);
            System.out.println("Savings deposit successful.");
            if (lock) {
                System.out.println("Funds locked for 7 days. Early withdrawal penalty: 10%");
            }
            System.out.println(activeSavings);
        } catch (Exception e) {
            System.out.println("Savings deposit failed: " + e.getMessage());
        }
    }

    private static void savingsWithdraw() {
        if (readLine("Apply simulated interest before withdraw? (y/n): ").equalsIgnoreCase("y")) {
            double interest = activeSavings.applyInterest();
            if (interest > 0) {
                System.out.printf("Interest earned: %.2f RWF%n", interest);
                persistSavings();
            } else {
                System.out.println("No interest applied (locked or zero balance).");
            }
        }

        double amount = readDouble("Amount to move from savings to wallet (RWF): ");
        double penalty = activeSavings.calculateEarlyPenalty(amount);

        if (penalty > 0) {
            System.out.printf("Early withdrawal penalty: %.2f RWF (lock not matured)%n", penalty);
        } else {
            System.out.println("Lock period matured — no penalty.");
        }

        String ref = UUID.randomUUID().toString();
        if (!beginTransaction(ref)) {
            return;
        }

        try {
            activeSavings.withdraw(amount);
            activeWallet.deposit(amount);

            persistSavings();
            persistWallet();

            recordTransaction(ref, amount, Transaction.SAVINGS_WITHDRAW, loggedInPhone);
            System.out.println("Savings withdrawal successful. Funds moved to wallet.");
            System.out.println("Wallet: " + activeWallet.getBalance() + " RWF | Savings: "
                    + activeSavings.getBalance() + " RWF");
        } catch (Exception e) {
            System.out.println("Savings withdrawal failed: " + e.getMessage());
        }
    }

    private static void requestLoan() {
        refreshAccountsFromDb();
        System.out.println("\n--- REQUEST LOAN ---");
        System.out.printf("Savings balance: %,.0f RWF%n", activeSavings.getBalance());
        System.out.printf("Minimum savings for loan: %,.0f RWF%n", SavingsAccount.getMinSavingsForLoan());
        System.out.printf("Max loan limit (50%% of savings): %,.0f RWF%n", activeSavings.getMaxEligibleLoanAmount());
        System.out.printf("Available to borrow now: %,.0f RWF%n", activeSavings.getAvailableLoanAmount());
        System.out.printf("Outstanding loan: %,.0f RWF%n", activeSavings.getLoanBalance());

        if (!activeSavings.isEligibleForLoan()) {
            System.out.println("Not eligible. Build savings balance first (min "
                    + SavingsAccount.getMinSavingsForLoan() + " RWF).");
            return;
        }

        double amount = readDouble("Loan amount to receive in wallet (RWF): ");
        String ref = UUID.randomUUID().toString();
        if (!beginTransaction(ref)) {
            return;
        }

        try {
            double approved = activeSavings.requestLoan(amount);
            activeWallet.deposit(approved);
            persistSavings();
            persistWallet();
            recordTransaction(ref, approved, Transaction.LOAN, loggedInPhone);
            System.out.println("Loan approved: " + approved + " RWF credited to wallet.");
            if (activeSavings.getLoanDueDate() != null) {
                System.out.println("Repayment due by: " + activeSavings.getLoanDueDate().toLocalDate());
            }
            System.out.println("Wallet: " + activeWallet.getBalance() + " RWF | Loan owed: "
                    + activeSavings.getLoanBalance() + " RWF");
        } catch (Exception e) {
            System.out.println("Loan request failed: " + e.getMessage());
        }
    }

    private static void repayLoan() {
        refreshAccountsFromDb();
        System.out.println("\n--- REPAY LOAN ---");
        System.out.printf("Outstanding loan: %,.0f RWF%n", activeSavings.getLoanBalance());
        System.out.printf("Wallet balance: %,.0f RWF%n", activeWallet.getBalance());

        if (activeSavings.getLoanBalance() <= 0) {
            System.out.println("No outstanding loan.");
            return;
        }

        double amount = readDouble("Repayment amount from wallet (RWF): ");
        String ref = UUID.randomUUID().toString();
        if (!beginTransaction(ref)) {
            return;
        }

        try {
            if (amount > activeWallet.getBalance()) {
                throw new IllegalArgumentException("Insufficient wallet balance for repayment");
            }
            debitWallet(amount);
            activeSavings.repayLoan(amount);
            persistWallet();
            persistSavings();
            recordTransaction(ref, amount, Transaction.LOAN_REPAYMENT, loggedInPhone);
            System.out.println("Loan repayment successful.");
            System.out.println("Remaining loan: " + activeSavings.getLoanBalance() + " RWF");
            System.out.println("Wallet balance: " + activeWallet.getBalance() + " RWF");
        } catch (Exception e) {
            System.out.println("Loan repayment failed: " + e.getMessage());
        }
    }

    private static void viewBalance() {
        refreshAccountsFromDb();
        System.out.println("\n--- BALANCES ---");
        System.out.println("Wallet:  " + activeWallet.getBalance() + " RWF");
        System.out.println("Savings: " + activeSavings.getBalance() + " RWF");
        System.out.printf("Loan owed: %,.0f RWF | Available loan: %,.0f RWF%n",
                activeSavings.getLoanBalance(), activeSavings.getAvailableLoanAmount());
        if (activeSavings.isLockedDepositActive()) {
            System.out.println("Savings lock: " +
                    (activeSavings.isLockMatured() ? "matured" : activeSavings.daysUntilUnlock() + " day(s) remaining"));
        }
    }

    private static void viewTransactions() {
        List<Transaction> dbTx = transactionDAO.findByPhone(loggedInPhone);
        List<Transaction> combined = new ArrayList<>(sessionTransactions);
        for (Transaction t : dbTx) {
            if (combined.stream().noneMatch(x -> x.getReferenceId().equals(t.getReferenceId()))) {
                combined.add(t);
            }
        }

        System.out.println("\n--- TRANSACTION HISTORY (" + loggedInPhone + ") ---");
        if (combined.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        combined.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));
        for (Transaction t : combined) {
            System.out.println(t);
        }
    }
    private static void debitWallet(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (amount > activeWallet.getBalance()) {
            throw new IllegalArgumentException("Insufficient wallet balance");
        }
        activeWallet.setBalance(activeWallet.getBalance() - amount);
    }


    private static boolean beginTransaction(String referenceId) {
        if (processedReferenceIds.contains(referenceId) || processedRequestDAO.exists(referenceId)) {
            System.out.println("Duplicate transaction rejected (reference already processed).");
            return false;
        }
        return true;
    }

    private static void recordTransaction(String referenceId, double amount, String type, String phone) {
        Transaction tx = new Transaction(referenceId, amount, type);
        activeWallet.addTransaction(tx);
        sessionTransactions.add(tx);

        transactionDAO.save(tx, phone);
        processedRequestDAO.save(referenceId);
        processedReferenceIds.add(referenceId);
    }

    private static void persistWallet() {
        accountDAO.updateBalance(loggedInPhone, DBConnection.TYPE_WALLET, activeWallet.getBalance());
        accountCache.put(loggedInPhone, activeWallet);
    }

    private static void persistSavings() {
        accountDAO.updateBalance(loggedInPhone, DBConnection.TYPE_SAVINGS, activeSavings.getBalance());
        accountDAO.updateLoan(activeSavings);
        if (activeSavings.isLockedDepositActive() && activeSavings.getLockStartDate() != null) {
            accountDAO.updateSavingsLock(loggedInPhone, activeSavings.getLockStartDate());
        } else {
            accountDAO.updateSavingsLock(loggedInPhone, null);
        }
        accountCache.put(savingsKey(loggedInPhone), activeSavings);
    }

    private static void refreshCacheFromDb() {
        for (WalletAccount w : accountDAO.loadAllWallets()) {
            accountCache.put(w.getPhoneNumber(), w);
            SavingsAccount s = accountDAO.loadSavings(w.getPhoneNumber());
            if (s != null) {
                accountCache.put(savingsKey(w.getPhoneNumber()), s);
            }
        }
    }

    private static void refreshAccountsFromDb() {
        activeWallet = accountDAO.loadWallet(loggedInPhone);
        activeSavings = accountDAO.loadSavings(loggedInPhone);
        accountCache.put(loggedInPhone, activeWallet);
        accountCache.put(savingsKey(loggedInPhone), activeSavings);
    }

    private static WalletAccount loadWalletFromCache(String phone) {
        Account a = accountCache.get(phone);
        if (a instanceof WalletAccount w) {
            return w;
        }
        WalletAccount w = accountDAO.loadWallet(phone);
        if (w != null) {
            accountCache.put(phone, w);
        }
        return w;
    }

    private static SavingsAccount loadSavingsFromCache(String phone) {
        Account a = accountCache.get(savingsKey(phone));
        if (a instanceof SavingsAccount s) {
            return s;
        }
        SavingsAccount s = accountDAO.loadSavings(phone);
        if (s != null) {
            accountCache.put(savingsKey(phone), s);
        }
        return s;
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid number.");
            }
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Double.parseDouble(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid amount.");
            }
        }
    }
}
