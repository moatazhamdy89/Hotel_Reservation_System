package gui.controller.admin;

import com.hotel.model.Admin;

import gui.controller.shared.RoomsController;
import gui.controller.shared.ReservationsController;
import gui.controller.shared.InvoicesController;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class AdminMainController {

    private SceneManager sceneManager;

    private Admin currentAdmin;

    @FXML private StackPane contentArea;

    // ==================== SIDEBAR BUTTONS ====================

    @FXML private Button dashboardButton;
    @FXML private Button roomsButton;
    @FXML private Button reservationsButton;
    @FXML private Button eventsButton;
    @FXML private Button invoicesButton;
    @FXML private Button usersButton;
    @FXML private Button staffButton;
    @FXML private Button reviewsButton;
    @FXML private Button profileButton;


    // ==================== INITIALIZATION ====================

    public void setSceneManager(SceneManager sceneManager) {

        this.sceneManager = sceneManager;
    }

    public void setAdmin(Admin admin) {

        this.currentAdmin = admin;

        openDashboard();
    }


    // ==================== DASHBOARD ====================

    @FXML
    private void openDashboard() {

        loadPage(
                "/fxml/admin/dashboard.fxml",
                dashboardButton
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


    // ==================== SHARED RESERVATIONS ====================

    @FXML
    private void openReservations() {

        loadPage(
                "/fxml/shared/reservations.fxml",
                reservationsButton
        );
    }


    // ==================== EVENTS ====================

    @FXML
    private void openEvents() {

        loadPage(
                "/fxml/admin/event-bookings.fxml",
                eventsButton
        );
    }


    // ==================== INVOICES ====================

    @FXML
    private void openInvoices() {

        loadPage(
                "/fxml/shared/invoices.fxml",
                invoicesButton
        );
    }


    // ==================== USERS ====================

    @FXML
    private void openUsers() {

        loadPage(
                "/fxml/admin/users.fxml",
                usersButton
        );
    }


    // ==================== STAFF REGISTRATION ====================

    @FXML
    private void openStaffRegistration() {

        loadPage(
                "/fxml/admin/staff-registration.fxml",
                staffButton
        );
    }


    // ==================== HOTEL REVIEWS ====================

    @FXML
    private void openReviews() {

        loadPage(
                "/fxml/admin/reviews.fxml",
                reviewsButton
        );
    }


    // ==================== MY PROFILE ====================

    @FXML
    private void openProfile() {

        if (currentAdmin == null || !currentAdmin.isLoggedIn()) {
            return;
        }

        MyProfileGUI profile = new MyProfileGUI();

        contentArea.getChildren().setAll(
                profile.createPage(currentAdmin)
        );

        setActiveButton(profileButton);
    }


    // ==================== LOAD PAGE ====================

    private void loadPage(String path, Button selectedButton) {

        try {

            URL location = getClass().getResource(path);

            // Temporary placeholder for unfinished pages

            if (location == null) {

                Label placeholder = new Label(
                        selectedButton.getText() + " - Coming Soon"
                );

                placeholder.getStyleClass().add("admin-placeholder");

                contentArea.getChildren().setAll(placeholder);

                setActiveButton(selectedButton);

                return;
            }

            FXMLLoader loader = new FXMLLoader(location);

            Parent page = loader.load();

            Object controller = loader.getController();


            // Dashboard

            if (controller instanceof DashboardController dashboardController) {

                dashboardController.setAdmin(currentAdmin);

                // Shared Rooms

            } else if (controller instanceof RoomsController roomsController) {

                roomsController.setAdmin(currentAdmin);

                // Shared Reservations

            } else if (controller instanceof ReservationsController reservationsController) {

                reservationsController.setUser(currentAdmin);

                // Shared Invoices

            } else if (controller instanceof InvoicesController invoicesController) {

                invoicesController.setUser(currentAdmin);
            } else if (controller instanceof InvoicesController) {

                ((InvoicesController) controller)
                        .setUser(currentAdmin);

                // Users

            } else if (controller instanceof UsersController) {

                ((UsersController) controller)
                        .setAdmin(currentAdmin);

                // Event Bookings

            } else if (controller instanceof EventBookingsController) {

                ((EventBookingsController) controller)
                        .setAdmin(currentAdmin);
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
                dashboardButton,
                roomsButton,
                reservationsButton,
                eventsButton,
                invoicesButton,
                usersButton,
                staffButton,
                reviewsButton,
                profileButton
        };

        // Normal Icons

        String[] normalIcons = {
                "dashboard.png",
                "rooms1.png",
                "reservations.png",
                "events.png",
                "invoices1.png",
                "guests.png",
                "staff-registration.png",
                "reviews.png",
                "my-profile.png"
        };

        // Active Icons

        String[] activeIcons = {
                "dashboard-active.png",
                "rooms-active.png",
                "reservations-active.png",
                "events-active.png",
                "invoices-active.png",
                "guests-active.png",
                "staff-registration-active.png",
                "reviews-active.png",
                "my-profile-active.png"
        };

        for (int i = 0; i < buttons.length; i++) {

            Button button = buttons[i];

            button.getStyleClass().removeAll(
                    "admin-nav-active",
                    "admin-nav-button"
            );

            boolean active = button == selectedButton;

            // Change Button Style

            if (active) {

                button.getStyleClass().add(
                        "admin-nav-active"
                );

            } else {

                button.getStyleClass().add(
                        "admin-nav-button"
                );
            }

            // Select Icon

            String iconName;

            if (active) {

                iconName = activeIcons[i];

            } else {

                iconName = normalIcons[i];
            }

            // Load Icon

            String iconPath =
                    "/images/icons/sidebar-icons/" + iconName;

            URL iconURL = getClass().getResource(iconPath);

            // Check Old Icons Folder

            if (iconURL == null) {

                iconURL = getClass().getResource(
                        "/images/icons/" + iconName
                );
            }

            if (iconURL != null) {

                Image image = new Image(
                        iconURL.toExternalForm()
                );

                ImageView imageView = new ImageView(image);

                imageView.setFitWidth(22);
                imageView.setFitHeight(22);

                imageView.setPreserveRatio(true);
                imageView.setSmooth(true);

                button.setGraphic(imageView);

            } else {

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

            if (currentAdmin != null) {

                currentAdmin.logout();
            }

            sceneManager.logout();

            currentAdmin = null;
        }
    }
}