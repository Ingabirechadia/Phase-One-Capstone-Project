package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.igirewallet.phaseonecapstoneproject.lab1.Customer;
import org.igirewallet.phaseonecapstoneproject.lab2.CustomerDAO;
import org.igirewallet.phaseonecapstoneproject.lab2.TransactionDAO;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class AdminController {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");

    private MainApplication mainApp;
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }

    public BorderPane getView() {
        BorderPane root = new BorderPane();
        root.getStyleClass().addAll("wallet-root", "dark-theme");
        root.setStyle("-fx-background-color: #080914; -fx-font-family: 'Segoe UI', Arial, sans-serif;");

        root.setTop(createHeader());
        root.setCenter(createContent());

        return root;
    }

    private HBox createHeader() {
        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 24, 18, 24));
        header.setStyle("-fx-background-color: #111326; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 14, 0, 0, 3);");

        Label title = new Label("Admin Dashboard");
        title.setStyle("-fx-text-fill: #F8F7FF; -fx-font-size: 24px; -fx-font-weight: bold;");

        Label subtitle = new Label("Application-wide transactions");
        subtitle.setStyle("-fx-text-fill: #A9AAC0; -fx-font-size: 13px;");

        VBox titleBox = new VBox(2, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button logoutBtn = new Button("Logout");
        logoutBtn.setStyle("-fx-background-color: #F5A623; -fx-text-fill: #070816; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 10 16; -fx-cursor: hand;");
        logoutBtn.setOnAction(e -> {
            SessionManager.getInstance().logout();
            mainApp.showLoginScreen();
        });

        header.getChildren().addAll(titleBox, spacer, logoutBtn);
        return header;
    }

    private ScrollPane createContent() {
        List<Customer> customers = customerDAO.findAll();
        List<TransactionDAO.AdminTransaction> transactions = transactionDAO.findAllForAdmin();

        VBox content = new VBox(18);
        content.setPadding(new Insets(24));

        GridPane stats = new GridPane();
        stats.setHgap(14);
        stats.setVgap(14);
        stats.add(createStatCard("Registered Users", String.valueOf(customers.size())), 0, 0);
        stats.add(createStatCard("Transactions", String.valueOf(transactions.size())), 1, 0);
        stats.add(createStatCard("Total Volume", String.format("%,.0f RWF", totalVolume(transactions))), 2, 0);
        stats.add(createStatCard("Loan Volume", String.format("%,.0f RWF", totalByType(transactions, "LOAN"))), 3, 0);

        Label transactionsTitle = new Label("Global Transaction Logs");
        transactionsTitle.setStyle(sectionTitleStyle());

        TextField searchField = new TextField();
        searchField.setPromptText("Search customer, phone, type, or reference");
        searchField.setStyle(fieldStyle());
        searchField.setMaxWidth(420);

        TableView<TransactionDAO.AdminTransaction> transactionTable = createTransactionTable(transactions, searchField);
        VBox.setVgrow(transactionTable, Priority.ALWAYS);

        Separator separator = new Separator();

        Label usersTitle = new Label("All Registered Users");
        usersTitle.setStyle(sectionTitleStyle());

        TableView<Customer> userTable = createUserTable(customers);

        content.getChildren().addAll(stats, transactionsTitle, searchField, transactionTable, separator, usersTitle, userTable);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scrollPane;
    }

    private VBox createStatCard(String label, String value) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(16));
        card.setMinWidth(180);
        card.setStyle("-fx-background-color: #111326; -fx-background-radius: 8; -fx-border-color: rgba(255,255,255,0.08); -fx-border-radius: 8;");

        Label labelNode = new Label(label);
        labelNode.setStyle("-fx-text-fill: #A9AAC0; -fx-font-size: 12px; -fx-font-weight: bold;");

        Label valueNode = new Label(value);
        valueNode.setStyle("-fx-text-fill: #F8F7FF; -fx-font-size: 22px; -fx-font-weight: bold;");

        card.getChildren().addAll(labelNode, valueNode);
        return card;
    }

    private TableView<TransactionDAO.AdminTransaction> createTransactionTable(
            List<TransactionDAO.AdminTransaction> transactions,
            TextField searchField
    ) {
        ObservableList<TransactionDAO.AdminTransaction> rows = FXCollections.observableArrayList(transactions);
        FilteredList<TransactionDAO.AdminTransaction> filteredRows = new FilteredList<>(rows, row -> true);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            String query = newValue == null ? "" : newValue.trim().toLowerCase();
            filteredRows.setPredicate(row -> query.isEmpty()
                    || contains(row.customerName(), query)
                    || contains(row.phoneNumber(), query)
                    || contains(row.transactionType(), query)
                    || contains(row.referenceId(), query));
        });

        TableView<TransactionDAO.AdminTransaction> table = new TableView<>(filteredRows);
        table.setPrefHeight(420);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setStyle(tableStyle());

        TableColumn<TransactionDAO.AdminTransaction, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().timestamp() != null ? data.getValue().timestamp().format(DATE_TIME_FORMAT) : "-"
        ));

        TableColumn<TransactionDAO.AdminTransaction, String> customerCol = new TableColumn<>("Customer");
        customerCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().customerName()));

        TableColumn<TransactionDAO.AdminTransaction, String> phoneCol = new TableColumn<>("Phone");
        phoneCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().phoneNumber()));

        TableColumn<TransactionDAO.AdminTransaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().transactionType()));

        TableColumn<TransactionDAO.AdminTransaction, String> refCol = new TableColumn<>("Reference");
        refCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().referenceId()));

        TableColumn<TransactionDAO.AdminTransaction, String> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(String.format("%,.0f RWF", data.getValue().amount())));

        table.getColumns().addAll(dateCol, customerCol, phoneCol, typeCol, amountCol, refCol);
        table.setPlaceholder(new Label("No transactions recorded yet"));
        return table;
    }

    private TableView<Customer> createUserTable(List<Customer> customers) {
        TableView<Customer> table = new TableView<>();
        table.setPrefHeight(260);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setStyle(tableStyle());

        TableColumn<Customer, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getFullName()));

        TableColumn<Customer, String> phoneCol = new TableColumn<>("Phone");
        phoneCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getPhoneNumber()));

        TableColumn<Customer, String> emailCol = new TableColumn<>("Email");
        emailCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getEmail()));

        TableColumn<Customer, String> roleCol = new TableColumn<>("Role");
        roleCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getRole()));

        TableColumn<Customer, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> {
            boolean locked = data.getValue().getLockedUntil() != null
                    && data.getValue().getLockedUntil().isAfter(java.time.LocalDateTime.now());
            return new ReadOnlyStringWrapper(locked ? "LOCKED" : "ACTIVE");
        });

        table.getColumns().addAll(nameCol, phoneCol, emailCol, roleCol, statusCol);
        table.getItems().addAll(customers);
        table.setPlaceholder(new Label("No users found"));
        return table;
    }

    private double totalVolume(List<TransactionDAO.AdminTransaction> transactions) {
        return transactions.stream().mapToDouble(TransactionDAO.AdminTransaction::amount).sum();
    }

    private double totalByType(List<TransactionDAO.AdminTransaction> transactions, String type) {
        return transactions.stream()
                .filter(transaction -> type.equals(transaction.transactionType()))
                .mapToDouble(TransactionDAO.AdminTransaction::amount)
                .sum();
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    private String sectionTitleStyle() {
        return "-fx-text-fill: #F8F7FF; -fx-font-size: 18px; -fx-font-weight: bold;";
    }

    private String fieldStyle() {
        return "-fx-background-color: #1B1E33; -fx-text-fill: #F8F7FF; -fx-prompt-text-fill: #A9AAC0; "
                + "-fx-border-color: #2D3150; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10;";
    }

    private String tableStyle() {
        return "-fx-background-color: #111326; -fx-control-inner-background: #111326; "
                + "-fx-table-cell-border-color: rgba(255,255,255,0.08); -fx-text-background-color: #F8F7FF;";
    }
}
