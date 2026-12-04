package gui.controller.admin;

import com.hotel.manager.UserManager;
import com.hotel.model.*;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.ArrayList;
import java.util.List;

public class UsersController {

    private final UserManager userManager = new UserManager();

    private List<User> allUsers = new ArrayList<>();

    private Admin currentAdmin;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilter;
    @FXML private Label resultsLabel;

    @FXML private TableView<User> usersTable;

    @FXML private TableColumn<User, String> idColumn;
    @FXML private TableColumn<User, String> nameColumn;
    @FXML private TableColumn<User, String> roleColumn;
    @FXML private TableColumn<User, String> emailColumn;

    @FXML private Label userIdLabel;
    @FXML private Label fullNameLabel;
    @FXML private Label roleLabel;
    @FXML private Label nationalIdLabel;
    @FXML private Label ageLabel;
    @FXML private Label genderLabel;
    @FXML private Label emailLabel;
    @FXML private Label phoneLabel;

    @FXML private Label extraCaption;
    @FXML private Label extraValueLabel;

    @FXML private Button editButton;
    @FXML private Button deleteButton;

    @FXML
    private void initialize() {

        setupTable();

        roleFilter.getItems().addAll(
                "All Roles",
                "Guest",
                "Receptionist",
                "Admin"
        );

        roleFilter.setValue("All Roles");

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());

        usersTable.getSelectionModel()
                .selectedItemProperty().addListener(
                        (obs, oldValue, newValue) ->
                                showUserDetails(newValue));

        showUserDetails(null);
    }

    public void setAdmin(Admin admin) {

        currentAdmin = admin;

        loadUsers();
    }

    private boolean isAdmin() {

        return currentAdmin != null
                && currentAdmin.isLoggedIn();
    }

    private void setupTable() {

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "#" + data.getValue().getUserID()));

        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getFirstName() + " "
                                + data.getValue().getLastName()));

        roleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getRole(data.getValue())));

        emailColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getEmail()));

        roleColumn.setCellFactory(column ->
                new TableCell<User, String>() {

                    @Override
                    protected void updateItem(
                            String role, boolean empty) {

                        super.updateItem(role, empty);

                        setText(null);
                        setStyle("");

                        if (empty || role == null) {
                            return;
                        }

                        setText(role);

                        if (role.equals("Admin")) {

                            setStyle("-fx-text-fill: #B17B25;"
                                    + "-fx-font-weight: bold;");

                        } else if (role.equals("Receptionist")) {

                            setStyle("-fx-text-fill: #2878B5;"
                                    + "-fx-font-weight: bold;");

                        } else {

                            setStyle("-fx-text-fill: #278050;"
                                    + "-fx-font-weight: bold;");
                        }
                    }
                });
    }

    private void loadUsers() {

        if (!isAdmin()) {

            allUsers.clear();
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

            showUserDetails(null);

            resultsLabel.setText("Unable to load users.");

            e.printStackTrace();
        }
    }

    @FXML
    private void applyFilters() {

        if (!isAdmin()) {
            return;
        }

        String search = searchField.getText()
                .trim().toLowerCase();

        String role = roleFilter.getValue();

        List<User> results = new ArrayList<>();

        for (User user : allUsers) {

            String id = "#" + user.getUserID();

            String name = (user.getFirstName() + " "
                    + user.getLastName()).toLowerCase();

            String email = user.getEmail().toLowerCase();

            if (!id.contains(search)
                    && !name.contains(search)
                    && !email.contains(search)) {

                continue;
            }

            if (role != null
                    && !role.equals("All Roles")
                    && !role.equals(getRole(user))) {

                continue;
            }

            results.add(user);
        }

        usersTable.getSelectionModel().clearSelection();

        usersTable.setItems(
                FXCollections.observableArrayList(results));

        resultsLabel.setText(
                results.size() + " users found");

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

    private void showUserDetails(User user) {

        editButton.setDisable(true);
        deleteButton.setDisable(true);

        extraCaption.setText("Additional Information");

        if (user == null) {

            userIdLabel.setText("—");
            fullNameLabel.setText("—");
            roleLabel.setText("—");
            nationalIdLabel.setText("—");
            ageLabel.setText("—");
            genderLabel.setText("—");
            emailLabel.setText("—");
            phoneLabel.setText("—");
            extraValueLabel.setText("—");

            return;
        }

        userIdLabel.setText("#" + user.getUserID());

        fullNameLabel.setText(
                user.getFirstName() + " "
                        + user.getLastName());

        roleLabel.setText(getRole(user));

        nationalIdLabel.setText(user.getNationalID());

        ageLabel.setText(String.valueOf(user.getAge()));

        genderLabel.setText(user.getGender());

        emailLabel.setText(user.getEmail());

        phoneLabel.setText("—");
        extraValueLabel.setText("—");

        if (user instanceof Guest) {

            Guest guest = (Guest) user;

            phoneLabel.setText(guest.getPhone());

            extraCaption.setText("Nationality");

            extraValueLabel.setText(
                    guest.getNationality());

        } else if (user instanceof Receptionist) {

            Receptionist receptionist =
                    (Receptionist) user;

            phoneLabel.setText(receptionist.getPhone());

            extraCaption.setText("Shift");

            extraValueLabel.setText(
                    receptionist.getShift());
        }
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
}