package gui.controller.admin;

import com.hotel.model.Admin;

import gui.controller.shared.RoomsController;
import gui.controller.shared.ReservationsController;
import gui.controller.shared.InvoicesController;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;
import gui.utils.SidebarHelper;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class AdminMainController {

    private SceneManager sceneManager;
    private Admin currentAdmin;

    @FXML private StackPane contentArea;

    @FXML private Button dashboardButton, roomsButton,
            reservationsButton, eventsButton, invoicesButton,
            servicesButton, usersButton, staffButton,
            reviewsButton, profileButton;

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void setAdmin(Admin admin) {
        currentAdmin = admin;
        openDashboard();
    }

    // ==================== NAVIGATION ====================

    @FXML
    private void openDashboard() {
        loadPage("/fxml/admin/dashboard.fxml", dashboardButton);
    }

    @FXML
    private void openRooms() {
        loadPage("/fxml/shared/rooms.fxml", roomsButton);
    }

    @FXML
    private void openReservations() {
        loadPage("/fxml/shared/reservations.fxml", reservationsButton);
    }

    @FXML
    private void openEvents() {
        loadPage("/fxml/admin/event-bookings.fxml", eventsButton);
    }

    @FXML
    private void openInvoices() {
        loadPage("/fxml/shared/invoices.fxml", invoicesButton);
    }

    @FXML
    private void openServices() {
        loadPage("/fxml/admin/services.fxml", servicesButton);
    }

    @FXML
    private void openUsers() {
        loadPage("/fxml/admin/users.fxml", usersButton);
    }

    @FXML
    private void openStaffRegistration() {
        loadPage("/fxml/admin/register-admin.fxml", staffButton);
    }

    @FXML
    private void openReviews() {
        loadPage("/fxml/admin/reviews.fxml", reviewsButton);
    }

    @FXML
    private void openProfile() {
        loadPage("/fxml/admin/profile.fxml", profileButton);
    }

    // ==================== LOAD PAGE ====================

    private void loadPage(String path, Button selectedButton) {
        try {
            URL location = getClass().getResource(path);

            if (location == null) {
                Label placeholder = new Label(
                        selectedButton.getText() + " - Coming Soon");

                placeholder.getStyleClass().add("admin-placeholder");
                contentArea.getChildren().setAll(placeholder);
                setActiveButton(selectedButton);
                return;
            }

            FXMLLoader loader = new FXMLLoader(location);
            Parent page = loader.load();
            Object controller = loader.getController();

            if (controller instanceof DashboardController c) {
                c.setAdmin(currentAdmin);
            } else if (controller instanceof RoomsController c) {
                c.setAdmin(currentAdmin);
            } else if (controller instanceof ReservationsController c) {
                c.setUser(currentAdmin);
            } else if (controller instanceof InvoicesController c) {
                c.setUser(currentAdmin);
            } else if (controller instanceof RegisterAdminController c) {
                c.setCurrentAdmin(currentAdmin);
            } else if (controller instanceof UsersController c) {
                c.setAdmin(currentAdmin);
            } else if (controller instanceof EventBookingsController c) {
                c.setAdmin(currentAdmin);
            } else if (controller instanceof MyProfileController c) {
                c.setAdmin(currentAdmin);
            }

            contentArea.getChildren().setAll(page);
            setActiveButton(selectedButton);
        } catch (IOException e) {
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
                dashboardButton, roomsButton, reservationsButton,
                eventsButton, invoicesButton, servicesButton,
                usersButton, staffButton, reviewsButton, profileButton
        };

        String[] normalIcons = {
                "dashboard.png", "rooms1.png", "reservations.png",
                "events.png", "invoices1.png", "services.png",
                "guests.png", "staff-registration.png",
                "reviews.png", "my-profile.png"
        };

        String[] activeIcons = {
                "dashboard-active.png", "rooms-active.png",
                "reservations-active.png", "events-active.png",
                "invoices-active.png", "services-active.png",
                "guests-active.png", "staff-registration-active.png",
                "reviews-active.png", "my-profile-active.png"
        };

        for (int i = 0; i < buttons.length; i++) {
            Button button = buttons[i];

            if (button == null) {
                continue;
            }

            boolean active = button == selectedButton;

            SidebarHelper.setStyle(button, active,
                    "admin-nav-button", "admin-nav-active");

            String iconName = active ? activeIcons[i] : normalIcons[i];
            String iconPath = "/images/icons/sidebar-icons/" + iconName;

            if (getClass().getResource(iconPath) == null) {
                iconPath = "/images/icons/" + iconName;
            }

            if (getClass().getResource(iconPath) == null) {
                System.err.println("Icon not found: " + iconPath);
            }

            SidebarHelper.setIcon(button, iconPath);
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