
package gui.util;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

public final class HotelAlert {

    private HotelAlert() {
    }

    public static void success(String title, String message) {

        show(title, message,
                "OK", "✓", "success-icon", false);
    }

    public static void error(String title, String message) {

        show(title, message,
                "OK", "✕", "error-icon", false);
    }

    public static void warning(String title, String message) {

        show(title, message,
                "OK", "!", "warning-icon", false);
    }

    public static void information(String title, String message) {

        show(title, message,
                "OK", "i", "information-icon", false);
    }

    public static boolean confirm(String title, String message) {

        return show(title, message,
                "Confirm", "?", "warning-icon", true);
    }

    public static boolean logoutConfirm() {

        return show(
                "Confirm Logout",
                "Are you sure you want to log out of your account?",
                "Logout",
                "?",
                "warning-icon",
                true
        );
    }

    private static boolean show(
            String title,
            String message,
            String buttonText,
            String symbol,
            String iconStyle,
            boolean confirmation) {

        // Find current window

        Window owner = null;

        for (Window window : Window.getWindows()) {
            if (window.isFocused()) {
                owner = window;
                break;
            }
        }

        Stage stage = new Stage();

        stage.initStyle(StageStyle.TRANSPARENT);

        if (owner != null) {
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
        } else {
            stage.initModality(Modality.APPLICATION_MODAL);
        }

        // HOTEL LOGO

        Label crown = new Label("♛");
        crown.getStyleClass().add("alert-crown");

        Label hotelName = new Label("Elite Hotel");
        hotelName.getStyleClass().add("alert-hotel-name");

        VBox logo = new VBox(2, crown, hotelName);
        logo.setAlignment(Pos.CENTER);

        // GOLD SEPARATOR

        Region separator = new Region();

        separator.getStyleClass().add("alert-separator");
        separator.setMaxWidth(Double.MAX_VALUE);

        // STATUS ICON

        Label icon = new Label(symbol);
        icon.getStyleClass().add("alert-icon");

        StackPane iconContainer = new StackPane(icon);

        iconContainer.setMinSize(76, 76);
        iconContainer.setPrefSize(76, 76);
        iconContainer.setMaxSize(76, 76);

        iconContainer.getStyleClass().addAll(
                "alert-icon-container",
                iconStyle
        );

        // TITLE

        Label titleLabel = new Label(title);

        titleLabel.setWrapText(true);
        titleLabel.getStyleClass().add("alert-title");

        // MESSAGE

        Label messageLabel = new Label(message);

        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(340);

        messageLabel.getStyleClass().add("alert-message");

        // ACTION BUTTON

        Button actionButton = new Button(buttonText);

        actionButton.getStyleClass().add("alert-button");

        actionButton.setMaxWidth(Double.MAX_VALUE);
        actionButton.setPrefHeight(45);
        actionButton.setDefaultButton(true);

        boolean[] confirmed = {false};

        actionButton.setOnAction(event -> {
            confirmed[0] = true;
            stage.close();
        });

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);

        // CANCEL BUTTON

        if (confirmation) {

            Button cancelButton = new Button("Cancel");

            cancelButton.getStyleClass().add(
                    "alert-cancel-button"
            );

            cancelButton.setPrefHeight(45);
            cancelButton.setMaxWidth(Double.MAX_VALUE);
            cancelButton.setCancelButton(true);

            cancelButton.setOnAction(event -> stage.close());

            HBox.setHgrow(cancelButton, Priority.ALWAYS);

            buttons.getChildren().add(cancelButton);
        }

        HBox.setHgrow(actionButton, Priority.ALWAYS);

        buttons.getChildren().add(actionButton);

        // FOOTER

        Label footer = new Label(
                "Exceptional stays. Unforgettable experiences."
        );

        footer.getStyleClass().add("alert-footer");

        // MAIN LAYOUT

        VBox content = new VBox(
                18,
                logo,
                separator,
                iconContainer,
                titleLabel,
                messageLabel,
                buttons,
                footer
        );

        content.setAlignment(Pos.CENTER);
        content.setPrefWidth(430);

        content.getStyleClass().add("custom-alert");

        StackPane root = new StackPane(content);

        root.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-padding: 15;"
        );

        Scene scene = new Scene(root);

        scene.setFill(Color.TRANSPARENT);

        scene.getStylesheets().add(
                HotelAlert.class.getResource(
                        "/css/custom-alert.css"
                ).toExternalForm()
        );

        stage.setScene(scene);
        stage.setResizable(false);

        stage.sizeToScene();

        // CENTER POPUP

        Window finalOwner = owner;

        stage.setOnShown(event -> {

            if (finalOwner != null) {

                stage.setX(
                        finalOwner.getX()
                                + (finalOwner.getWidth()
                                - stage.getWidth()) / 2
                );

                stage.setY(
                        finalOwner.getY()
                                + (finalOwner.getHeight()
                                - stage.getHeight()) / 2
                );

            } else {
                stage.centerOnScreen();
            }
        });

        stage.showAndWait();

        return confirmed[0];
    }
}
