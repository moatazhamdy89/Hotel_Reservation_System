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


    // ==================== GUEST ====================

    public Guest getCurrentGuest() {
        return currentGuest;
    }

    public void openGuestHome(Guest guest) {

        this.currentGuest = guest;
        this.currentReceptionist = null;
        this.currentAdmin = null;

        switchToFXML("/fxml/guest/guest-main.fxml");
    }


    // ==================== RECEPTIONIST ====================

    public Receptionist getCurrentReceptionist() {
        return currentReceptionist;
    }

    public void openReceptionistHome(Receptionist receptionist) {

        this.currentReceptionist = receptionist;
        this.currentGuest = null;
        this.currentAdmin = null;

        switchToFXML("/fxml/receptionist/receptionist-main.fxml");
    }


    // ==================== ADMIN ====================

    public Admin getCurrentAdmin() {
        return currentAdmin;
    }

    public void openAdminHome(Admin admin) {

        this.currentAdmin = admin;
        this.currentGuest = null;
        this.currentReceptionist = null;

        switchToFXML("/fxml/admin/admin-main.fxml");
    }


    // ==================== LOGOUT ====================

    public void logout() {

        currentGuest = null;
        currentReceptionist = null;
        currentAdmin = null;

        switchToFXML("/fxml/auth/login.fxml");
    }


    // ==================== SCENE ====================

    public void switchScene(Parent root) {

        Scene scene = new Scene(root, 1050, 650);

        scene.getStylesheets().add(
                getClass().getResource(
                        "/css/style.css"
                ).toExternalForm()
        );

        stage.setScene(scene);
        stage.show();
    }


    // ==================== FXML NAVIGATION ====================

    public void switchToFXML(String fxmlPath) {

        try {

            URL location = getClass().getResource(fxmlPath);

            if (location == null) {

                throw new IOException(
                        "FXML file not found: " + fxmlPath
                );
            }

            FXMLLoader loader = new FXMLLoader(location);

            Parent root = loader.load();

            Object controller = loader.getController();


            // Welcome Controller

            if (controller instanceof WelcomeController welcomeController) {

                welcomeController.setSceneManager(this);
            }


            // Login Controller

            if (controller instanceof LoginController loginController) {

                loginController.setSceneManager(this);
            }


            // Register Controller

            if (controller instanceof RegisterController registerController) {

                registerController.setSceneManager(this);
            }


            // Guest Main Controller

            if (controller instanceof GuestMainController guestController) {

                guestController.setSceneManager(this);
                guestController.setGuest(currentGuest);
            }


            // Receptionist Main Controller

            if (controller instanceof ReceptionistMainController receptionistController) {

                receptionistController.setSceneManager(this);
                receptionistController.setReceptionist(currentReceptionist);
            }


            // Admin Main Controller

            if (controller instanceof AdminMainController adminController) {

                adminController.setSceneManager(this);
                adminController.setAdmin(currentAdmin);
            }


            switchScene(root);

        } catch (IOException e) {

            throw new RuntimeException(
                    "Failed to load FXML: " + fxmlPath, e
            );
        }
    }
}