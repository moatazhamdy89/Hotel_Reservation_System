package gui.controller.receptionist;

import com.hotel.model.Receptionist;
import gui.controller.shared.ReservationsController;
import gui.controller.shared.InvoicesController;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;
import gui.utils.SidebarHelper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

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

    // ==================== INITIALIZATION ====================

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void setReceptionist(Receptionist receptionist) {
        this.currentReceptionist = receptionist;
        openReservations();
    }

    // ==================== NAVIGATION ====================

    @FXML
    private void openReservations() {
        loadPage("/fxml/shared/reservations.fxml", reservationsButton);
    }

    @FXML
    private void openCheckInOut() {
        loadPage("/fxml/receptionist/check-in-out.fxml", checkInOutButton);
    }

    @FXML
    private void openInvoices() {
        loadPage("/fxml/shared/invoices.fxml", invoicesButton);
    }

    @FXML
    private void openGuests() {
        loadPage("/fxml/receptionist/guests.fxml", guestsButton);
    }

    @FXML
    private void openRooms() {
        loadPage("/fxml/shared/rooms.fxml", roomsButton);
    }

    @FXML
    private void openProfile() {
        loadPage("/fxml/receptionist/profile.fxml", profileButton);
    }

    // ==================== LOAD PAGE ====================

    private void loadPage(String path, Button selectedButton) {
        try {
            if (currentReceptionist != null && currentReceptionist.isLoggedIn()) {
                currentReceptionist.autoCheckOut();
            }
            URL location = getClass().getResource(path);

            if (location == null) {
                throw new IOException("FXML file not found: " + path);
            }

            FXMLLoader loader = new FXMLLoader(location);
            Parent page = loader.load();
            Object controller = loader.getController();

            if (controller instanceof ReservationsController) {
                ((ReservationsController) controller).setUser(currentReceptionist);

            } else if (controller instanceof CheckInOutController) {
                ((CheckInOutController) controller).setReceptionist(currentReceptionist);

            } else if (controller instanceof ProfileController) {
                ((ProfileController) controller).setReceptionist(currentReceptionist);

            } else if (controller instanceof InvoicesController) {
                ((InvoicesController) controller).setUser(currentReceptionist);
            }

            contentArea.getChildren().setAll(page);
            setActiveButton(selectedButton);

        } catch (ClassCastException e) {
            e.printStackTrace();

            CustomAlert.error(
                    contentArea.getScene() == null
                            ? null : contentArea.getScene().getWindow(),
                    "Page Error",
                    "Invalid page type."
            );

        } catch (Exception e) {
            e.printStackTrace();

            CustomAlert.error(
                    contentArea.getScene() == null
                            ? null : contentArea.getScene().getWindow(),
                    "Page Error",
                    "Could not load page."
            );
        }
    }

    // ==================== SIDEBAR ====================

    private void setActiveButton(Button selectedButton) {

        Button[] buttons = {
                reservationsButton, checkInOutButton,
                invoicesButton, guestsButton,
                roomsButton, profileButton
        };

        String[] normalIcons = {
                "reservations.png", "check-in-out.png",
                "invoice1.png", "guests.png",
                "room1.png", "my-profile.png"
        };

        String[] activeIcons = {
                "reservations-active.png", "check-in-out-active.png",
                "invoices-active.png", "guests-active.png",
                "rooms-active.png", "my-profile-active.png"
        };

        for (int i = 0; i < buttons.length; i++) {

            boolean active = buttons[i] == selectedButton;

            SidebarHelper.setStyle(
                    buttons[i], active,
                    "guest-nav-button", "receptionist-nav-active"
            );

            String iconName = active ? activeIcons[i] : normalIcons[i];
            String iconPath = "/images/icons/" + iconName;

            SidebarHelper.setIcon(buttons[i], iconPath);

            if (getClass().getResource(iconPath) == null) {
                System.err.println("Icon not found: " + iconPath);
            }
        }
    }

    // ==================== LOGOUT ====================

    @FXML
    private void logout() {

        if (sceneManager == null) {
            return;
        }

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