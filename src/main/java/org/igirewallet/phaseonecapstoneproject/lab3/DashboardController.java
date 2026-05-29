package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import org.igirewallet.phaseonecapstoneproject.lab1.Account;
import org.igirewallet.phaseonecapstoneproject.lab1.Customer;
import org.igirewallet.phaseonecapstoneproject.lab1.Transaction;
import org.igirewallet.phaseonecapstoneproject.lab1.WalletAccount;
import org.igirewallet.phaseonecapstoneproject.lab2.AccountDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.CustomerDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.DBConnection;
import org.igirewallet.phaseonecapstoneproject.lab2.TransactionDAO;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.format.DateTimeFormatter;
import javafx.stage.FileChooser;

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
        rootPane = new BorderPane();
        rootPane.getStyleClass().add("wallet-root");
        applyThemeClass(rootPane);
        rootPane.setStyle(appBackgroundStyle());


        VBox sidebar = createSidebar();
        rootPane.setLeft(sidebar);


        HBox header = createHeader();
        rootPane.setTop(header);


        mainContentArea = new VBox(20);
        mainContentArea.setPadding(new Insets(20));
        mainContentArea.setStyle(contentBackgroundStyle());


        showDashboardHome();

        rootPane.setCenter(mainContentArea);

        return rootPane;
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(15);
        sidebar.setStyle(sidebarStyle());
        sidebar.setPrefWidth(240);

        Text appTitle = new Text("IgireWallet");
        appTitle.setStyle("-fx-fill: white; -fx-font-size: 24px; -fx-font-weight: bold;");

        Label subtitle = new Label("Secure wallet");
        subtitle.setStyle("-fx-text-fill: rgba(255,255,255,0.60); -fx-font-size: 12px;");

        VBox menuItems = new VBox(5);
        menuItems.setPadding(new Insets(15, 0, 0, 0));

        Button homeBtn = createSidebarButton("🏠 Dashboard", this::showDashboardHome);
        Button profileBtn = createSidebarButton("👤 Profile", this::showProfile);
        Button sendBtn = createSidebarButton("💸 Send Money", this::showSendMoney);
        Button depositBtn = createSidebarButton("💵 Deposit", this::showDeposit);
        Button withdrawBtn = createSidebarButton("🏧 Withdraw", this::showWithdraw);
        Button savingsBtn = createSidebarButton("🏦 Savings", this::showSavings);
        Button loanBtn = createSidebarButton("💰 Loan", this::showLoan);
        Button historyBtn = createSidebarButton("📜 History", this::showTransactionHistory);
        Button insightsBtn = createSidebarButton("📊 Insights", this::showSpendingInsights);
        Button logoutBtn = createSidebarButton("🚪 Logout", this::logout);

        menuItems.getChildren().addAll(homeBtn, profileBtn, sendBtn, depositBtn, withdrawBtn,
                savingsBtn, loanBtn, historyBtn, insightsBtn, logoutBtn);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label footer = new Label("Digital Payment ");
        footer.setStyle("-fx-text-fill: rgba(255,255,255,0.45); -fx-font-size: 11px;");

        sidebar.getChildren().addAll(appTitle, subtitle, menuItems, spacer, footer);

        return sidebar;
    }

    private Button createSidebarButton(String text, Runnable action) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle(sidebarButtonStyle(false));
        btn.setOnAction(e -> action.run());

        btn.setOnMouseEntered(e -> btn.setStyle(sidebarButtonStyle(true)));
        btn.setOnMouseExited(e -> btn.setStyle(sidebarButtonStyle(false)));
        return btn;
    }

    private HBox createHeader() {
        HBox header = new HBox();
        header.setPadding(new Insets(15, 20, 15, 20));
        header.setStyle(headerStyle());
        header.setAlignment(Pos.CENTER_RIGHT);
        header.setSpacing(15);

        Label pageTitle = new Label("Dashboard");
        pageTitle.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + textColor() + ";");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label customerNameLabel = new Label("Welcome, " + SessionManager.getInstance().getCustomerName());
        customerNameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: " + mutedTextColor() + ";");

        ToggleButton themeToggle = new ToggleButton(darkMode ? "Light Mode" : "Dark Mode");
        themeToggle.setSelected(darkMode);
        themeToggle.setStyle(secondaryButtonStyle());
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;
            refreshTheme();
        });

        Button bellBtn = notificationController.createNotificationBell();
        bellBtn.setStyle(iconButtonStyle());
        transactionController.setNotificationController(notificationController);

        header.getChildren().addAll(pageTitle, spacer, themeToggle, customerNameLabel, bellBtn);

        return header;
    }

    private void showDashboardHome() {
        if (darkMode || !darkMode) {
            VBox content = new VBox(18);
            content.setStyle(contentBackgroundStyle());

            HBox topRow = new HBox(18);
            topRow.setAlignment(Pos.TOP_CENTER);

            WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
            double walletBalance = wallet != null ? wallet.getBalance() : 0;
            double savingsBalance = SessionManager.getInstance().getActiveSavings() != null ?
                    SessionManager.getInstance().getActiveSavings().getBalance() : 0;

            VBox walletCard = createBalanceCard("Total Balance", String.format("%,.0f RWF", walletBalance), "Wallet");
            VBox savingsCard = createBalanceCard("Savings Balance", String.format("%,.0f RWF", savingsBalance), "Savings");

            VBox quickPanel = new VBox(12);
            quickPanel.setStyle(panelStyle());
            quickPanel.setPrefWidth(260);

            Label quickTitle = new Label("Quick Actions");
            quickTitle.setStyle(sectionTitleStyle());

            Button depositBtn = new Button("Deposit");
            depositBtn.setStyle(primaryButtonStyle());
            depositBtn.setMaxWidth(Double.MAX_VALUE);
            depositBtn.setOnAction(e -> showDeposit());

            Button sendBtn = new Button("Send Money");
            sendBtn.setStyle(secondaryButtonStyle());
            sendBtn.setMaxWidth(Double.MAX_VALUE);
            sendBtn.setOnAction(e -> showSendMoney());

            Button withdrawBtn = new Button("Withdraw");
            withdrawBtn.setStyle(dangerButtonStyle());
            withdrawBtn.setMaxWidth(Double.MAX_VALUE);
            withdrawBtn.setOnAction(e -> showWithdraw());

            quickPanel.getChildren().addAll(quickTitle, depositBtn, sendBtn, withdrawBtn);
            topRow.getChildren().addAll(walletCard, savingsCard, quickPanel);

            VBox recentSection = new VBox(10);
            recentSection.setStyle(panelStyle());

            Label recentTitle = new Label("Recent Transactions");
            recentTitle.setStyle(sectionTitleStyle());

            TableView<Transaction> recentTable = createTransactionTable(8);
            recentTable.setPrefHeight(290);

            recentSection.getChildren().addAll(recentTitle, recentTable);

            content.getChildren().addAll(topRow, recentSection);
            updateMainContent(content);
            return;
        }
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
        VBox card = new VBox(10);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle(balanceCardStyle());
        card.setPrefWidth(270);
        card.setMinHeight(150);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.72); -fx-font-size: 13px; -fx-font-weight: bold;");

        Label amountLabel = new Label(amount);
        amountLabel.setStyle("-fx-text-fill: white; -fx-font-size: 30px; -fx-font-weight: bold;");

        Label accountLabel = new Label(icon);
        accountLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.72); -fx-font-size: 12px;");

        card.getChildren().addAll(titleLabel, amountLabel, accountLabel);

        return card;
    }

    private void showProfile() {
        VBox content = new VBox(20);
        content.setStyle(panelStyle());
        content.setMaxWidth(520);

        Label title = new Label("Profile & Security");
        title.setStyle(sectionTitleStyle());

        Customer customer = customerDAO.findByPhone(SessionManager.getInstance().getLoggedInPhone()).orElse(null);
        if (customer == null) {
            Label empty = new Label("Could not load your profile. Please log out and log in again.");
            empty.setStyle("-fx-text-fill: " + mutedTextColor() + ";");
            content.getChildren().add(empty);
            updateMainContent(content);
            return;
        }

        Label nameLabel = new Label("Full Name: " + customer.getFullName());
        Label emailLabel = new Label("Email: " + (customer.getEmail() == null || customer.getEmail().isBlank() ? "Not set" : customer.getEmail()));
        Label phoneLabel = new Label("Phone: " + customer.getPhoneNumber());
        Label roleLabel = new Label("Role: " + customer.getRole());
        Label statusLabel = new Label("Account Status: " + customer.getAccountStatus());
        Label lastActiveLabel = new Label("Last Active: " + (customer.getLastActiveAt() != null ? customer.getLastActiveAt().format(DATE_FORMAT) : "Unknown"));
        Label inactiveSinceLabel = new Label("Inactive Since: " + (customer.getInactiveSince() != null ? customer.getInactiveSince().format(DATE_FORMAT) : "N/A"));

        nameLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + textColor() + ";");
        emailLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + textColor() + ";");
        phoneLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + textColor() + ";");
        roleLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + textColor() + ";");
        statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + textColor() + ";");
        lastActiveLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + textColor() + ";");
        inactiveSinceLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + textColor() + ";");

        Label divider = new Label("Change PIN");
        divider.setStyle(sectionTitleStyle());

        PasswordField currentPinField = new PasswordField();
        currentPinField.setPromptText("Current 5-digit PIN");
        currentPinField.setStyle(fieldStyle());

        PasswordField newPinField = new PasswordField();
        newPinField.setPromptText("New 5-digit PIN");
        newPinField.setStyle(fieldStyle());

        PasswordField confirmPinField = new PasswordField();
        confirmPinField.setPromptText("Confirm new PIN");
        confirmPinField.setStyle(fieldStyle());

        Button updatePinBtn = new Button("Update PIN");
        updatePinBtn.setStyle(primaryButtonStyle());

        Label resultLabel = new Label();

        updatePinBtn.setOnAction(e -> {
            try {
                String currentPin = currentPinField.getText();
                String newPin = newPinField.getText();
                String confirmPin = confirmPinField.getText();

                WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
                if (wallet == null) {
                    throw new IllegalArgumentException("Active wallet not available.");
                }
                if (!Account.isValidPinFormat(currentPin) || !Account.isValidPinFormat(newPin)) {
                    throw new IllegalArgumentException("PIN must be exactly 5 digits.");
                }
                if (!newPin.equals(confirmPin)) {
                    throw new IllegalArgumentException("New PIN and confirmation do not match.");
                }
                if (!wallet.verifyPin(currentPin)) {
                    throw new IllegalArgumentException("Current PIN is incorrect.");
                }

                accountDAO.updatePin(wallet.getPhoneNumber(), DBConnection.TYPE_WALLET, newPin);
                accountDAO.updatePin(wallet.getPhoneNumber(), DBConnection.TYPE_SAVINGS, newPin);
                wallet.setPin(newPin);
                SessionManager.getInstance().getActiveSavings().setPin(newPin);

                resultLabel.setText("PIN updated successfully.");
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                currentPinField.clear();
                newPinField.clear();
                confirmPinField.clear();
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            }
        });

        VBox details = new VBox(10, nameLabel, emailLabel, phoneLabel, roleLabel, statusLabel, lastActiveLabel, inactiveSinceLabel);
        details.setStyle("-fx-padding: 12; -fx-background-color: " + controlColor() + "; -fx-background-radius: 10;");

        VBox pinSection = new VBox(12, divider, currentPinField, newPinField, confirmPinField, updatePinBtn, resultLabel);
        pinSection.setStyle("-fx-padding: 12; -fx-background-color: " + controlColor() + "; -fx-background-radius: 10;");

        content.getChildren().addAll(title, details, pinSection);
        updateMainContent(content);
    }

    private void exportTransactionsToCsv(List<Transaction> transactions, File file) throws Exception {
        StringBuilder csv = new StringBuilder();
        csv.append("Date,Time,Type,Reference,Amount\n");
        for (Transaction tx : transactions) {
            String date = tx.getTimestamp() != null ? tx.getTimestamp().format(DATE_FORMAT) : "";
            String time = tx.getTimestamp() != null ? tx.getTimestamp().format(TIME_FORMAT) : "";
            csv.append(escapeCsv(date)).append(',');
            csv.append(escapeCsv(time)).append(',');
            csv.append(escapeCsv(tx.getTransactionType())).append(',');
            csv.append(escapeCsv(tx.getReferenceId())).append(',');
            csv.append(escapeCsv(String.format("%,.0f", tx.getAmount()))).append('\n');
        }
        Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    private void showDeposit() {
        VBox content = new VBox(20);
        content.setStyle(panelStyle());
        content.setMaxWidth(400);

        Label title = new Label("Deposit Money");
        title.setStyle(sectionTitleStyle());

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button depositBtn = new Button("Confirm Deposit");
        depositBtn.setStyle(primaryButtonStyle());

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
                showLoan();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid amount");
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            }
        });

        content.getChildren().addAll(title, amountField, pinField, depositBtn, resultLabel);
        updateMainContent(content);
    }

    private void showSendMoney() {
        VBox content = new VBox(20);
        content.setStyle(panelStyle());
        content.setMaxWidth(400);

        Label title = new Label("Send Money");
        title.setStyle(sectionTitleStyle());

        TextField recipientField = new TextField();
        recipientField.setPromptText("Recipient Phone Number");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button sendBtn = new Button("Send");
        sendBtn.setStyle(primaryButtonStyle());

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
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            }
        });


        content.getChildren().addAll(title, recipientField, amountField, pinField, sendBtn, resultLabel);
        updateMainContent(content);
    }

    private void showWithdraw() {
        VBox content = new VBox(20);
        content.setStyle(panelStyle());
        content.setMaxWidth(560);

        Label title = new Label("Withdraw Money");
        title.setStyle(sectionTitleStyle());

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button withdrawBtn = new Button("Confirm Withdraw");
        withdrawBtn.setStyle("-fx-background-color: linear-gradient(to right, #F5A623, #D48B11); -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8; -fx-font-weight: bold; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(245,166,35,0.4), 10, 0, 0, 4);");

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
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            }
        });

        content.getChildren().addAll(title, amountField, pinField, withdrawBtn, resultLabel);
        updateMainContent(content);
    }

    private void showSavings() {
        VBox content = new VBox(20);
        content.setStyle(panelStyle());
        content.setMaxWidth(400);

        Label title = new Label("Savings Account");
        title.setStyle(sectionTitleStyle());

        double savingsBalance = SessionManager.getInstance().getActiveSavings().getBalance();
        Label balanceLabel = new Label(String.format("Current Savings: %,.0f RWF", savingsBalance));
        balanceLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: " + textColor() + ";");

        Label actionLabel = new Label("Move money to savings:");
        actionLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: " + mutedTextColor() + ";");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        CheckBox lockCheckBox = new CheckBox("Lock for 7 days");

        Button depositBtn = new Button("Transfer to Savings");
        depositBtn.setStyle(primaryButtonStyle());

        Button withdrawBtn = new Button("Withdraw from Savings");
        withdrawBtn.setStyle(dangerButtonStyle());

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
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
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
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            }
        });

        content.getChildren().addAll(title, balanceLabel, actionLabel, amountField, pinField,
                lockCheckBox, depositBtn, withdrawBtn, resultLabel);
        updateMainContent(content);
    }

    private void showLoan() {
        VBox content = new VBox(20);
        content.setStyle(panelStyle());
        content.setMaxWidth(400);

        Label title = new Label("Loan Services");
        title.setStyle(sectionTitleStyle());

        var savings = SessionManager.getInstance().getActiveSavings();
        WalletAccount wallet = SessionManager.getInstance().getActiveWallet();
        double savingsBalance = savings.getBalance();
        double walletBalance = wallet != null ? wallet.getBalance() : 0;
        double loanLimit = transactionController.getHistoryBasedLoanLimit(savings.getPhoneNumber());
        double outstandingLoan = savings.getLoanBalance();
        double availableLoan = transactionController.getHistoryBasedAvailableLoan(savings.getPhoneNumber());
        String dueDate = savings.getLoanDueDate() != null
                ? savings.getLoanDueDate().toLocalDate().format(DATE_FORMAT)
                : "No active loan";

        Label allowedLoanLabel = new Label(String.format("You can request up to %,.0f RWF", availableLoan));
        allowedLoanLabel.setStyle("-fx-background-color: linear-gradient(to right, #7A46DC, #4C2E91); " +
                "-fx-background-radius: 8; -fx-padding: 16; -fx-text-fill: white; " +
                "-fx-font-size: 20px; -fx-font-weight: bold;");
        allowedLoanLabel.setMaxWidth(Double.MAX_VALUE);
        allowedLoanLabel.setWrapText(true);

        Label infoLabel = new Label(String.format(
                "Wallet Balance: %,.0f RWF\nSavings Balance: %,.0f RWF\nHistory-Based Loan Limit: %,.0f RWF\nAvailable Now: %,.0f RWF",
                walletBalance, savingsBalance, loanLimit, availableLoan));
        infoLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: " + mutedTextColor() + ";");
        infoLabel.setWrapText(true);

        Label loanStatusLabel = new Label(String.format(
                "Current Loan Owed: %,.0f RWF\nInterest Rate: %.0f%% for %d month\nDue Date: %s",
                outstandingLoan,
                org.igirewallet.phaseonecapstoneproject.lab1.SavingsAccount.getLoanInterestRate() * 100,
                org.igirewallet.phaseonecapstoneproject.lab1.SavingsAccount.getLoanTermMonths(),
                dueDate));
        loanStatusLabel.setStyle("-fx-background-color: " + controlColor() + "; -fx-background-radius: 8; -fx-padding: 14;" +
                "-fx-text-fill: " + textColor() + "; -fx-font-size: 14px; -fx-font-weight: bold;");
        loanStatusLabel.setWrapText(true);

        TextField amountField = new TextField();
        amountField.setPromptText("Loan amount in RWF");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Enter your 5-digit PIN");

        Button requestBtn = new Button("Request Loan");
        requestBtn.setStyle(primaryButtonStyle());

        TextField repayAmountField = new TextField();
        repayAmountField.setPromptText("Repayment amount from wallet");

        PasswordField repayPinField = new PasswordField();
        repayPinField.setPromptText("Enter your 5-digit PIN");

        Button repayBtn = new Button("Pay Loan from Wallet");
        repayBtn.setStyle(secondaryButtonStyle());

        Label resultLabel = new Label();

        requestBtn.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");

                if (availableLoan <= 0) {
                    throw new IllegalArgumentException("No loan available. Add savings or repay your outstanding loan first.");
                }

                if (amount > availableLoan) {
                    throw new IllegalArgumentException("Loan amount exceeds available loan of " +
                            String.format("%,.0f RWF", availableLoan));
                }

                WalletAccount activeWallet = SessionManager.getInstance().getActiveWallet();
                if (!transactionController.processLoanRequest(activeWallet.getPhoneNumber(), amount, pinField.getText())) {
                    throw new IllegalArgumentException("Loan request failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Loan of %,.0f RWF approved. You will repay %,.0f RWF including 8%% interest.",
                        amount, amount + (amount * org.igirewallet.phaseonecapstoneproject.lab1.SavingsAccount.getLoanInterestRate())));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                amountField.clear();
                pinField.clear();
                showDashboardHome();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid amount");
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            }
        });

        repayBtn.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(repayAmountField.getText());
                if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");

                WalletAccount activeWallet = SessionManager.getInstance().getActiveWallet();
                if (!transactionController.processLoanRepayment(activeWallet.getPhoneNumber(), amount, repayPinField.getText())) {
                    throw new IllegalArgumentException("Loan repayment failed");
                }
                refreshSessionAccounts();

                resultLabel.setText(String.format("Paid %,.0f RWF from wallet toward your loan.", Math.min(amount, outstandingLoan)));
                resultLabel.setStyle("-fx-text-fill: #27AE60;");
                repayAmountField.clear();
                repayPinField.clear();
                showLoan();
            } catch (NumberFormatException ex) {
                resultLabel.setText("Please enter a valid repayment amount");
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            } catch (Exception ex) {
                resultLabel.setText(ex.getMessage());
                resultLabel.setStyle("-fx-text-fill: #F5A623;");
            }
        });

        Separator separator = new Separator();
        Label repayTitle = new Label("Pay Loan");
        repayTitle.setStyle(sectionTitleStyle());

        content.getChildren().addAll(title, allowedLoanLabel, loanStatusLabel, infoLabel, amountField, pinField, requestBtn,
                separator, repayTitle, repayAmountField, repayPinField, repayBtn, resultLabel);
        updateMainContent(content);
    }

    private void showTransactionHistory() {
        VBox content = new VBox(15);
        content.setStyle(panelStyle());

        Label title = new Label("Transaction History");
        title.setStyle(sectionTitleStyle());

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        TextField searchField = new TextField();
        searchField.setPromptText("Search by Reference ID or Type...");
        searchField.setStyle(fieldStyle());
        searchField.setPrefWidth(250);

        DatePicker fromDate = new DatePicker();
        fromDate.setPromptText("From date");
        fromDate.setPrefWidth(140);

        DatePicker toDate = new DatePicker();
        toDate.setPromptText("To date");
        toDate.setPrefWidth(140);

        Button clearFiltersBtn = new Button("Clear");
        clearFiltersBtn.setStyle(secondaryButtonStyle());

        filterBar.getChildren().addAll(new Label("🔍"), searchField, fromDate, toDate, clearFiltersBtn);
        ((Label) filterBar.getChildren().get(0)).setStyle("-fx-font-size: 16px; -fx-text-fill: " + textColor() + ";");


        List<Transaction> allTransactions = transactionDAO.findByPhone(SessionManager.getInstance().getLoggedInPhone());
        ObservableList<Transaction> observableList = FXCollections.observableArrayList(allTransactions);
        FilteredList<Transaction> filteredList = new FilteredList<>(observableList, t -> true);

        TableView<Transaction> historyTable = createTransactionTable(0);
        historyTable.setItems(filteredList);
        historyTable.setPrefHeight(380);

        Runnable applyFilters = () -> {
            String query = searchField.getText().trim().toLowerCase();
            LocalDate from = fromDate.getValue();
            LocalDate to = toDate.getValue();

            filteredList.setPredicate(t -> {
                boolean matchesSearch = query.isEmpty()
                        || (t.getReferenceId() != null && t.getReferenceId().toLowerCase().contains(query))
                        || (t.getTransactionType() != null && t.getTransactionType().toLowerCase().contains(query));

                boolean matchesFrom = from == null || (t.getTimestamp() != null && !t.getTimestamp().toLocalDate().isBefore(from));
                boolean matchesTo = to == null || (t.getTimestamp() != null && !t.getTimestamp().toLocalDate().isAfter(to));

                return matchesSearch && matchesFrom && matchesTo;
            });
        };

        searchField.textProperty().addListener((obs, o, n) -> applyFilters.run());
        fromDate.valueProperty().addListener((obs, o, n) -> applyFilters.run());
        toDate.valueProperty().addListener((obs, o, n) -> applyFilters.run());

        clearFiltersBtn.setOnAction(e -> {
            searchField.clear();
            fromDate.setValue(null);
            toDate.setValue(null);
        });

        Label countLabel = new Label(allTransactions.size() + " total transactions");
        countLabel.setStyle("-fx-text-fill: " + mutedTextColor() + "; -fx-font-size: 12px;");

        Button exportBtn = new Button("Export to CSV");
        exportBtn.setStyle(primaryButtonStyle());
        exportBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Transaction History");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            chooser.setInitialFileName("transaction-history.csv");
            File selectedFile = chooser.showSaveDialog(mainApp.getPrimaryStage());
            if (selectedFile != null) {
                try {
                    exportTransactionsToCsv(new ArrayList<>(filteredList), selectedFile);
                    notificationController.showToast("✅ Export completed", "success");
                } catch (Exception ex) {
                    notificationController.showToast("❌ Export failed: " + ex.getMessage(), "error");
                }
            }
        });

        HBox actionBar = new HBox(10, exportBtn);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        content.getChildren().addAll(title, filterBar, actionBar, historyTable, countLabel);
        updateMainContent(content);
    }

    private void showSpendingInsights() {
        VBox content = new VBox(20);
        content.setStyle(panelStyle());
        content.setAlignment(Pos.CENTER);

        Label title = new Label("Spending Insights");
        title.setStyle(sectionTitleStyle());

        List<Transaction> transactions = transactionDAO.findByPhone(SessionManager.getInstance().getLoggedInPhone());


        Map<String, Double> totals = new HashMap<>();
        for (Transaction t : transactions) {
            String type = t.getTransactionType();
            totals.merge(type, t.getAmount(), Double::sum);
        }

        if (totals.isEmpty()) {
            Label emptyLabel = new Label("No transaction data to display yet.\nStart making transactions to see your insights!");
            emptyLabel.setStyle("-fx-text-fill: " + mutedTextColor() + "; -fx-font-size: 14px; -fx-text-alignment: center;");
            content.getChildren().addAll(title, emptyLabel);
            updateMainContent(content);
            return;
        }

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        for (Map.Entry<String, Double> entry : totals.entrySet()) {
            pieData.add(new PieChart.Data(entry.getKey() + " (" + String.format("%,.0f", entry.getValue()) + " RWF)", entry.getValue()));
        }

        PieChart chart = new PieChart(pieData);
        chart.setTitle("Transaction Breakdown");
        chart.setLegendVisible(true);
        chart.setPrefHeight(400);
        chart.setStyle("-fx-title-fill: " + textColor() + ";");


        double totalAmount = totals.values().stream().mapToDouble(Double::doubleValue).sum();
        int totalCount = transactions.size();

        HBox stats = new HBox(30);
        stats.setAlignment(Pos.CENTER);

        VBox totalCard = new VBox(5);
        totalCard.setAlignment(Pos.CENTER);
        totalCard.setStyle(panelStyle());
        Label totalLabel = new Label("Total Volume");
        totalLabel.setStyle("-fx-text-fill: " + mutedTextColor() + "; -fx-font-size: 12px;");
        Label totalValue = new Label(String.format("%,.0f RWF", totalAmount));
        totalValue.setStyle("-fx-text-fill: " + textColor() + "; -fx-font-size: 18px; -fx-font-weight: bold;");
        totalCard.getChildren().addAll(totalLabel, totalValue);

        VBox countCard = new VBox(5);
        countCard.setAlignment(Pos.CENTER);
        countCard.setStyle(panelStyle());
        Label countLabel = new Label("Total Transactions");
        countLabel.setStyle("-fx-text-fill: " + mutedTextColor() + "; -fx-font-size: 12px;");
        Label countValue = new Label(String.valueOf(totalCount));
        countValue.setStyle("-fx-text-fill: " + textColor() + "; -fx-font-size: 18px; -fx-font-weight: bold;");
        countCard.getChildren().addAll(countLabel, countValue);

        VBox typesCard = new VBox(5);
        typesCard.setAlignment(Pos.CENTER);
        typesCard.setStyle(panelStyle());
        Label typesLabel = new Label("Unique Types");
        typesLabel.setStyle("-fx-text-fill: " + mutedTextColor() + "; -fx-font-size: 12px;");
        Label typesValue = new Label(String.valueOf(totals.size()));
        typesValue.setStyle("-fx-text-fill: " + textColor() + "; -fx-font-size: 18px; -fx-font-weight: bold;");
        typesCard.getChildren().addAll(typesLabel, typesValue);

        stats.getChildren().addAll(totalCard, countCard, typesCard);

        content.getChildren().addAll(title, chart, stats);
        updateMainContent(content);
    }

    private void logout() {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Logout");
        confirmation.setHeaderText("Logout Confirmation");
        confirmation.setContentText("Are you sure you want to log out?");
        confirmation.initOwner(mainApp.getPrimaryStage());

        confirmation.showAndWait().ifPresent(buttonType -> {
            if (buttonType == ButtonType.OK) {
                SessionManager.getInstance().logout();
                mainApp.showLoginScreen();
            }
        });
    }

    private void refreshSessionAccounts() {
        String phone = SessionManager.getInstance().getLoggedInPhone();
        SessionManager.getInstance().setActiveWallet(accountDAO.loadWallet(phone));
        SessionManager.getInstance().setActiveSavings(accountDAO.loadSavings(phone));
    }

    private TableView<Transaction> createTransactionTable(int limit) {
        TableView<Transaction> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setStyle(tableStyle());

        TableColumn<Transaction, String> dateCol = createTextColumn("Date", t ->
                t.getTimestamp() != null ? t.getTimestamp().format(DATE_FORMAT) : "-");
        TableColumn<Transaction, String> timeCol = createTextColumn("Time", t ->
                t.getTimestamp() != null ? t.getTimestamp().format(TIME_FORMAT) : "-");
        TableColumn<Transaction, String> typeCol = createTextColumn("Transaction", Transaction::getTransactionType);
        TableColumn<Transaction, String> refCol = createTextColumn("Reference", t ->
                t.getReferenceId() == null ? "-" : t.getReferenceId().substring(0, Math.min(12, t.getReferenceId().length())));
        TableColumn<Transaction, String> amountCol = createTextColumn("Amount", t ->
                String.format("%,.0f RWF", t.getAmount()));

        table.getColumns().add(dateCol);
        table.getColumns().add(timeCol);
        table.getColumns().add(typeCol);
        table.getColumns().add(amountCol);
        table.getColumns().add(refCol);

        List<Transaction> transactions = transactionDAO.findByPhone(SessionManager.getInstance().getLoggedInPhone());
        if (limit > 0 && transactions.size() > limit) {
            table.getItems().setAll(transactions.subList(0, limit));
        } else {
            table.getItems().setAll(transactions);
        }

        table.setPlaceholder(new Label("No transactions yet"));
        return table;
    }

    private TableColumn<Transaction, String> createTextColumn(String title, java.util.function.Function<Transaction, String> valueProvider) {
        TableColumn<Transaction, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(valueProvider.apply(data.getValue())));
        return column;
    }

    private void refreshTheme() {
        if (rootPane != null) {
            rootPane.setStyle(appBackgroundStyle());
            applyThemeClass(rootPane);
            rootPane.setLeft(createSidebar());
            rootPane.setTop(createHeader());
        }
        if (mainContentArea != null) {
            mainContentArea.setStyle(contentBackgroundStyle());
            showDashboardHome();
        }
    }

    private String appBackgroundStyle() {
        return "-fx-background-color: " + backgroundColor() + ";";
    }

    private String contentBackgroundStyle() {
        return "-fx-background-color: " + backgroundColor() + "; -fx-padding: 20;";
    }

    private String sidebarStyle() {
        return "-fx-background-color: linear-gradient(to bottom, #070816, #111326); -fx-padding: 24 18;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.30), 18, 0, 4, 0);";
    }

    private String sidebarButtonStyle(boolean hover) {
        String bg = hover ? "rgba(122, 70, 220, 0.55)" : "transparent";
        return "-fx-background-color: " + bg + "; -fx-text-fill: #F8F7FF; -fx-font-size: 14px;"
                + "-fx-padding: 12 14; -fx-background-radius: 8; -fx-alignment: CENTER_LEFT; -fx-cursor: hand;";
    }

    private String headerStyle() {
        return "-fx-background-color: " + surfaceColor() + ";"
                + "-fx-effect: dropshadow(gaussian, " + shadowColor() + ", 14, 0, 0, 3);";
    }

    private String panelStyle() {
        return "-fx-background-color: " + surfaceColor() + "; -fx-background-radius: 8; -fx-padding: 18;"
                + "-fx-effect: dropshadow(gaussian, " + shadowColor() + ", 18, 0, 0, 4);";
    }

    private String balanceCardStyle() {
        return "-fx-background-color: linear-gradient(to bottom right, #7A46DC, #4C2E91);"
                + "-fx-background-radius: 8; -fx-padding: 20;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.30), 18, 0, 0, 5);";
    }

    private String sectionTitleStyle() {
        return "-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: " + textColor() + ";";
    }

    private String primaryButtonStyle() {
        return "-fx-background-color: #7A46DC; -fx-text-fill: white; -fx-font-weight: bold;"
                + "-fx-padding: 11 18; -fx-background-radius: 8; -fx-cursor: hand;";
    }

    private String secondaryButtonStyle() {
        return "-fx-background-color: " + controlColor() + "; -fx-text-fill: " + textColor() + ";"
                + "-fx-font-weight: bold; -fx-padding: 10 16; -fx-background-radius: 8; -fx-cursor: hand;";
    }

    private String dangerButtonStyle() {
        return "-fx-background-color: linear-gradient(to right, #F5A623, #D48B11); -fx-text-fill: white; -fx-font-weight: bold;"
                + "-fx-padding: 11 18; -fx-background-radius: 8; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(245,166,35,0.4), 10, 0, 0, 4);";
    }

    private String iconButtonStyle() {
        return "-fx-background-color: " + controlColor() + "; -fx-text-fill: " + textColor() + ";"
                + "-fx-font-size: 16px; -fx-background-radius: 8; -fx-padding: 8 12; -fx-cursor: hand;";
    }

    private String tableStyle() {
        return "-fx-background-color: " + surfaceColor() + "; -fx-control-inner-background: " + surfaceColor() + ";"
                + "-fx-table-cell-border-color: transparent; -fx-background-radius: 8; -fx-text-background-color: " + textColor() + ";";
    }

    private String fieldStyle() {
        return "-fx-background-color: " + controlColor() + "; -fx-text-fill: " + textColor() + ";"
                + "-fx-prompt-text-fill: " + mutedTextColor() + "; -fx-border-color: "
                + (darkMode ? "#2D3150" : "#D9DEEA") + "; -fx-border-radius: 8; -fx-background-radius: 8;"
                + "-fx-padding: 10; -fx-font-size: 13px;";
    }

    private void applyThemeToControls(Node node) {
        if (node instanceof TextInputControl input) {
            input.setStyle(fieldStyle());
        } else if (node instanceof CheckBox checkBox) {
            checkBox.setStyle("-fx-text-fill: " + textColor() + "; -fx-font-weight: bold;");
        } else if (node instanceof Label label) {
            String style = label.getStyle();
            if (style == null || style.isEmpty()) {
                label.setStyle("-fx-text-fill: " + textColor() + ";");
            }
        }

        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyThemeToControls(child);
            }
        }
    }

    private String backgroundColor() {
        return darkMode ? "#080914" : "#F4F6FB";
    }

    private String surfaceColor() {
        return darkMode ? "#111326" : "#FFFFFF";
    }

    private String controlColor() {
        return darkMode ? "#1B1E33" : "#EEF1F7";
    }

    private String textColor() {
        return darkMode ? "#F8F7FF" : "#171927";
    }

    private String mutedTextColor() {
        return darkMode ? "#A9AAC0" : "#606577";
    }

    private String shadowColor() {
        return darkMode ? "rgba(0,0,0,0.35)" : "rgba(31,35,55,0.10)";
    }

    private void updateMainContent(VBox content) {
        mainContentArea.getChildren().clear();
        applyThemeToControls(content);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        mainContentArea.getChildren().add(scrollPane);
    }

    private void applyThemeClass(Parent parent) {
        parent.getStyleClass().removeAll("dark-theme", "light-theme");
        parent.getStyleClass().add(darkMode ? "dark-theme" : "light-theme");
    }
}
