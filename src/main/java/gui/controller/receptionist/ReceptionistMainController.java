
package gui.controller.receptionist;

import com.hotel.model.Receptionist;
import gui.navigation.SceneManager;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class ReceptionistMainController {

    private SceneManager sceneManager;
    private Receptionist currentReceptionist;

    @FXML private StackPane contentArea;

    @FXML private Button dashboardButton;
    @FXML private Button reservationsButton;
    @FXML private Button checkInOutButton;
    @FXML private Button guestsButton;
    @FXML private Button roomsButton;
    @FXML private Button invoicesButton;

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void setReceptionist(Receptionist receptionist) {
        this.currentReceptionist = receptionist;
        openDashboard();
    }

    @FXML
    private void openDashboard() {
        loadPage("/fxml/receptionist/dashboard.fxml",
                dashboardButton);
    }

    @FXML
    private void openReservations() {
        loadPage("/fxml/receptionist/reservations.fxml",
                reservationsButton);
    }

    @FXML
    private void openCheckInOut() {
        loadPage("/fxml/receptionist/check-in-out.fxml",
                checkInOutButton);
    }

    @FXML
    private void openGuests() {
        loadPage("/fxml/receptionist/guests.fxml",
                guestsButton);
    }
    @FXML
    private void openRooms() {

        loadPage(
                "/fxml/receptionist/rooms.fxml",
                roomsButton
        );
    }
    @FXML
    private void openInvoices() {

        loadPage(
                "/fxml/receptionist/invoices.fxml",
                invoicesButton
        );
    }

    private void loadPage(String path, Button selectedButton) {

        try {

            URL location = getClass().getResource(path);

            if (location == null) {
                throw new IOException("FXML file not found: " + path);
            }

            FXMLLoader loader = new FXMLLoader(location);

            Parent page = loader.load();

            Object controller = loader.getController();

            if (controller instanceof ReceptionistDashboardController) {

                ReceptionistDashboardController dashboardController =
                        (ReceptionistDashboardController) controller;

                dashboardController.setReceptionist(currentReceptionist);
            }

            if (controller instanceof CheckInOutController) {

                CheckInOutController checkInOutController =
                        (CheckInOutController) controller;

                checkInOutController.setReceptionist(currentReceptionist);
            }

            contentArea.getChildren().setAll(page);

            setActiveButton(selectedButton);

        } catch (IOException e) {

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText("Could not load page.");
            alert.showAndWait();
        }
    }

    private void setActiveButton(Button selectedButton) {

        Button[] buttons = {
                dashboardButton,
                reservationsButton,
                checkInOutButton,
                invoicesButton,
                guestsButton,
                roomsButton
        };

        for (Button button : buttons) {

            button.getStyleClass().remove("receptionist-nav-active");
            button.getStyleClass().remove("guest-nav-button");

            if (button == selectedButton) {

                button.getStyleClass().add("receptionist-nav-active");

            } else {

                button.getStyleClass().add("guest-nav-button");
            }
        }
    }


    @FXML
    private void logout() {

        if (sceneManager != null) {

            if (currentReceptionist != null) {
                currentReceptionist.logout();
            }

            currentReceptionist = null;

            sceneManager.logout();
        }
    }
}
