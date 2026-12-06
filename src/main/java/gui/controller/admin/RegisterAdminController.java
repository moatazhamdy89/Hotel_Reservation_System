package gui.controller.admin;

import com.hotel.manager.UserManager;
import com.hotel.model.User;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

public class RegisterAdminController {

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField nationalIdField;
    @FXML private ComboBox<String> genderComboBox;
    @FXML private TextField ageField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label messageLabel;

    @FXML private ComboBox<String> roleComboBox;
    @FXML private GridPane receptionistFields;
    @FXML private TextField phoneField;
    @FXML private ComboBox<String> shiftComboBox;

    private final UserManager userManager = new UserManager();

    private User currentAdmin;

    public void setCurrentAdmin(User currentAdmin) {
        this.currentAdmin = currentAdmin;
    }

    @FXML
    public void initialize() {

        genderComboBox.getItems().setAll("Male", "Female");

        roleComboBox.getItems().setAll("Admin", "Receptionist");

        shiftComboBox.getItems().setAll(
                "Morning", "Evening", "Night"
        );

        roleComboBox.valueProperty().addListener(
                (obs, oldValue, newValue) -> {

                    boolean isReceptionist =
                            "Receptionist".equals(newValue);

                    receptionistFields.setVisible(isReceptionist);
                    receptionistFields.setManaged(isReceptionist);

                    messageLabel.setText("");
                }
        );

        roleComboBox.setValue("Admin");

        receptionistFields.setVisible(false);
        receptionistFields.setManaged(false);
    }

    @FXML
    private void handleRegister() {

        try {

            messageLabel.setText("");

            if (currentAdmin == null) {
                showError("Please login as an admin first.");
                return;
            }

            String role = roleComboBox.getValue();
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String nationalID = nationalIdField.getText().trim();
            String gender = genderComboBox.getValue();
            String email = emailField.getText().trim();
            String password = passwordField.getText();
            String confirmPassword = confirmPasswordField.getText();

            // Validate common fields

            if (role == null
                    || firstName.isEmpty()
                    || lastName.isEmpty()
                    || nationalID.isEmpty()
                    || gender == null
                    || ageField.getText().isBlank()
                    || email.isEmpty()
                    || password.isBlank()
                    || confirmPassword.isBlank()) {

                showError("Please fill in all fields.");
                return;
            }

            // Validate national ID

            if (!nationalID.matches("[0-9]{14}")) {
                showError("National ID must contain 14 digits.");
                return;
            }

            // Validate passwords

            if (!password.equals(confirmPassword)) {
                showError("Passwords do not match.");
                return;
            }

            // Validate age

            int age = Integer.parseInt(
                    ageField.getText().trim()
            );

            if (age <= 0) {
                showError("Please enter a valid age.");
                return;
            }

            // Register Admin

            if ("Admin".equals(role)) {

                userManager.registerAdmin(
                        currentAdmin.getUserID(),
                        nationalID,
                        firstName,
                        lastName,
                        gender,
                        age,
                        email,

                        password
                );

            }

            // Register Receptionist

            else if ("Receptionist".equals(role)) {

                String phone = phoneField.getText().trim();
                String shift = shiftComboBox.getValue();

                if (phone.isEmpty() || shift == null) {

                    showError(
                            "Please enter phone number and select shift."
                    );

                    return;
                }

                userManager.registerReceptionist(
                        currentAdmin.getUserID(),
                        nationalID,
                        firstName,
                        lastName,
                        gender,
                        age,
                        email,
                        password,
                        phone,
                        shift
                );

            } else {
                showError("Please select a valid role.");
                return;
            }

            // Registration successful

            clearFields();

            showSuccess(role + " registered successfully!");

        } catch (NumberFormatException e) {

            showError("Please enter a valid age.");

        } catch (IllegalArgumentException | SecurityException e) {

            showError(e.getMessage());

        } catch (Exception e) {

            showError("Registration failed.");
            e.printStackTrace();
        }
    }

    private void showError(String message) {

        messageLabel.setStyle(
                "-fx-text-fill: #c0392b; -fx-font-size: 12px;"
        );

        messageLabel.setText(message);
    }

    private void showSuccess(String message) {

        messageLabel.setStyle(
                "-fx-text-fill: #27864b; -fx-font-size: 12px;"
        );

        messageLabel.setText(message);
    }

    private void clearFields() {

        firstNameField.clear();
        lastNameField.clear();
        nationalIdField.clear();
        genderComboBox.setValue(null);
        ageField.clear();
        emailField.clear();
        passwordField.clear();
        confirmPasswordField.clear();

        phoneField.clear();
        shiftComboBox.setValue(null);
    }
}