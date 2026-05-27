package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import org.igirewallet.phaseonecapstoneproject.lab1.Transaction;
import org.igirewallet.phaseonecapstoneproject.lab1.WalletAccount;
import org.igirewallet.phaseonecapstoneproject.lab2.AccountDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.CustomerDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.TransactionDAO;

import java.util.List;
import java.time.format.DateTimeFormatter;

public class DashboardController {

    private static boolean darkMode = true;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private MainApplication mainApp;
    private AccountDAO accountDAO = new AccountDAO();
    private TransactionDAO transactionDAO = new TransactionDAO();
    private CustomerDAO customerDAO = new CustomerDAO();
    private NotificationController notificationController = new NotificationController();
    private TransactionController transactionController = new TransactionController(notificationController);

    private Label walletBalanceLabel;
    private Label savingsBalanceLabel;
    private VBox mainContentArea;
    private BorderPane rootPane;


    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }

    public BorderPane getView() {
        BorderPane root = new BorderPane();


        VBox sidebar = createSidebar();
        root.setLeft(sidebar);


        HBox header = createHeader();
        root.setTop(header);


        mainContentArea = new VBox(20);
        mainContentArea.setPadding(new Insets(20));
        mainContentArea.setStyle("-fx-background-color: #F0F3F8;");


        showDashboardHome();

        root.setCenter(mainContentArea);

        return root;
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(15);
        sidebar.setStyle("-fx-background-color: #1A5F7A; -fx-padding: 20;");
        sidebar.setPrefWidth(220);

        Text appTitle = new Text("IgireWallet");
        appTitle.setStyle("-fx-fill: white; -fx-font-size: 20px; -fx-font-weight: bold;");

        VBox menuItems = new VBox(5);

        Button homeBtn = createSidebarButton("🏠 Dashboard", this::showDashboardHome);
        Button sendBtn = createSidebarButton("💸 Send Money", this::showSendMoney);
        Button depositBtn = createSidebarButton("💵 Deposit", this::showDeposit);
        Button withdrawBtn = createSidebarButton("🏧 Withdraw", this::showWithdraw);
        Button savingsBtn = createSidebarButton("🏦 Savings", this::showSavings);
        Button loanBtn = createSidebarButton("💰 Loan", this::showLoan);
        Button historyBtn = createSidebarButton("📜 History", this::showTransactionHistory);
        Button logoutBtn = createSidebarButton("🚪 Logout", this::logout);

        menuItems.getChildren().addAll(homeBtn, sendBtn, depositBtn, withdrawBtn,
                savingsBtn, loanBtn, historyBtn, logoutBtn);

        sidebar.getChildren().addAll(appTitle, menuItems);

        return sidebar;
    }

    private Button createSidebarButton(String text, Runnable action) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #E0E0E0; " +
                "-fx-padding: 10 15; -fx-alignment: CENTER_LEFT; -fx-cursor: hand;");
        btn.setOnAction(e -> action.run());

        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #22A699; -fx-text-fill: white; " +
                "-fx-padding: 10 15; -fx-alignment: CENTER_LEFT; -fx-cursor: hand;"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #E0E0E0; " +
                "-fx-padding: 10 15; -fx-alignment: CENTER_LEFT; -fx-cursor: hand;"));
        return btn;
    }

    private HBox createHeader() {
        HBox header = new HBox();
        header.setPadding(new Insets(15, 20, 15, 20));
        header.setStyle("-fx-background-color: white; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 5, 0, 0, 2);");
        header.setAlignment(Pos.CENTER_RIGHT);
        header.setSpacing(15);

        Label customerNameLabel = new Label("Welcome, " + SessionManager.getInstance().getCustomerName());
        customerNameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2C3E50;");

        // Notification bell
        Button bellBtn = notificationController.createNotificationBell();
        transactionController.setNotificationController(notificationController);

        header.getChildren().addAll(customerNameLabel, bellBtn);

        return header;
    }

    private void showDashboardHome() {
        VBox content = new VBox(20);


        HBox balanceCards = new HBox(20);
        balanceCards.setAlignment(Pos.CENTER);

        WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
        double walletBalance = wallet != null ? wallet.getBalance() : 0;
        double savingsBalance = SessionManager.getInstance().getActiveSavings() != null ?
                SessionManager.getInstance().getActiveSavings().getBalance() : 0;

        VBox walletCard = createBalanceCard("Wallet Balance", String.format("%,.0f RWF", walletBalance), "💳");
        VBox savingsCard = createBalanceCard("Savings Balance", String.format("%,.0f RWF", savingsBalance), "🏦");

        balanceCards.getChildren().addAll(walletCard, savingsCard);


        HBox quickActions = new HBox(15);
        quickActions.setAlignment(Pos.CENTER);
        quickActions.setPadding(new Insets(20, 0, 0, 0));

        Button depositBtn = new Button("💵 Deposit");
        depositBtn.setStyle("-fx-background-color: #22A699; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
        depositBtn.setOnAction(e -> showDeposit());

        Button sendBtn = new Button("📤 Send Money");
        sendBtn.setStyle("-fx-background-color: #1A5F7A; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
        sendBtn.setOnAction(e -> showSendMoney());

        Button withdrawBtn = new Button("💸 Withdraw");
        withdrawBtn.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
        withdrawBtn.setOnAction(e -> showWithdraw());

        quickActions.getChildren().addAll(depositBtn, sendBtn, withdrawBtn);


        VBox recentSection = new VBox(10);
        recentSection.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 15;");

        Label recentTitle = new Label("Recent Transactions");
        recentTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        ListView<String> recentList = new ListView<>();
        recentList.setPrefHeight(200);

        List<Transaction> transactions = transactionDAO.findByPhone(SessionManager.getInstance().getLoggedInPhone());
        for (int i = 0; i < Math.min(5, transactions.size()); i++) {
            Transaction t = transactions.get(i);
            recentList.getItems().add(String.format("%s | %,.0f RWF | %s",
                    t.getTimestamp().toLocalDate(), t.getAmount(), t.getTransactionType()));
        }

        recentSection.getChildren().addAll(recentTitle, recentList);

        content.getChildren().addAll(balanceCards, quickActions, recentSection);

        updateMainContent(content);
    }

    private VBox createBalanceCard(String title, String amount, String icon) {
        VBox card = new VBox(5);
        card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: linear-gradient(to right, #1A5F7A, #22A699); " +
                "-fx-background-radius: 12; -fx-padding: 20; -fx-min-width: 200;");

        Label titleLabel = new Label(icon + " " + title);
        titleLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.8); -fx-font-size: 14px;");

        Label amountLabel = new Label(amount);
        amountLabel.setStyle("-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: bold;");

        card.getChildren().addAll(titleLabel, amountLabel);

        return card;
    }

    private void showDeposit() {
        VBox content = new VBox(20);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");
        content.setMaxWidth(400);

        Label title = new Label("Deposit Money");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button depositBtn = new Button("Confirm Deposit");
        depositBtn.setStyle("-fx-background-color: #22A699; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");

        Label resultLabel = new Label();

        depositBtn.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");

                WalletAccount wallet = SessionManager.getInstance().getActiveWallet();

                if (!transactionController.processDeposit(amount, wallet.getPhoneNumber(), pinField.getText())) {
                    throw new IllegalArgumentException("Deposit failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Deposited %,.0f RWF successfully!", amount));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                amountField.clear();
                pinField.clear();
                showDashboardHome();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid amount");
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            }
        });

        content.getChildren().addAll(title, amountField, pinField, depositBtn, resultLabel);
        updateMainContent(content);
    }

    private void showSendMoney() {
        VBox content = new VBox(20);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");
        content.setMaxWidth(400);

        Label title = new Label("Send Money");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TextField recipientField = new TextField();
        recipientField.setPromptText("Recipient Phone Number");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button sendBtn = new Button("Send");
        sendBtn.setStyle("-fx-background-color: #22A699; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");

        Label resultLabel = new Label();

        sendBtn.setOnAction(e -> {
            try {
                String toPhone = recipientField.getText().trim();
                double amount = Double.parseDouble(amountField.getText());
                String pin = pinField.getText();

                WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
                if (!transactionController.processSendMoney(wallet.getPhoneNumber(), toPhone, amount, pin)) {
                    throw new IllegalArgumentException("Transfer failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Sent %,.0f RWF to %s", amount, toPhone));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                recipientField.clear();
                amountField.clear();
                pinField.clear();
                showDashboardHome();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter valid amount");
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            }
        });

        content.getChildren().addAll(title, recipientField, amountField, pinField, sendBtn, resultLabel);
        updateMainContent(content);
    }

    private void showWithdraw() {
        VBox content = new VBox(20);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");
        content.setMaxWidth(400);

        Label title = new Label("Withdraw Money");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button withdrawBtn = new Button("Confirm Withdraw");
        withdrawBtn.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");

        Label resultLabel = new Label();

        withdrawBtn.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                String pin = pinField.getText();

                if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");

                double fee = WalletAccount.calculateWithdrawalFee(amount);
                WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
                if (!transactionController.processWithdraw(amount, wallet.getPhoneNumber(), pin)) {
                    throw new IllegalArgumentException("Withdrawal failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Withdrew %,.0f RWF (Fee: %,.0f RWF)", amount, fee));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                amountField.clear();
                pinField.clear();
                showDashboardHome();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid amount");
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            }
        });

        content.getChildren().addAll(title, amountField, pinField, withdrawBtn, resultLabel);
        updateMainContent(content);
    }

    private void showSavings() {
        VBox content = new VBox(20);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");
        content.setMaxWidth(400);

        Label title = new Label("Savings Account");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        double savingsBalance = SessionManager.getInstance().getActiveSavings().getBalance();
        Label balanceLabel = new Label(String.format("Current Savings: %,.0f RWF", savingsBalance));
        balanceLabel.setStyle("-fx-font-size: 16px;");

        Label actionLabel = new Label("Move money to savings:");
        actionLabel.setStyle("-fx-font-weight: bold; -fx-margin-top: 20;");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        CheckBox lockCheckBox = new CheckBox("Lock for 7 days");

        Button depositBtn = new Button("Transfer to Savings");
        depositBtn.setStyle("-fx-background-color: #1A5F7A; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");

        Button withdrawBtn = new Button("Withdraw from Savings");
        withdrawBtn.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");

        Label resultLabel = new Label();

        depositBtn.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");

                WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
                if (!transactionController.processSavingsDeposit(
                        wallet.getPhoneNumber(), amount, lockCheckBox.isSelected(), pinField.getText())) {
                    throw new IllegalArgumentException("Savings deposit failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Transferred %,.0f RWF to savings", amount));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                amountField.clear();
                pinField.clear();
                showDashboardHome();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid amount");
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            }
        });

        withdrawBtn.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");

                WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
                if (!transactionController.processSavingsWithdraw(wallet.getPhoneNumber(), amount, pinField.getText())) {
                    throw new IllegalArgumentException("Savings withdrawal failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Withdrew %,.0f RWF from savings", amount));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                amountField.clear();
                pinField.clear();
                showDashboardHome();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid amount");
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            }
        });

        content.getChildren().addAll(title, balanceLabel, actionLabel, amountField, pinField,
                lockCheckBox, depositBtn, withdrawBtn, resultLabel);
        updateMainContent(content);
    }

    private void showLoan() {
        VBox content = new VBox(20);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");
        content.setMaxWidth(400);

        Label title = new Label("Loan Services");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        double savingsBalance = SessionManager.getInstance().getActiveSavings().getBalance();
        double maxLoan = SessionManager.getInstance().getActiveSavings().getMaxEligibleLoanAmount();

        Label infoLabel = new Label(String.format("Savings Balance: %,.0f RWF\nMax Loan Available: %,.0f RWF", savingsBalance, maxLoan));
        infoLabel.setStyle("-fx-font-size: 14px;");

        TextField amountField = new TextField();
        amountField.setPromptText("Loan amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button requestBtn = new Button("Request Loan");
        requestBtn.setStyle("-fx-background-color: #F39C12; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");

        Label resultLabel = new Label();

        requestBtn.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");

                if (amount > maxLoan) {
                    throw new IllegalArgumentException("Loan amount exceeds eligibility");
                }

                WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
                if (!transactionController.processLoanRequest(wallet.getPhoneNumber(), amount, pinField.getText())) {
                    throw new IllegalArgumentException("Loan request failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Loan of %,.0f RWF approved and disbursed!", amount));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                amountField.clear();
                pinField.clear();
                showDashboardHome();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid amount");
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #E74C3C;");
            }
        });

        content.getChildren().addAll(title, infoLabel, amountField, pinField, requestBtn, resultLabel);
        updateMainContent(content);
    }

    private void showTransactionHistory() {
        VBox content = new VBox(20);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");

        Label title = new Label("Transaction History");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        ListView<String> historyList = new ListView<>();
        historyList.setPrefHeight(400);

        List<Transaction> transactions = transactionDAO.findByPhone(SessionManager.getInstance().getLoggedInPhone());
        for (Transaction t : transactions) {
            historyList.getItems().add(String.format("%s | %,.0f RWF | %s | Ref: %s",
                    t.getTimestamp().toLocalDate(), t.getAmount(), t.getTransactionType(),
                    t.getReferenceId().substring(0, Math.min(12, t.getReferenceId().length()))));
        }

        if (transactions.isEmpty()) {
            historyList.getItems().add("No transactions yet");
        }

        content.getChildren().addAll(title, historyList);
        updateMainContent(content);
    }

    private void logout() {
        SessionManager.getInstance().logout();
        mainApp.showLoginScreen();
    }

    private void refreshSessionAccounts() {
        String phone = SessionManager.getInstance().getLoggedInPhone();
        SessionManager.getInstance().setActiveWallet(accountDAO.loadWallet(phone));
        SessionManager.getInstance().setActiveSavings(accountDAO.loadSavings(phone));
    }

    private void updateMainContent(VBox content) {
        mainContentArea.getChildren().clear();
        mainContentArea.getChildren().add(content);
    }
}
