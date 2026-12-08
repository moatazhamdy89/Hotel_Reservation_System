package gui.navigation;

import com.hotel.model.Guest;
import com.hotel.model.Receptionist;
import com.hotel.model.Admin;

import gui.controller.auth.WelcomeController;
import gui.controller.auth.LoginController;
import gui.controller.auth.RegisterController;
import gui.controller.guest.GuestMainController;
import gui.controller.receptionist.ReceptionistMainController;
import gui.controller.admin.AdminMainController;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Screen;
import javafx.geometry.Rectangle2D;

import java.io.IOException;
import java.net.URL;

public class SceneManager {

    private final Stage stage;

    private Guest currentGuest;
    private Receptionist currentReceptionist;
    private Admin currentAdmin;

    public SceneManager(Stage stage) {
        this.stage = stage;
    }

    public Guest getCurrentGuest() {
        return currentGuest;
    }

    public void openGuestHome(Guest guest) {
        currentGuest = guest;
        currentReceptionist = null;
        currentAdmin = null;

        switchToFXML("/fxml/guest/guest-main.fxml");
    }

    public Receptionist getCurrentReceptionist() {
        return currentReceptionist;
    }

    public void openReceptionistHome(Receptionist receptionist) {
        currentReceptionist = receptionist;
        currentGuest = null;
        currentAdmin = null;

        switchToFXML("/fxml/receptionist/receptionist-main.fxml");
    }

    public Admin getCurrentAdmin() {
        return currentAdmin;
    }

    public void openAdminHome(Admin admin) {
        currentAdmin = admin;
        currentGuest = null;
        currentReceptionist = null;

        switchToFXML("/fxml/admin/admin-main.fxml");
    }

    public void logout() {
        currentGuest = null;
        currentReceptionist = null;
        currentAdmin = null;

        switchToFXML("/fxml/auth/login.fxml");
    }

    public void switchScene(Parent root) {
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();

        Scene scene = new Scene(root,
                screen.getWidth(), screen.getHeight());

        scene.getStylesheets().add(
                getClass().getResource("/css/style.css").toExternalForm()
        );

        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    public void switchToFXML(String fxmlPath) {
        try {
            URL location = getClass().getResource(fxmlPath);

            if (location == null)
                throw new IOException("FXML file not found: " + fxmlPath);

            FXMLLoader loader = new FXMLLoader(location);
            Parent root = loader.load();

            Object controller = loader.getController();

            if (controller instanceof WelcomeController) {
                ((WelcomeController) controller).setSceneManager(this);

            } else if (controller instanceof LoginController) {
                ((LoginController) controller).setSceneManager(this);

            } else if (controller instanceof RegisterController) {
                ((RegisterController) controller).setSceneManager(this);

            } else if (controller instanceof GuestMainController) {
                GuestMainController guestController =
                        (GuestMainController) controller;

                guestController.setSceneManager(this);
                guestController.setGuest(currentGuest);

            } else if (controller instanceof ReceptionistMainController) {
                ReceptionistMainController receptionistController =
                        (ReceptionistMainController) controller;

                receptionistController.setSceneManager(this);
                receptionistController.setReceptionist(currentReceptionist);

            } else if (controller instanceof AdminMainController) {
                AdminMainController adminController =
                        (AdminMainController) controller;

                adminController.setSceneManager(this);
                adminController.setAdmin(currentAdmin);
            }

            switchScene(root);

        } catch (ClassCastException e) {
            throw new RuntimeException(
                    "Invalid object type in FXML: " + fxmlPath, e);

        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to load FXML: " + fxmlPath, e);
        }
    }
}