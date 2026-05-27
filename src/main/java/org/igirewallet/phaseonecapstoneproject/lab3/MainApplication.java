package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Objects;

public class MainApplication extends Application {

    private Stage primaryStage;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;

        this.primaryStage.setTitle("IgireWallet - Digital Payment Gateway");
        this.primaryStage.setMinWidth(900);
        this.primaryStage.setMinHeight(600);

        showWelcomeScreen();

        primaryStage.show();
    }

    public void showLoginScreen() {

        LoginController loginController = new LoginController();
        loginController.setMainApp(this);

        Scene scene = new Scene(loginController.getView(), 900, 600);

        // Load CSS correctly from resources/styles/wallet.css
        scene.getStylesheets().add(
                Objects.requireNonNull(
                        getClass().getResource("/styles/wallet.css")
                ).toExternalForm()
        );

        primaryStage.setScene(scene);
    }

    public void showWelcomeScreen() {
        WelcomeController welcomeController = new WelcomeController();
        welcomeController.setMainApp(this);

        Scene scene = new Scene(welcomeController.getView(), 900, 600);
        scene.getStylesheets().add(
                Objects.requireNonNull(
                        getClass().getResource("/styles/wallet.css")
                ).toExternalForm()
        );

        primaryStage.setScene(scene);
    }

    public void showMainApp() {
        primaryStage.setTitle(
                "IgireWallet - Dashboard - "
                        + SessionManager.getInstance().getCustomerName()
        );
    }

    public Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}