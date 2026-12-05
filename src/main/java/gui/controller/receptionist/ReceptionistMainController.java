package gui.controller.receptionist;

import com.hotel.model.Receptionist;

import gui.controller.shared.ReservationsController;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;
import gui.controller.shared.InvoicesController;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class ReceptionistMainController {

    private SceneManager sceneManager;

    private Receptionist currentReceptionist;

    @FXML private StackPane contentArea;

    // ==================== SIDEBAR BUTTONS ====================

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

    // ==================== SHARED RESERVATIONS ====================

    @FXML
    private void openReservations() {

        loadPage(
                "/fxml/shared/reservations.fxml",
                reservationsButton
        );
    }

    // ==================== CHECK-IN / CHECK-OUT ====================

    @FXML
    private void openCheckInOut() {

        loadPage(
                "/fxml/receptionist/check-in-out.fxml",
                checkInOutButton
        );
    }

    // ==================== INVOICES ====================

    @FXML
    private void openInvoices() {

        loadPage("/fxml/shared/invoices.fxml", invoicesButton);
    }

    // ==================== GUESTS ====================

    @FXML
    private void openGuests() {

        loadPage(
                "/fxml/receptionist/guests.fxml",
                guestsButton
        );
    }

    // ==================== SHARED ROOMS ====================

    @FXML
    private void openRooms() {

        loadPage(
                "/fxml/shared/rooms.fxml",
                roomsButton
        );
    }

    // ==================== MY PROFILE ====================

    @FXML
    private void openProfile() {

        loadPage(
                "/fxml/receptionist/profile.fxml",
                profileButton
        );
    }

    // ==================== LOAD PAGE ====================

    private void loadPage(
            String path,
            Button selectedButton) {

        try {

            URL location = getClass().getResource(path);

            if (location == null) {

                throw new IOException(
                        "FXML file not found: " + path
                );
            }

            FXMLLoader loader =
                    new FXMLLoader(location);

            Parent page = loader.load();

            Object controller = loader.getController();

            // Shared Reservations

            if (controller instanceof ReservationsController reservationsController) {

                reservationsController.setUser(
                        currentReceptionist
                );

                // Check-in / Check-out

            } else if (controller instanceof CheckInOutController checkInOutController) {

                checkInOutController.setReceptionist(
                        currentReceptionist
                );

                // Receptionist Profile

            } else if (controller instanceof ProfileController profileController) {

                profileController.setReceptionist(
                        currentReceptionist
                );
            }
            else if (controller instanceof InvoicesController) {

                ((InvoicesController) controller).setUser(currentReceptionist);
            }

            contentArea.getChildren().setAll(page);

            setActiveButton(selectedButton);

        } catch (IOException e) {

            e.printStackTrace();

            CustomAlert.error(
                    contentArea.getScene() == null
                            ? null
                            : contentArea.getScene().getWindow(),
                    "Page Error",
                    "Could not load page."
            );
        }
    }

    // ==================== ACTIVE SIDEBAR BUTTON ====================

    private void setActiveButton(Button selectedButton) {

        Button[] buttons = {

                reservationsButton,
                checkInOutButton,
                invoicesButton,
                guestsButton,
                roomsButton,
                profileButton
        };

        String[] normalIcons = {

                "reservations.png",
                "check-in-out.png",
                "invoice1.png",
                "guests.png",
                "room1.png",
                "my-profile.png"
        };

        String[] activeIcons = {

                "reservations-active.png",
                "check-in-out-active.png",
                "invoices-active.png",
                "guests-active.png",
                "rooms-active.png",
                "my-profile-active.png"
        };

        for (int i = 0; i < buttons.length; i++) {

            Button button = buttons[i];

            button.getStyleClass().removeAll(
                    "receptionist-nav-active",
                    "guest-nav-button"
            );

            boolean active = button == selectedButton;

            if (active) {

                button.getStyleClass().add(
                        "receptionist-nav-active"
                );

            } else {

                button.getStyleClass().add(
                        "guest-nav-button"
                );
            }

            String iconName;

            if (active) {

                iconName = activeIcons[i];

            } else {

                iconName = normalIcons[i];
            }

            String iconPath =
                    "/images/icons/" + iconName;

            URL iconURL =
                    getClass().getResource(iconPath);

            if (iconURL != null) {

                Image image = new Image(
                        iconURL.toExternalForm()
                );

                ImageView imageView =
                        new ImageView(image);

                imageView.setFitWidth(22);
                imageView.setFitHeight(22);

                imageView.setPreserveRatio(true);
                imageView.setSmooth(true);

                button.setGraphic(imageView);

            } else {

                button.setGraphic(null);

                System.err.println(
                        "Icon not found: " + iconPath
                );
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