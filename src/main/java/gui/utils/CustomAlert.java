
package gui.utils;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

public final class CustomAlert {

    private CustomAlert() {
    }

    public static void success(
            Window owner,
            String title,
            String message,
            String buttonText) {

        show(owner, title, message,
                buttonText, "✓", "success-icon" , false);
    }

    public static void error(
            Window owner,
            String title,
            String message) {

        show(owner, title, message,
                "OK", "✕", "error-icon" , false);
    }

    public static void warning(
            Window owner,
            String title,
            String message) {

        show(owner, title, message,
                "OK", "!", "warning-icon" , false);
    }

    public static void information(
            Window owner,
            String title,
            String message) {

        show(owner, title, message,
                "OK", "i", "information-icon" , false);
    }

    public static boolean confirm(Window owner, String title,
                                  String message, String buttonText) {

        return show(owner, title, message,
                buttonText, "?", "warning-icon", true);
    }
    private static boolean show(
            Window owner,
            String title,
            String message,
            String buttonText,
            String symbol,
            String iconStyle,
            boolean confirmation) {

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

        if (confirmation) {
            Button cancelButton = new Button("Cancel");

            cancelButton.getStyleClass().add("alert-cancel-button");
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

        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);

        scene.getStylesheets().add(
                CustomAlert.class.getResource(
                        "/css/custom-alert.css"
                ).toExternalForm()
        );

        stage.setScene(scene);
        stage.setResizable(false);

        stage.sizeToScene();
        stage.centerOnScreen();

        stage.showAndWait();
        return confirmed[0];
    }
}
