package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.igirewallet.phaseonecapstoneproject.lab3.LoginController;
import  org.igirewallet.phaseonecapstoneproject.lab3.SessionManager;

public class MainApplication extends Application {

    private Stage primaryStage;
    private BorderPane rootLayout;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.primaryStage.setTitle("IgireWallet - Digital Payment Gateway");
        this.primaryStage.setMinWidth(900);
        this.primaryStage.setMinHeight(600);

        // Load login screen
        showLoginScreen();

        primaryStage.show();
    }

    public void showLoginScreen() {
        LoginController loginController = new LoginController();
        loginController.setMainApp(this);
        Scene scene = new Scene(loginController.getView(), 900, 600);
        scene.getStylesheets().add(getClass().getResource("/org/igirewallet/lab3/styles/wallet.css").toExternalForm());
        primaryStage.setScene(scene);
    }

    public void showMainApp() {
        // This will be called after successful login
        // We'll create DashboardController next
        primaryStage.setTitle("IgireWallet - Dashboard - " + SessionManager.getInstance().getCustomerName());
    }

    public Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}