package org.igirewallet.phaseonecapstoneproject.lab3;

import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import java.util.Objects;

public class WelcomeController {

    private MainApplication mainApp;

    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }

    public BorderPane getView() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("welcome-root");

        VBox content = new VBox(30);
        content.setAlignment(Pos.CENTER);

        ImageView logoView = new ImageView();
        try {
            Image logo = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/logo.png")));
            logoView.setImage(logo);
            logoView.setFitWidth(150);
            logoView.setPreserveRatio(true);
            logoView.getStyleClass().add("welcome-logo");
        } catch (Exception e) {
            System.err.println("Could not load logo: " + e.getMessage());
        }

        Label title = new Label("IgireWallet");
        title.getStyleClass().add("welcome-title");

        Label subtitle = new Label("Secure Digital Payment Gateway");
        subtitle.getStyleClass().add("welcome-subtitle");

        Button getStartedBtn = new Button("Get Started");
        getStartedBtn.getStyleClass().addAll("btn-primary", "btn-welcome");
        getStartedBtn.setOnAction(e -> mainApp.showLoginScreen());

        content.getChildren().addAll(logoView, title, subtitle, getStartedBtn);

        // Add a smooth fade-in transition
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(1.5), content);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        root.setCenter(content);

        return root;
    }
}
