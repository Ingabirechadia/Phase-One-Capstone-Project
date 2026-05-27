package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.igirewallet.phaseonecapstoneproject.lab1.Customer;
import org.igirewallet.phaseonecapstoneproject.lab1.Transaction;
import org.igirewallet.phaseonecapstoneproject.lab1.WalletAccount;
import org.igirewallet.phaseonecapstoneproject.lab2.AccountDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.CustomerDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.TransactionDAO;

import java.util.List;

public class AdminController {

    private MainApplication mainApp;
    private BorderPane rootPane;
    private CustomerDAO customerDAO = new CustomerDAO();
    private AccountDAO accountDAO = new AccountDAO();
    private TransactionDAO transactionDAO = new TransactionDAO();

    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }

    public BorderPane getView() {
        rootPane = new BorderPane();
        rootPane.setStyle("-fx-background-color: #070816; -fx-font-family: 'Segoe UI', Arial, sans-serif;");

        VBox topBar = new VBox(10);
        topBar.setPadding(new Insets(20));
        topBar.setAlignment(Pos.CENTER_LEFT);
        
        Label title = new Label("Admin Dashboard");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");

        Button logoutBtn = new Button("Logout");
        logoutBtn.setStyle("-fx-background-color: #F5A623; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;");
        logoutBtn.setOnAction(e -> {
            SessionManager.getInstance().logout();
            mainApp.showLoginScreen();
        });
        
        HBox header = new HBox(title, new Region(), logoutBtn);
        HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);
        header.setAlignment(Pos.CENTER);
        topBar.getChildren().add(header);

        rootPane.setTop(topBar);

        TableView<Customer> userTable = new TableView<>();
        userTable.setStyle("-fx-background-color: #111326; -fx-text-fill: white;");

        TableColumn<Customer, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getFullName()));
        nameCol.setPrefWidth(150);

        TableColumn<Customer, String> phoneCol = new TableColumn<>("Phone");
        phoneCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getPhoneNumber()));
        phoneCol.setPrefWidth(150);

        TableColumn<Customer, String> balanceCol = new TableColumn<>("Wallet Balance (RWF)");
        balanceCol.setCellValueFactory(data -> {
            WalletAccount w = accountDAO.loadWallet(data.getValue().getPhoneNumber());
            return new ReadOnlyStringWrapper(w != null ? String.format("%,.0f", w.getBalance()) : "0");
        });
        balanceCol.setPrefWidth(150);

        TableColumn<Customer, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> {
            boolean locked = data.getValue().getLockedUntil() != null && data.getValue().getLockedUntil().isAfter(java.time.LocalDateTime.now());
            return new ReadOnlyStringWrapper(locked ? "LOCKED" : "ACTIVE");
        });
        statusCol.setPrefWidth(100);

        userTable.getColumns().addAll(nameCol, phoneCol, balanceCol, statusCol);

        List<Customer> customers = customerDAO.findAll();
        userTable.getItems().addAll(customers);

        TableView<Transaction> transactionTable = new TableView<>();
        transactionTable.setStyle("-fx-background-color: #111326; -fx-text-fill: white;");

        TableColumn<Transaction, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getTimestamp() != null ? data.getValue().getTimestamp().toString() : "-"
        ));
        dateCol.setPrefWidth(170);

        TableColumn<Transaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getTransactionType()));
        typeCol.setPrefWidth(160);

        TableColumn<Transaction, String> refCol = new TableColumn<>("Reference");
        refCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getReferenceId()));
        refCol.setPrefWidth(220);

        TableColumn<Transaction, String> amountCol = new TableColumn<>("Amount (RWF)");
        amountCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(String.format("%,.0f", data.getValue().getAmount())));
        amountCol.setPrefWidth(140);

        transactionTable.getColumns().addAll(dateCol, typeCol, refCol, amountCol);
        transactionTable.getItems().addAll(transactionDAO.findAll());
        transactionTable.setPrefHeight(240);

        Label usersTitle = new Label("All Registered Users");
        usersTitle.setStyle("-fx-text-fill: #F5A623; -fx-font-size: 18px;");

        Label transactionsTitle = new Label("Global Transaction Logs");
        transactionsTitle.setStyle("-fx-text-fill: #F5A623; -fx-font-size: 18px;");

        VBox content = new VBox(14, usersTitle, userTable, transactionsTitle, transactionTable);
        content.setPadding(new Insets(20));

        rootPane.setCenter(content);

        return rootPane;
    }
}
