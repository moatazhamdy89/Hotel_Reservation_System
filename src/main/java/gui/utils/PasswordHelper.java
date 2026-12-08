package gui.utils;

import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

public class PasswordHelper {

    public static void setup(PasswordField hidden, TextField visible) {
        visible.setText(hidden.getText());
        hidden.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.equals(visible.getText())) visible.setText(newValue);
        });
        visible.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.equals(hidden.getText())) hidden.setText(newValue);
        });

        visible.setVisible(false);
        visible.setManaged(false);

        hidden.setVisible(true);
        hidden.setManaged(true);
    }

    public static void toggle(PasswordField hidden,
                              TextField visible, ImageView icon) {

        boolean show = !visible.isVisible();

        TextField oldField = show ? hidden : visible;
        int position = oldField.getCaretPosition();

        visible.setVisible(show);
        visible.setManaged(show);

        hidden.setVisible(!show);
        hidden.setManaged(!show);

        String path = show ? "/images/eye.png" : "/images/eye-off.png";

        if (PasswordHelper.class.getResource(path) != null) {
            icon.setImage(new Image(
                    PasswordHelper.class.getResource(path).toExternalForm()));
        }

        TextField active = show ? visible : hidden;
        active.requestFocus();
        active.positionCaret(position);
    }
}