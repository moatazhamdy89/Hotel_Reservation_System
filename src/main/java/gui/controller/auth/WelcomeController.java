package gui.controller.auth;

import gui.navigation.SceneManager;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.image.ImageView;

public class WelcomeController {

    @FXML private BorderPane root;
    @FXML private StackPane header, contentContainer;
    @FXML private VBox leftContent;
    @FXML private ImageView logoView;
    @FXML private Label welcome, hotelName, description;

    private SceneManager sceneManager;

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    @FXML
    private void initialize() {
        root.widthProperty().addListener((obs, oldValue, newValue) -> {
            double width = newValue.doubleValue();
            double padding = Math.min(70, Math.max(18, width * 0.05));

            logoView.setFitWidth(Math.min(350, Math.max(130, width * 0.23)));

            header.setPadding(new Insets(12, padding, 12, padding));
            contentContainer.setPadding(new Insets(25, padding, 30, padding));

            welcome.setStyle("-fx-font-size: " + Math.min(50, Math.max(27, width * 0.039)) + "px;");
            hotelName.setStyle("-fx-font-size: " + Math.min(60, Math.max(34, width * 0.047)) + "px;");
            description.setStyle("-fx-font-size: " + Math.min(19, Math.max(14, width * 0.015)) + "px;");

            leftContent.setSpacing(width < 850 ? 12 : 18);
        });
    }

    @FXML
    private void openLogin() {
        sceneManager.switchToFXML("/fxml/auth/login.fxml");
    }

    @FXML
    private void openRegister() {
        sceneManager.switchToFXML("/fxml/auth/register.fxml");
    }
}