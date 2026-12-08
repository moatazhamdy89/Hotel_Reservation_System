package gui.controller.admin;

import com.hotel.manager.UserManager;
import com.hotel.manager.ReservationManager;
import com.hotel.manager.EventBookingManager;
import com.hotel.model.*;
        import gui.utils.CustomAlert;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

        import java.util.ArrayList;
import java.util.List;

public class UsersController {

    private final UserManager userManager = new UserManager();
    private final ReservationManager reservationManager = new ReservationManager();
    private final EventBookingManager eventBookingManager = new EventBookingManager();

    private List<User> allUsers = new ArrayList<>();
    private Admin currentAdmin;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilter;
    @FXML private TableView<User> usersTable;

    @FXML private TableColumn<User, String> idColumn, nameColumn,
            roleColumn, emailColumn;

    @FXML private Label userIdLabel, fullNameLabel, roleLabel,
            nationalIdLabel, ageLabel, genderLabel, emailLabel,
            phoneLabel, extraCaption, extraValueLabel,
            resultsLabel, messageLabel;

    @FXML private Button deleteButton;

    // ==================== INITIALIZATION ====================

    @FXML
    private void initialize() {
        setupTable();

        roleFilter.getItems().addAll("All Roles", "Guest", "Receptionist", "Admin");
        roleFilter.setValue("All Roles");

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());

        usersTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, newValue) -> showUserDetails(newValue));

        showUserDetails(null);
    }

    public void setAdmin(Admin admin) {
        currentAdmin = admin;
        loadUsers();
    }

    private boolean isAdmin() {
        return currentAdmin != null && currentAdmin.isLoggedIn();
    }

    // ==================== TABLE ====================

    private void setupTable() {
        idColumn.setCellValueFactory(d ->
                new SimpleStringProperty("#" + d.getValue().getUserID()));

        nameColumn.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getFirstName()
                        + " " + d.getValue().getLastName()));

        roleColumn.setCellValueFactory(d ->
                new SimpleStringProperty(getRole(d.getValue())));

        emailColumn.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getEmail()));

        roleColumn.setCellFactory(column -> new TableCell<User, String>() {
            @Override
            protected void updateItem(String role, boolean empty) {
                super.updateItem(role, empty);

                setText(null);
                setStyle("");

                if (empty || role == null) {
                    return;
                }

                setText(role);
                String color;

                if (role.equals("Admin")) {
                    color = "#B17B25";
                } else if (role.equals("Receptionist")) {
                    color = "#2878B5";
                } else {
                    color = "#278050";
                }

                setStyle("-fx-text-fill: " + color + ";-fx-font-weight: bold;");
            }
        });
    }

    // ==================== LOAD USERS ====================

    private void loadUsers() {
        if (!isAdmin()) {
            allUsers = new ArrayList<>();
            usersTable.getItems().clear();
            resultsLabel.setText("Access denied.");
            showUserDetails(null);
            return;
        }

        try {
            allUsers = userManager.findAllUsers();
            applyFilters();

        } catch (Exception e) {
            allUsers = new ArrayList<>();
            usersTable.getItems().clear();
            resultsLabel.setText("Unable to load users.");
            showUserDetails(null);


            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    // ==================== FILTERS ====================

    @FXML
    private void applyFilters() {
        if (!isAdmin()) {
            return;
        }

        String search = searchField.getText().trim().toLowerCase();
        String role = roleFilter.getValue();
        List<User> results = new ArrayList<>();

        for (User user : allUsers) {
            String id = "#" + user.getUserID();
            String name = (user.getFirstName() + " " + user.getLastName()).toLowerCase();
            String email = user.getEmail().toLowerCase();

            boolean matchesSearch = id.contains(search)
                    || name.contains(search)
                    || email.contains(search);

            boolean matchesRole = role == null
                    || role.equals("All Roles")
                    || role.equals(getRole(user));

            if (matchesSearch && matchesRole) {
                results.add(user);
            }
        }

        usersTable.getSelectionModel().clearSelection();
        usersTable.setItems(FXCollections.observableArrayList(results));
        resultsLabel.setText(results.size() + " users found");
        showUserDetails(null);
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        roleFilter.setValue("All Roles");
        applyFilters();
    }

    @FXML
    private void refresh() {
        loadUsers();
    }

    // ==================== USER DETAILS ====================

    private void showUserDetails(User user) {
        deleteButton.setDisable(true);
        extraCaption.setText("Additional Information");

        if (user == null) {
            Label[] labels = {
                    userIdLabel, fullNameLabel, roleLabel,
                    nationalIdLabel, ageLabel, genderLabel,
                    emailLabel, phoneLabel, extraValueLabel
            };

            for (Label label : labels) {
                label.setText("—");
            }

            messageLabel.setText("Select a user.");
            return;
        }

        userIdLabel.setText("#" + user.getUserID());
        fullNameLabel.setText(user.getFirstName() + " " + user.getLastName());
        roleLabel.setText(getRole(user));
        nationalIdLabel.setText(user.getNationalID());
        ageLabel.setText(String.valueOf(user.getAge()));
        genderLabel.setText(user.getGender());
        emailLabel.setText(user.getEmail());

        phoneLabel.setText("—");
        extraValueLabel.setText("—");

        if (user instanceof Guest guest) {
            phoneLabel.setText(guest.getPhone());
            extraCaption.setText("Nationality");
            extraValueLabel.setText(guest.getNationality());

        } else if (user instanceof Receptionist receptionist) {
            phoneLabel.setText(receptionist.getPhone());
            extraCaption.setText("Shift");
            extraValueLabel.setText(receptionist.getShift());
        }

        if (!isAdmin()) {
            return;
        }

        boolean ownAccount = user.getUserID() == currentAdmin.getUserID();

        deleteButton.setDisable(ownAccount);

        messageLabel.setText(ownAccount
                ? "You cannot delete your own account."
                : "Manage the selected user.");
    }

    // ==================== DELETE USER ====================

    @FXML
    private void handleDelete() {
        if (!isAdmin()) {
            return;
        }

        User selected = usersTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        try {
            User user = userManager.findUserById(selected.getUserID());

            if (user == null) {
                showError("User not found.");
                loadUsers();
                return;
            }

            if (user.getUserID() == currentAdmin.getUserID()) {
                showError("You cannot delete your own account.");
                return;
            }


            String bookingError =
                    "This guest cannot be deleted because they have a booking history.";

            if (user instanceof Guest && hasBookings(user)) {
                showError(bookingError);
                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    usersTable.getScene().getWindow(),
                    "Delete User",
                    "Are you sure you want to delete "
                            + user.getFirstName() + " "
                            + user.getLastName() + "?",
                    "Delete"
            );

            if (!confirmed || !isAdmin()) {
                return;
            }

            if (user instanceof Guest && hasBookings(user)) {
                showError(bookingError);
                return;
            }

            if (!userManager.deleteUser(currentAdmin.getUserID(), user.getUserID())) {
                showError("Unable to delete user.");
                return;
            }

            loadUsers();

            CustomAlert.success(
                    usersTable.getScene().getWindow(),
                    "User Deleted",
                    "User deleted successfully.",
                    "OK"
            );

        } catch (Exception e) {
            e.printStackTrace();
            showError("Unable to delete user. The user may have related records.");
        }
    }

    // ==================== HELPERS ====================

    private boolean hasBookings(User user) {
        for (Reservation reservation : reservationManager.findAllReservations()) {
            if (reservation.getGuest().getUserID() == user.getUserID()) {
                return true;
            }
        }

        for (EventBooking booking : eventBookingManager.findAllBookings()) {
            if (booking.getGuest().getUserID() == user.getUserID()) {
                return true;
            }
        }

        return false;
    }

    private String getRole(User user) {
        if (user instanceof Admin) {
            return "Admin";
        }

        if (user instanceof Receptionist) {
            return "Receptionist";
        }

        if (user instanceof Guest) {
            return "Guest";
        }

        return "Unknown";
    }

    private void showError(String message) {
        CustomAlert.error(
                usersTable.getScene() == null
                        ? null : usersTable.getScene().getWindow(),
                "Error",
                message == null ? "An error occurred." : message
        );
    }
}