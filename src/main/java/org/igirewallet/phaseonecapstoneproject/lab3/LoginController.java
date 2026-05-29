package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.igirewallet.phaseonecapstoneproject.lab1.Customer;
import org.igirewallet.phaseonecapstoneproject.lab1.Account;
import org.igirewallet.phaseonecapstoneproject.lab1.SavingsAccount;
import org.igirewallet.phaseonecapstoneproject.lab1.WalletAccount;
import org.igirewallet.phaseonecapstoneproject.lab2.AccountDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.CustomerDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.DBConnection;

import java.util.Optional;

public class LoginController {

    private MainApplication mainApp;
    private AccountDAO accountDAO = new AccountDAO();
    private CustomerDAO customerDAO = new CustomerDAO();

    private TextField phoneField;
    private TextField pinDisplayField;
    private StringBuilder pinBuilder = new StringBuilder();
    private Label errorLabel;
    private int failedAttempts = 0;

    public BorderPane getView() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("login-root");

        VBox header = createHeader();
        root.setTop(header);

        VBox centerContent = createLoginForm();
        root.setCenter(centerContent);

        return root;
    }

    private VBox createHeader() {
        VBox header = new VBox();
        header.setAlignment(Pos.CENTER);
        header.getStyleClass().add("login-header");

        Text title = new Text("IgireWallet");
        title.setStyle("-fx-fill: white; -fx-font-size: 32px; -fx-font-weight: bold; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 10, 0, 0, 2);");

        Text subtitle = new Text("Secure Digital Payment Gateway");
        subtitle.setStyle("-fx-fill: rgba(255,255,255,0.7); -fx-font-size: 14px;");

        header.getChildren().addAll(title, subtitle);
        return header;
    }

    private VBox createLoginForm() {
        VBox formBox = new VBox(20);
        formBox.setAlignment(Pos.CENTER);
        formBox.setPadding(new Insets(40));

        VBox card = new VBox(20);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(400);
        card.setAlignment(Pos.CENTER);

        HBox phoneBox = new HBox(10);
        phoneBox.setAlignment(Pos.CENTER);
        Label phoneLabel = new Label("📱 Phone Number:");
        phoneLabel.getStyleClass().add("login-label");
        phoneField = new TextField();
        phoneField.setPromptText("078XXXXXXX");
        phoneField.getStyleClass().add("dark-text-field");
        phoneBox.getChildren().addAll(phoneLabel, phoneField);

        HBox pinDisplayBox = new HBox(10);
        pinDisplayBox.setAlignment(Pos.CENTER);
        Label pinLabel = new Label("🔒 5-digit PIN:");
        pinLabel.getStyleClass().add("login-label");
        pinDisplayField = new TextField();
        pinDisplayField.setEditable(false);
        pinDisplayField.setPrefWidth(100);
        pinDisplayField.getStyleClass().add("dark-text-field");
        pinDisplayBox.getChildren().addAll(pinLabel, pinDisplayField);

        GridPane pinPad = createPinPad();  // Returns GridPane, NOT Button

        errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #F5A623; -fx-font-weight: bold;");
        errorLabel.setVisible(false);

        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);

        Button loginBtn = new Button("Login");
        loginBtn.setStyle("-fx-background-color: #7A46DC; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8; -fx-font-weight: bold; -fx-cursor: hand;");
        loginBtn.setOnAction(e -> attemptLogin());

        Button createBtn = new Button("Create Account");
        createBtn.setStyle("-fx-background-color: transparent; -fx-border-color: rgba(255,255,255,0.3); -fx-border-radius: 8; -fx-text-fill: white; -fx-padding: 9 19; -fx-cursor: hand;");
        createBtn.setOnAction(e -> showCreateAccountForm());

        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color: linear-gradient(to right, #F5A623, #D48B11); -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8; -fx-font-weight: bold; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(245,166,35,0.4), 10, 0, 0, 4);");
        clearBtn.setOnAction(e -> clearPin());

        buttonBox.getChildren().addAll(loginBtn, createBtn, clearBtn);

        card.getChildren().addAll(phoneBox, pinDisplayBox, pinPad, errorLabel, buttonBox);
        formBox.getChildren().add(card);

        return formBox;
    }

    private GridPane createPinPad() {  // Returns GridPane, not Button
        GridPane pad = new GridPane();
        pad.setHgap(10);
        pad.setVgap(10);
        pad.setAlignment(Pos.CENTER);

        String[] buttons = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "✓"};
        int index = 0;
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                String value = buttons[index++];
                Button btn = new Button(value);
                btn.setPrefSize(70, 70);
                btn.getStyleClass().add("dark-pin-pad");
                btn.setOnAction(e -> handlePinPadInput(value));
                pad.add(btn, col, row);
            }
        }
        return pad;
    }

    private void handlePinPadInput(String value) {
        if (value.equals("⌫")) {
            if (pinBuilder.length() > 0) {
                pinBuilder.deleteCharAt(pinBuilder.length() - 1);
            }
        } else if (!value.equals("✓")) {
                if (pinBuilder.length() < Account.PIN_LENGTH) {
                    pinBuilder.append(value);
                }
        }

        StringBuilder display = new StringBuilder();
        for (int i = 0; i < pinBuilder.length(); i++) {
            display.append("●");
        }
        pinDisplayField.setText(display.toString());
    }

    private void clearPin() {
        pinBuilder.setLength(0);
        pinDisplayField.clear();
        errorLabel.setVisible(false);
    }

    private void attemptLogin() {
        String phone = phoneField.getText().trim();
        String pin = pinBuilder.toString();

        if (phone.isEmpty()) {
            showError("Please enter phone number");
            return;
        }

        if (!Account.isValidPinFormat(pin)) {
            showError("PIN must be exactly 5 digits");
            return;
        }

        Optional<Customer> customerOpt = customerDAO.findByPhone(phone);
        if (customerOpt.isEmpty()) {
            showError("No account found for this phone number");
            return;
        }
        Customer customer = customerOpt.get();

        if (customer.getLockedUntil() != null && customer.getLockedUntil().isAfter(java.time.LocalDateTime.now())) {
            long mins = java.time.Duration.between(java.time.LocalDateTime.now(), customer.getLockedUntil()).toMinutes();
            showError("Account locked. Try again in " + (mins + 1) + " minutes");
            return;
        }

        if ("INACTIVE".equalsIgnoreCase(customer.getAccountStatus())) {
            showError("Account is inactive due to inactivity. Contact admin.");
            return;
        }

        if (!accountDAO.walletExists(phone)) {
            showError("No wallet found for this phone number");
            return;
        }

        if (!accountDAO.validatePin(phone, pin, DBConnection.TYPE_WALLET)) {
            customerDAO.incrementFailedAttempts(phone);
            customer = customerDAO.findByPhone(phone).get();
            if (customer.getFailedAttempts() >= 3) {
                customerDAO.lockAccount(phone, java.time.LocalDateTime.now().plusMinutes(15));
                showError("Too many failed attempts. Account locked for 15 minutes.");
            } else {
                showError("Incorrect PIN. " + (3 - customer.getFailedAttempts()) + " attempts left");
            }
            return;
        }

        customerDAO.resetFailedAttempts(phone);

        WalletAccount wallet = accountDAO.loadWallet(phone);
        SavingsAccount savings = accountDAO.loadSavings(phone);
        String customerName = customer.getFullName();

        SessionManager.getInstance().login(phone, wallet, savings, customerName);


        if ("ADMIN".equalsIgnoreCase(customer.getRole())) {
            showSuccess("Login successful! Welcome Admin " + customerName);
            openAdminDashboard();
        } else {
            showSuccess("Login successful! Welcome " + customerName);
            openDashboard();
        }
    }


    private void showCreateAccountForm() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("login-root");

        Button topBackBtn = new Button("Back to Login");
        topBackBtn.setStyle("-fx-background-color: rgba(255,255,255,0.08); -fx-border-color: rgba(255,255,255,0.25); -fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: white; -fx-padding: 9 16; -fx-cursor: hand;");
        topBackBtn.setOnAction(e -> mainApp.showLoginScreen());

        HBox topActions = new HBox(topBackBtn);
        topActions.setAlignment(Pos.CENTER_LEFT);
        topActions.setPadding(new Insets(16, 20, 0, 20));
        root.setTop(new VBox(topActions, createHeader()));

        VBox formBox = new VBox(15);
        formBox.setAlignment(Pos.CENTER);
        formBox.setPadding(new Insets(40));

        VBox card = new VBox(15);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(420);

        Label title = new Label("Create Account");
        title.getStyleClass().add("login-title");
        title.setAlignment(Pos.CENTER);
        title.setMaxWidth(Double.MAX_VALUE);

        TextField nameField = new TextField();
        nameField.setPromptText("Full name");
        nameField.getStyleClass().add("dark-text-field");

        TextField emailField = new TextField();
        emailField.setPromptText("Email");
        emailField.getStyleClass().add("dark-text-field");

        TextField phoneInput = new TextField();
        phoneInput.setPromptText("078XXXXXXX");
        phoneInput.getStyleClass().add("dark-text-field");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Choose 5-digit PIN");
        pinField.getStyleClass().add("dark-text-field");

        PasswordField confirmPinField = new PasswordField();
        confirmPinField.setPromptText("Confirm 5-digit PIN");
        confirmPinField.getStyleClass().add("dark-text-field");

        Label messageLabel = new Label();
        messageLabel.setVisible(false);

        Button createBtn = new Button("Create Account");
        createBtn.setStyle("-fx-background-color: #7A46DC; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8; -fx-font-weight: bold; -fx-cursor: hand;");
        createBtn.setOnAction(e -> {
            try {
                String name = nameField.getText().trim();
                String email = emailField.getText().trim();
                String phone = phoneInput.getText().trim();
                String pin = pinField.getText();
                String confirmPin = confirmPinField.getText();

                if (name.isEmpty() || phone.isEmpty()) {
                    throw new IllegalArgumentException("Full name and phone number are required");
                }
                if (!Account.isValidPinFormat(pin)) {
                    throw new IllegalArgumentException("PIN must be exactly 5 digits");
                }
                if (!pin.equals(confirmPin)) {
                    throw new IllegalArgumentException("PINs do not match");
                }
                if (accountDAO.walletExists(phone) || customerDAO.exists(phone)) {
                    throw new IllegalArgumentException("This phone number is already registered");
                }

                Customer customer = new Customer(name, email, phone);
                customerDAO.save(customer);
                accountDAO.insertAccount(phone, DBConnection.TYPE_WALLET, pin, 0);
                accountDAO.insertAccount(phone, DBConnection.TYPE_SAVINGS, pin, 0);

                messageLabel.setText("Account created. You can login now.");
                messageLabel.setStyle("-fx-text-fill: #27AE60;");
                messageLabel.setVisible(true);
                clearPin();
            } catch (Exception ex) {
                messageLabel.setText(ex.getMessage());
                messageLabel.setStyle("-fx-text-fill: #F5A623; -fx-font-weight: bold;");
                messageLabel.setVisible(true);
            }
        });

        Button backBtn = new Button("Back to Login");
        backBtn.setStyle("-fx-background-color: transparent; -fx-border-color: rgba(255,255,255,0.3); -fx-border-radius: 8; -fx-text-fill: white; -fx-padding: 9 19; -fx-cursor: hand;");
        backBtn.setOnAction(e -> mainApp.showLoginScreen());

        HBox buttons = new HBox(10, createBtn, backBtn);
        buttons.setAlignment(Pos.CENTER);

        card.getChildren().addAll(title, nameField, emailField, phoneInput, pinField,
                confirmPinField, buttons, messageLabel);
        formBox.getChildren().add(card);
        root.setCenter(formBox);

        Scene scene = new Scene(root, 900, 600);
        scene.getStylesheets().add(
                java.util.Objects.requireNonNull(
                        getClass().getResource("/styles/wallet.css")
                ).toExternalForm()
        );
        mainApp.getPrimaryStage().setScene(scene);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setStyle("-fx-text-fill: #F5A623; -fx-font-weight: bold;");
    }

    private void showSuccess(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setStyle("-fx-text-fill: #27AE60;");
    }

    private void openDashboard() {
        DashboardController dashboard = new DashboardController();
        dashboard.setMainApp(mainApp);
        Scene scene = new Scene(dashboard.getView(), 900, 600);
        scene.getStylesheets().add(
                java.util.Objects.requireNonNull(
                        getClass().getResource("/styles/wallet.css")
                ).toExternalForm()
        );
        mainApp.getPrimaryStage().setScene(scene);
    }

    private void openAdminDashboard() {
        AdminController admin = new AdminController();
        admin.setMainApp(mainApp);
        Scene scene = new Scene(admin.getView(), 900, 600);
        scene.getStylesheets().add(
                java.util.Objects.requireNonNull(
                        getClass().getResource("/styles/wallet.css")
                ).toExternalForm()
        );
        mainApp.getPrimaryStage().setScene(scene);
    }

    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }
}
