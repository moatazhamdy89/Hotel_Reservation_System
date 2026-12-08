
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

    @FXML
    private void openDashboard() {
        loadPage("admin/dashboard", dashboardButton);
    }

    @FXML
    private void openRooms() {
        loadPage("shared/rooms", roomsButton);
    }

    @FXML
    private void openReservations() {
        loadPage("shared/reservations", reservationsButton);
    }

    @FXML
    private void openEvents() {
        loadPage("admin/event-bookings", eventsButton);
    }

    @FXML
    private void openInvoices() {
        loadPage("shared/invoices", invoicesButton);
    }

    @FXML
    private void openServices() {
        loadPage("admin/services", servicesButton);
    }

    @FXML
    private void openUsers() {
        loadPage("admin/users", usersButton);
    }

    @FXML
    private void openStaffRegistration() {
        loadPage("admin/register-admin", staffButton);
    }

    @FXML
    private void openReviews() {
        loadPage("admin/reviews", reviewsButton);
    }

    @FXML
    private void openProfile() {
        loadPage("admin/profile", profileButton);
    }

    private void loadPage(String path, Button selectedButton) {
        try {
            URL location = getClass().getResource("/fxml/" + path + ".fxml");
            Parent page;

            if (location == null) {
                Label placeholder = new Label(selectedButton.getText() + " - Coming Soon");
                placeholder.getStyleClass().add("admin-placeholder");
                page = placeholder;
            } else {
                FXMLLoader loader = new FXMLLoader(location);
                page = loader.load();
                Object c = loader.getController();

                if (c instanceof DashboardController)
                    ((DashboardController) c).setAdmin(currentAdmin);
                else if (c instanceof RoomsController)
                    ((RoomsController) c).setAdmin(currentAdmin);
                else if (c instanceof ReservationsController)
                    ((ReservationsController) c).setUser(currentAdmin);
                else if (c instanceof InvoicesController)
                    ((InvoicesController) c).setUser(currentAdmin);
                else if (c instanceof RegisterAdminController)
                    ((RegisterAdminController) c).setCurrentAdmin(currentAdmin);
                else if (c instanceof UsersController)
                    ((UsersController) c).setAdmin(currentAdmin);
                else if (c instanceof EventBookingsController)
                    ((EventBookingsController) c).setAdmin(currentAdmin);
                else if (c instanceof MyProfileController)
                    ((MyProfileController) c).setAdmin(currentAdmin);
            }

            contentArea.getChildren().setAll(page);
            setActiveButton(selectedButton);

        } catch (ClassCastException e) {
            e.printStackTrace();

            CustomAlert.error(
                    contentArea.getScene() == null
                            ? null : contentArea.getScene().getWindow(),
                    "Page Error",
                    "Invalid page type.");

        } catch (IOException e) {
            e.printStackTrace();

            CustomAlert.error(
                    contentArea.getScene() == null
                            ? null : contentArea.getScene().getWindow(),
                    "Page Error",
                    "Could not load page.");
        }
    }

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
            if (button == null) continue;

            boolean active = button == selectedButton;

            SidebarHelper.setStyle(button, active,
                    "admin-nav-button", "admin-nav-active");

            String iconName = active ? activeIcons[i] : normalIcons[i];
            String iconPath = "/images/icons/sidebar-icons/" + iconName;

            if (getClass().getResource(iconPath) == null)
                iconPath = "/images/icons/" + iconName;

            if (getClass().getResource(iconPath) == null)
                System.err.println("Icon not found: " + iconPath);

            SidebarHelper.setIcon(button, iconPath);
        }
    }

    @FXML
    private void logout() {
        if (sceneManager == null) return;

        if (CustomAlert.confirm(
                contentArea.getScene().getWindow(),
                "Confirm Logout",
                "Are you sure you want to log out of your account?",
                "Logout")) {

            if (currentAdmin != null) currentAdmin.logout();

            sceneManager.logout();
            currentAdmin = null;
        }
    }
}
