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

        VBox header = createHeader();
        root.setTop(header);

        VBox centerContent = createLoginForm();
        root.setCenter(centerContent);

        return root;
    }

    private VBox createHeader() {
        VBox header = new VBox();
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(30, 20, 20, 20));
        header.setStyle("-fx-background-color: #1A5F7A;");

        Text title = new Text("IgireWallet");
        title.setStyle("-fx-fill: white; -fx-font-size: 32px; -fx-font-weight: bold;");

        Text subtitle = new Text("Secure Digital Payment Gateway");
        subtitle.setStyle("-fx-fill: rgba(255,255,255,0.8); -fx-font-size: 14px;");

        header.getChildren().addAll(title, subtitle);
        return header;
    }

    private VBox createLoginForm() {
        VBox formBox = new VBox(20);
        formBox.setAlignment(Pos.CENTER);
        formBox.setPadding(new Insets(40));

        VBox card = new VBox(20);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");
        card.setMaxWidth(400);
        card.setAlignment(Pos.CENTER);

        HBox phoneBox = new HBox(10);
        phoneBox.setAlignment(Pos.CENTER);
        Label phoneLabel = new Label("📱 Phone Number:");
        phoneField = new TextField();
        phoneField.setPromptText("078XXXXXXX");
        phoneBox.getChildren().addAll(phoneLabel, phoneField);

        HBox pinDisplayBox = new HBox(10);
        pinDisplayBox.setAlignment(Pos.CENTER);
        Label pinLabel = new Label("🔒 5-digit PIN:");
        pinDisplayField = new TextField();
        pinDisplayField.setEditable(false);
        pinDisplayField.setPrefWidth(100);
        pinDisplayBox.getChildren().addAll(pinLabel, pinDisplayField);

        GridPane pinPad = createPinPad();  // Returns GridPane, NOT Button

        errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #E74C3C;");
        errorLabel.setVisible(false);

        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);

        Button loginBtn = new Button("Login");
        loginBtn.setStyle("-fx-background-color: #22A699; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
        loginBtn.setOnAction(e -> attemptLogin());

        Button createBtn = new Button("Create Account");
        createBtn.setStyle("-fx-background-color: #1A5F7A; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
        createBtn.setOnAction(e -> showCreateAccountForm());

        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color: #7F8C8D; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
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
                btn.setStyle("-fx-background-color: white; -fx-font-size: 20px; -fx-font-weight: bold; -fx-background-radius: 35;");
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

        if (!accountDAO.walletExists(phone)) {
            showError("No wallet found for this phone number");
            failedAttempts++;
            checkLockout();
            return;
        }

        if (!accountDAO.validatePin(phone, pin, DBConnection.TYPE_WALLET)) {
            showError("Incorrect PIN");
            failedAttempts++;
            checkLockout();
            return;
        }


        WalletAccount wallet = accountDAO.loadWallet(phone);
        SavingsAccount savings = accountDAO.loadSavings(phone);
        Optional<Customer> customerOpt = customerDAO.findByPhone(phone);
        String customerName = customerOpt.map(Customer::getFullName).orElse("User");

        SessionManager.getInstance().login(phone, wallet, savings, customerName);

        showSuccess("Login successful! Welcome " + customerName);


        openDashboard();
    }

    private void checkLockout() {
        if (failedAttempts >= 3) {
            showError("Too many failed attempts. Account temporarily locked.");
            phoneField.setDisable(true);
        }
    }

    private void showCreateAccountForm() {
        BorderPane root = new BorderPane();
        root.setTop(createHeader());

        VBox formBox = new VBox(15);
        formBox.setAlignment(Pos.CENTER);
        formBox.setPadding(new Insets(40));

        VBox card = new VBox(15);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20;");
        card.setMaxWidth(420);

        Label title = new Label("Create Account");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TextField nameField = new TextField();
        nameField.setPromptText("Full name");

        TextField emailField = new TextField();
        emailField.setPromptText("Email");

        TextField phoneInput = new TextField();
        phoneInput.setPromptText("078XXXXXXX");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Choose 5-digit PIN");

        PasswordField confirmPinField = new PasswordField();
        confirmPinField.setPromptText("Confirm 5-digit PIN");

        Label messageLabel = new Label();
        messageLabel.setVisible(false);

        Button createBtn = new Button("Create Account");
        createBtn.setStyle("-fx-background-color: #22A699; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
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
                messageLabel.setStyle("-fx-text-fill: #E74C3C;");
                messageLabel.setVisible(true);
            }
        });

        Button backBtn = new Button("Back to Login");
        backBtn.setStyle("-fx-background-color: #7F8C8D; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 8;");
        backBtn.setOnAction(e -> mainApp.showLoginScreen());

        HBox buttons = new HBox(10, createBtn, backBtn);
        buttons.setAlignment(Pos.CENTER);

        card.getChildren().addAll(title, nameField, emailField, phoneInput, pinField,
                confirmPinField, buttons, messageLabel);
        formBox.getChildren().add(card);
        root.setCenter(formBox);

        mainApp.getPrimaryStage().setScene(new Scene(root, 900, 600));
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setStyle("-fx-text-fill: #E74C3C;");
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
        mainApp.getPrimaryStage().setScene(scene);
    }

    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }
}
