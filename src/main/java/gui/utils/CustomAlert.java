
package gui.utils;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.*;
import javafx.stage.*;

public final class CustomAlert {

    private CustomAlert() {
    }

    public static void success(Window owner, String title,
                               String message, String buttonText) {

        show(owner, title, message,
                buttonText, "✓", "success-icon", false);
    }

    public static void error(Window owner, String title,
                             String message) {

        show(owner, title, message,
                "OK", "✕", "error-icon", false);
    }

    public static void warning(Window owner, String title,
                               String message) {

        show(owner, title, message,
                "OK", "!", "warning-icon", false);
    }

    public static void information(Window owner, String title,
                                   String message) {

        show(owner, title, message,
                "OK", "i", "information-icon", false);
    }

    public static boolean confirm(Window owner, String title,
                                  String message, String buttonText) {

        return show(owner, title, message,
                buttonText, "?", "warning-icon", true);
    }

    // Input Alert

    public static String input(Window owner, String title,
                               String message, String buttonText) {

        TextArea input = new TextArea();

        input.setPromptText("Enter cancellation reason...");
        input.setWrapText(true);
        input.setPrefRowCount(3);
        input.setMaxWidth(340);

        input.getStyleClass().add("alert-input");

        input.setTextFormatter(new TextFormatter<String>(
                change -> change.getControlNewText().length() <= 255
                        ? change : null
        ));

        boolean confirmed = show(
                owner, title, message, buttonText,
                "!", "warning-icon", true, input
        );

        return confirmed ? input.getText().trim() : null;
    }

    // Normal Alerts

    private static boolean show(
            Window owner,
            String title,
            String message,
            String buttonText,
            String symbol,
            String iconStyle,
            boolean confirmation) {

        return show(owner, title, message, buttonText,
                symbol, iconStyle, confirmation, null);
    }

    // Main Alert

    private static boolean show(
            Window owner,
            String title,
            String message,
            String buttonText,
            String symbol,
            String iconStyle,
            boolean confirmation,
            TextArea input) {

        Stage stage = new Stage();

        stage.initStyle(StageStyle.TRANSPARENT);

        if (owner != null) {
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
        } else {
            stage.initModality(Modality.APPLICATION_MODAL);
        }

        // Hotel Logo

        Label crown = new Label("♛");
        crown.getStyleClass().add("alert-crown");

        Label hotelName = new Label("Elite Hotel");
        hotelName.getStyleClass().add("alert-hotel-name");

        VBox logo = new VBox(2, crown, hotelName);
        logo.setAlignment(Pos.CENTER);

        // Separator

        Region separator = new Region();

        separator.getStyleClass().add("alert-separator");
        separator.setMaxWidth(Double.MAX_VALUE);

        // Status Icon

        Label icon = new Label(symbol);
        icon.getStyleClass().add("alert-icon");

        StackPane iconContainer = new StackPane(icon);

        iconContainer.setMinSize(76, 76);
        iconContainer.setPrefSize(76, 76);
        iconContainer.setMaxSize(76, 76);

        iconContainer.getStyleClass().addAll(
                "alert-icon-container", iconStyle
        );

        // Title and Message

        Label titleLabel = new Label(title);

        titleLabel.setWrapText(true);
        titleLabel.getStyleClass().add("alert-title");

        Label messageLabel = new Label(message);

        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(340);
        messageLabel.getStyleClass().add("alert-message");

        // Action Button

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

        // Buttons

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);

        if (confirmation) {

            Button cancelButton = new Button(
                    input == null ? "Cancel" : "Go Back"
            );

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

        // Footer

        Label footer = new Label(
                "Exceptional stays. Unforgettable experiences."
        );

        footer.getStyleClass().add("alert-footer");

        // Main Layout

        VBox content = new VBox(
                18,
                logo,
                separator,
                iconContainer,
                titleLabel,
                messageLabel
        );

        // Optional Input

        if (input != null) {

            actionButton.disableProperty().bind(
                    javafx.beans.binding.Bindings.createBooleanBinding(
                            () -> input.getText().trim().isEmpty(),
                            input.textProperty()
                    )
            );

            Label hint = new Label("Maximum 255 characters");
            hint.getStyleClass().add("alert-footer");

            content.getChildren().addAll(input, hint);
        }

        content.getChildren().addAll(buttons, footer);

        content.setAlignment(Pos.CENTER);
        content.setPrefWidth(430);
        content.getStyleClass().add("custom-alert");

        StackPane root = new StackPane(content);

        root.setStyle(
                "-fx-background-color: transparent;"
                        + "-fx-padding: 15;"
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
