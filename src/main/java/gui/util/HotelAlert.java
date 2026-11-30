
package gui.util;

import javafx.scene.control.*;
import javafx.stage.StageStyle;

public class HotelAlert {

    private static Alert createAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.initStyle(StageStyle.UNDECORATED);

        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);

        DialogPane pane = alert.getDialogPane();

        pane.getStylesheets().add(
                HotelAlert.class.getResource(
                        "/css/receptionist.css"
                ).toExternalForm()
        );

        pane.getStyleClass().add("hotel-alert");

        pane.setPrefWidth(420);

        return alert;
    }

    public static void error(String title, String message) {

        Alert alert = createAlert(
                Alert.AlertType.ERROR,
                title,
                message
        );

        alert.showAndWait();
    }

    public static void success(String title, String message) {

        Alert alert = createAlert(
                Alert.AlertType.INFORMATION,
                title,
                message
        );

        alert.showAndWait();
    }

    public static boolean confirm(String title, String message) {

        Alert alert = createAlert(
                Alert.AlertType.CONFIRMATION,
                title,
                message
        );

        return alert.showAndWait()
                .orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
}
