package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.igirewallet.phaseonecapstoneproject.lab2.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class NotificationController {

    private VBox notificationDrawer;
    private boolean isDrawerOpen = false;
    private Button bellButton;
    private Label unreadBadge;
    private int unreadCount = 0;
    private Stage drawerStage;

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("MMM dd, yyyy - HH:mm");

    public Button createNotificationBell() {
        bellButton = new Button("🔔");
        bellButton.setStyle("-fx-background-color: #EEF1F7; -fx-text-fill: #171927; -fx-font-size: 13px; " +
                "-fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 8 12; -fx-cursor: hand;");
        bellButton.setOnAction(e -> toggleNotificationDrawer());

        unreadBadge = new Label("0");
        unreadBadge.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-background-radius: 10; " +
                "-fx-padding: 2 6; -fx-font-size: 10px; -fx-font-weight: bold;");
        unreadBadge.setVisible(false);
        loadUnreadCount();

        return bellButton;
    }

    public void showToast(String message, String type) {
        if (bellButton == null || bellButton.getScene() == null || bellButton.getScene().getWindow() == null) {
            System.out.println(message);
            return;
        }

        Stage stage = (Stage) bellButton.getScene().getWindow();

        Popup popup = new Popup();
        VBox toast = new VBox();
        toast.setAlignment(Pos.CENTER);
        toast.setPadding(new Insets(12, 20, 12, 20));

        String backgroundColor;
        switch (type.toLowerCase()) {
            case "success":
                backgroundColor = "#27AE60";
                break;
            case "error":
                backgroundColor = "#E74C3C";
                break;
            case "warning":
                backgroundColor = "#F39C12";
                break;
            default:
                backgroundColor = "#1A5F7A";
                break;
        }

        toast.setStyle("-fx-background-color: " + backgroundColor + "; " +
                "-fx-background-radius: 8px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 10, 0, 0, 2);");

        String[] lines = message.split("\n");
        for (String line : lines) {
            Label msgLabel = new Label(line);
            msgLabel.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
            toast.getChildren().add(msgLabel);
        }

        popup.getContent().add(toast);

        popup.show(stage);
        double x = stage.getX() + stage.getWidth() - toast.getWidth() - 20;
        double y = stage.getY() + 60;
        popup.setX(x);
        popup.setY(y);

        PauseTransition delay = new PauseTransition(Duration.seconds(3));
        delay.setOnFinished(event -> popup.hide());
        delay.play();

        playNotificationSound();
    }

    private void playNotificationSound() {
        try {
            java.awt.Toolkit.getDefaultToolkit().beep();
        } catch (Exception e) {

        }
    }

    public void addNotification(String phoneNumber, String message, String type,
                                String referenceId, double amount) {
        String sql = """
            INSERT INTO notifications (customer_id, message, type, reference_id, amount, is_read, created_at)
            VALUES ((SELECT id FROM customers WHERE phone_number = ?), ?, ?, ?, ?, false, ?)
            """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setString(2, message);
            ps.setString(3, type);
            ps.setString(4, referenceId);
            ps.setDouble(5, amount);
            ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();

            loadUnreadCount();

        } catch (SQLException e) {
            System.err.println("Failed to save notification: " + e.getMessage());
        }
    }

    private void loadUnreadCount() {
        String sql = """
            SELECT COUNT(*) FROM notifications n
            JOIN customers c ON c.id = n.customer_id
            WHERE c.phone_number = ? AND n.is_read = false
            """;

        String phone = SessionManager.getInstance().getLoggedInPhone();
        if (phone == null) return;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    unreadCount = rs.getInt(1);
                    updateBadge();
                }
            }
        } catch (SQLException e) {
            System.err.println("Failed to load unread count: " + e.getMessage());
        }
    }

    private void updateBadge() {
        if (unreadBadge == null) {
            return;
        }

        if (unreadCount > 0) {
            unreadBadge.setText(String.valueOf(Math.min(unreadCount, 99)));
            unreadBadge.setVisible(true);
            if (bellButton != null) {
                bellButton.setText("🔔 " + Math.min(unreadCount, 99));
            }
        } else {
            unreadBadge.setVisible(false);
            if (bellButton != null) {
                bellButton.setText("🔔");
            }
        }
    }

    private void toggleNotificationDrawer() {
        if (isDrawerOpen) {
            closeNotificationDrawer();
        } else {
            openNotificationDrawer();
        }
    }

    private void openNotificationDrawer() {
        Stage stage = (Stage) bellButton.getScene().getWindow();


        notificationDrawer = new VBox();
        notificationDrawer.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 10 0 0 10; " +
                "-fx-border-color: #D9DEEA; -fx-border-width: 0 0 0 1; " +
                "-fx-effect: dropshadow(gaussian, rgba(31,35,55,0.22), 24, 0, -4, 0);");
        notificationDrawer.setPrefWidth(390);
        notificationDrawer.setMaxWidth(390);
        notificationDrawer.setPadding(new Insets(0));


        HBox header = new HBox();
        header.setPadding(new Insets(18, 18, 14, 18));
        header.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E7EAF2; -fx-border-width: 0 0 1 0;");
        header.setSpacing(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label titleLabel = new Label("Notifications");
        titleLabel.setStyle("-fx-text-fill: #171927; -fx-font-size: 18px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button markAllBtn = new Button("Mark all read");
        markAllBtn.setStyle("-fx-background-color: #EEF1F7; -fx-text-fill: #171927; -fx-font-weight: bold; " +
                "-fx-background-radius: 8; -fx-padding: 8 10; -fx-cursor: hand;");
        markAllBtn.setOnAction(e -> markAllAsRead());

        Button clearAllBtn = new Button("Clear all");
        clearAllBtn.setStyle("-fx-background-color: #FFF3E0; -fx-text-fill: #8A5200; -fx-font-weight: bold; " +
                "-fx-background-radius: 8; -fx-padding: 8 10; -fx-cursor: hand;");
        clearAllBtn.setOnAction(e -> clearAllNotifications());

        header.getChildren().addAll(titleLabel, spacer, markAllBtn, clearAllBtn);


        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #F7F9FC; -fx-background-color: #F7F9FC;");

        VBox notificationsList = new VBox();
        notificationsList.setSpacing(10);
        notificationsList.setPadding(new Insets(14));
        notificationsList.setStyle("-fx-background-color: #F7F9FC;");

        loadNotifications(notificationsList);

        scrollPane.setContent(notificationsList);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        notificationDrawer.getChildren().addAll(header, scrollPane);


        Scene drawerScene = new Scene(notificationDrawer, 390, stage.getHeight());
        drawerScene.setFill(Color.TRANSPARENT);

        drawerStage = new Stage();
        drawerStage.initOwner(stage);
        drawerStage.setScene(drawerScene);


        drawerStage.setX(stage.getX() + stage.getWidth() - 390);
        drawerStage.setY(stage.getY());

        drawerStage.show();

        isDrawerOpen = true;


        drawerStage.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                closeNotificationDrawer();
            }
        });

    }

    private void loadNotifications(VBox container) {
        container.getChildren().clear();

        String sql = """
            SELECT n.id, n.message, n.type, n.reference_id, n.amount, n.is_read, n.created_at
            FROM notifications n
            JOIN customers c ON c.id = n.customer_id
            WHERE c.phone_number = ?
            ORDER BY n.created_at DESC
            LIMIT 20
            """;

        String phone = SessionManager.getInstance().getLoggedInPhone();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    VBox item = createNotificationItem(
                            rs.getInt("id"),
                            rs.getString("message"),
                            rs.getString("type"),
                            rs.getBoolean("is_read"),
                            rs.getTimestamp("created_at").toLocalDateTime()
                    );
                    container.getChildren().add(item);
                }
            }
        } catch (SQLException e) {
            Label errorLabel = new Label("Failed to load notifications");
            errorLabel.setStyle("-fx-text-fill: #E74C3C; -fx-padding: 20px;");
            container.getChildren().add(errorLabel);
        }

        if (container.getChildren().isEmpty()) {
            Label emptyLabel = new Label("No notifications yet");
            emptyLabel.setStyle("-fx-padding: 40px; -fx-alignment: center; -fx-text-fill: #606577; -fx-font-size: 14px;");
            container.getChildren().add(emptyLabel);
        }
    }

    private VBox createNotificationItem(int id, String message, String type,
                                        boolean isRead, LocalDateTime timestamp) {
        VBox item = new VBox(5);
        item.setPadding(new Insets(14));
        item.setStyle("-fx-background-color: " + (isRead ? "#FFFFFF" : "#F3EEFF") + "; " +
                "-fx-background-radius: 8; -fx-border-color: " + (isRead ? "#E7EAF2" : "#CDBBFF") + "; " +
                "-fx-border-radius: 8; -fx-effect: dropshadow(gaussian, rgba(31,35,55,0.08), 10, 0, 0, 2);");

        String icon = "📢";
        switch (type) {
            case "SENT": icon = "📤"; break;
            case "RECEIVED": icon = "📥"; break;
            case "DEPOSIT": icon = "💵"; break;
            case "WITHDRAWAL": icon = "💸"; break;
            case "LOAN": icon = "🏦"; break;
            case "LOAN_REPAYMENT": icon = "🔄"; break;
            case "ALERT": icon = "⚠️"; break;
            default: icon = "📢";
        }

        Label messageLabel = new Label(icon + " " + message);
        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-text-fill: #171927; -fx-font-size: 13px;" + (!isRead ? " -fx-font-weight: bold;" : ""));

        Label timeLabel = new Label(timestamp.format(TIME_FORMATTER));
        timeLabel.setStyle("-fx-text-fill: #606577; -fx-font-size: 11px;");

        item.getChildren().addAll(messageLabel, timeLabel);

        item.setOnMouseClicked(e -> markAsRead(id, item));

        return item;
    }

    private void markAsRead(int notificationId, VBox item) {
        String sql = "UPDATE notifications SET is_read = true WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.executeUpdate();
            item.getStyleClass().remove("dark-notification-item-unread");
            item.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 8; -fx-border-color: #E7EAF2; " +
                    "-fx-border-radius: 8; -fx-effect: dropshadow(gaussian, rgba(31,35,55,0.08), 10, 0, 0, 2);");
            Label msgLabel = (Label) item.getChildren().get(0);
            msgLabel.setStyle("-fx-text-fill: #171927; -fx-font-size: 13px;");
            loadUnreadCount();
        } catch (SQLException e) {
            System.err.println("Failed to mark as read: " + e.getMessage());
        }
    }

    private void markAllAsRead() {
        String sql = """
            UPDATE notifications SET is_read = true 
            WHERE customer_id = (SELECT id FROM customers WHERE phone_number = ?)
            """;

        String phone = SessionManager.getInstance().getLoggedInPhone();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.executeUpdate();
            loadUnreadCount();

            if (isDrawerOpen && notificationDrawer != null) {
                VBox notificationsList = (VBox) ((ScrollPane) notificationDrawer.getChildren().get(1)).getContent();
                loadNotifications(notificationsList);
            }
        } catch (SQLException e) {
            System.err.println("Failed to mark all as read: " + e.getMessage());
        }
    }

    private void clearAllNotifications() {
        String sql = """
            DELETE FROM notifications 
            WHERE customer_id = (SELECT id FROM customers WHERE phone_number = ?)
            """;

        String phone = SessionManager.getInstance().getLoggedInPhone();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.executeUpdate();
            loadUnreadCount();

            if (isDrawerOpen && notificationDrawer != null) {
                VBox notificationsList = (VBox) ((ScrollPane) notificationDrawer.getChildren().get(1)).getContent();
                notificationsList.getChildren().clear();
                Label emptyLabel = new Label("No notifications");
                emptyLabel.setStyle("-fx-padding: 40px; -fx-alignment: center; -fx-text-fill: #606577; -fx-font-size: 14px;");
                notificationsList.getChildren().add(emptyLabel);
            }
        } catch (SQLException e) {
            System.err.println("Failed to clear notifications: " + e.getMessage());
        }
    }

    private void closeNotificationDrawer() {
        if (drawerStage != null) {
            drawerStage.close();
        }
        isDrawerOpen = false;
    }

    public void createTransactionNotification(String phoneNumber, String type,
                                              String recipientName, double amount,
                                              String referenceId, double newBalance) {
        String message;
        String notificationType;

        String shortRef = referenceId.substring(0, Math.min(12, referenceId.length()));

        switch (type) {
            case "SENT":
                message = String.format("SENT: %,.0f RWF to %s\nRef: %s\nNew Balance: %,.0f RWF",
                        amount, recipientName, shortRef, newBalance);
                notificationType = "SENT";
                break;
            case "RECEIVED":
                message = String.format("RECEIVED: %,.0f RWF from %s\nRef: %s\nNew Balance: %,.0f RWF",
                        amount, recipientName, shortRef, newBalance);
                notificationType = "RECEIVED";
                break;
            case "DEPOSIT":
                message = String.format("DEPOSIT: %,.0f RWF\nRef: %s\nNew Balance: %,.0f RWF",
                        amount, shortRef, newBalance);
                notificationType = "DEPOSIT";
                break;
            case "WITHDRAWAL":
                message = String.format("WITHDRAWAL: %,.0f RWF\nRef: %s\nNew Balance: %,.0f RWF",
                        amount, shortRef, newBalance);
                notificationType = "WITHDRAWAL";
                break;
            case "LOAN":
                message = String.format("LOAN APPROVED: %,.0f RWF\nRef: %s\nNew Balance: %,.0f RWF",
                        amount, shortRef, newBalance);
                notificationType = "LOAN";
                break;
            case "LOAN_REPAYMENT":
                message = String.format("LOAN PAYMENT: %,.0f RWF\nRef: %s\nWallet Balance: %,.0f RWF",
                        amount, shortRef, newBalance);
                notificationType = "LOAN_REPAYMENT";
                break;
            default:
                message = String.format("Transaction: %,.0f RWF\nRef: %s", amount, shortRef);
                notificationType = "ALERT";
        }

        addNotification(phoneNumber, message, notificationType, referenceId, amount);

        if (phoneNumber.equals(SessionManager.getInstance().getLoggedInPhone())) {
            showToast(message, notificationType.equals("SENT") || notificationType.equals("WITHDRAWAL") ? "info" : "success");
        }
    }
}
