package gui.controller.receptionist;

import com.hotel.model.Receptionist;
import gui.navigation.SceneManager;
import gui.util.HotelAlert;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import java.io.IOException;
import java.net.URL;
import gui.utils.CustomAlert;

public class ReceptionistMainController {
    private SceneManager sceneManager;
    private Receptionist currentReceptionist;

    @FXML private StackPane contentArea;
    @FXML private Button reservationsButton;
    @FXML private Button checkInOutButton;
    @FXML private Button invoicesButton;
    @FXML private Button guestsButton;
    @FXML private Button roomsButton;
    @FXML private Button profileButton;

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void setReceptionist(Receptionist receptionist) {
        currentReceptionist = receptionist;
        openReservations();
    }

    @FXML private void openReservations() {
        loadPage("/fxml/receptionist/reservations.fxml", reservationsButton);
    }

    @FXML private void openCheckInOut() {
        loadPage("/fxml/receptionist/check-in-out.fxml", checkInOutButton);
    }

    @FXML private void openInvoices() {
        loadPage("/fxml/receptionist/invoices.fxml", invoicesButton);
    }

    @FXML private void openGuests() {
        loadPage("/fxml/receptionist/guests.fxml", guestsButton);
    }

    @FXML private void openRooms() {
        loadPage("/fxml/receptionist/rooms.fxml", roomsButton);
    }

    @FXML private void openProfile() {
        loadPage("/fxml/receptionist/profile.fxml", profileButton);
    }

    private void loadPage(String path, Button selectedButton) {
        try {
            URL location = getClass().getResource(path);
            if (location == null) throw new IOException("FXML file not found: " + path);
            FXMLLoader loader = new FXMLLoader(location);
            Parent page = loader.load();
            Object controller = loader.getController();
            if (controller instanceof ReservationsController reservationsController) {
                reservationsController.setReceptionist(currentReceptionist);
            }
            if (controller instanceof CheckInOutController checkInOutController) {
                checkInOutController.setReceptionist(currentReceptionist);
            }
            if (controller instanceof ProfileController profileController) {
                profileController.setReceptionist(currentReceptionist);
            }
            contentArea.getChildren().setAll(page);
            setActiveButton(selectedButton);
        } catch (IOException e) {
            HotelAlert.error("Page Error", "Could not load page.");
        }
    }

    private void setActiveButton(Button selectedButton) {
        for (Button button : new Button[] { reservationsButton, checkInOutButton,
                invoicesButton, guestsButton, roomsButton, profileButton }) {
            button.getStyleClass().removeAll("receptionist-nav-active", "guest-nav-button");
            button.getStyleClass().add(button == selectedButton
                    ? "receptionist-nav-active" : "guest-nav-button");
        }
    }

    @FXML
    private void logout() {

        if (sceneManager == null) return;

        boolean confirmed = CustomAlert.confirm(
                contentArea.getScene().getWindow(),
                "Confirm Logout",
                "Are you sure you want to log out of your account?",
                "Logout"
        );

        if (confirmed) {

            if (currentReceptionist != null) {
                currentReceptionist.logout();
            }

            sceneManager.logout();
            currentReceptionist = null;
        }
    }
}
