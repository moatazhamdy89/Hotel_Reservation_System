package gui.utils;

import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.net.URL;

public class SidebarHelper {

    public static void setStyle(Button button, boolean active,
                                String normalStyle, String activeStyle) {

        button.getStyleClass().removeAll(normalStyle, activeStyle);
        button.getStyleClass().add(active ? activeStyle : normalStyle);
    }

    public static void setIcon(Button button, String path) {

        URL url = SidebarHelper.class.getResource(path);

        if (url == null) {
            button.setGraphic(null);
            return;
        }

        ImageView icon = new ImageView(new Image(url.toExternalForm()));

        icon.setFitWidth(22);
        icon.setFitHeight(22);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);

        button.setGraphic(icon);
    }

    public static void updateIcon(Button button, String path) {

        URL url = SidebarHelper.class.getResource(path);

        if (url != null && button.getGraphic() instanceof ImageView) {
            ImageView icon = (ImageView) button.getGraphic();
            icon.setImage(new Image(url.toExternalForm()));
        }
    }
}