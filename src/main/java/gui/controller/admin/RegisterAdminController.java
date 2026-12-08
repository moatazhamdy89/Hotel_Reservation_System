package gui.controller.admin;

import com.hotel.manager.UserManager;
import com.hotel.model.User;

import javafx.fxml.FXML;
import javafx.scene.control.*;
        import javafx.scene.layout.GridPane;

public class RegisterAdminController {

    private final UserManager userManager = new UserManager();
    private User currentAdmin;

    @FXML private TextField firstNameField, lastNameField,
            nationalIdField, ageField, emailField, phoneField;

    @FXML private ComboBox<String> genderComboBox, roleComboBox, shiftComboBox;

    @FXML private PasswordField passwordField, confirmPasswordField;
    @FXML private Label messageLabel;
    @FXML private GridPane receptionistFields;

    public void setCurrentAdmin(User currentAdmin) {
        this.currentAdmin = currentAdmin;
    }

    // ==================== INITIALIZATION ====================

    @FXML
    public void initialize() {
        genderComboBox.getItems().setAll("Male", "Female");
        roleComboBox.getItems().setAll("Admin", "Receptionist");
        shiftComboBox.getItems().setAll("Morning", "Evening", "Night");

        roleComboBox.valueProperty().addListener((obs, oldValue, newValue) -> {
            boolean isReceptionist = "Receptionist".equals(newValue);

            receptionistFields.setVisible(isReceptionist);
            receptionistFields.setManaged(isReceptionist);

            messageLabel.setText("");
        });

        roleComboBox.setValue("Admin");
        receptionistFields.setVisible(false);
        receptionistFields.setManaged(false);
    }

    // ==================== REGISTRATION ====================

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

            if (!nationalID.matches("[0-9]{14}")) {
                showError("National ID must contain 14 digits.");
                return;
            }

            if (!password.equals(confirmPassword)) {
                showError("Passwords do not match.");
                return;
            }

            int age = Integer.parseInt(ageField.getText().trim());

            if (age <= 0) {
                showError("Please enter a valid age.");
                return;
            }

            if ("Admin".equals(role)) {

                userManager.registerAdmin(
                        currentAdmin.getUserID(),
                        nationalID, firstName, lastName,
                        gender, age, email, password
                );

            } else if ("Receptionist".equals(role)) {

                String phone = phoneField.getText().trim();
                String shift = shiftComboBox.getValue();

                if (phone.isEmpty() || shift == null) {
                    showError("Please enter phone number and select shift.");
                    return;
                }

                
                userManager.registerReceptionist(
                        currentAdmin.getUserID(),
                        nationalID, firstName, lastName,
                        gender, age, email, password,
                        phone, shift
                );

            } else {
                showError("Please select a valid role.");
                return;
            }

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

    // ==================== MESSAGES ====================

    private void showError(String message) {
        messageLabel.setStyle("-fx-text-fill: #c0392b; -fx-font-size: 12px;");
        messageLabel.setText(message);
    }

    private void showSuccess(String message) {
        messageLabel.setStyle("-fx-text-fill: #27864b; -fx-font-size: 12px;");
        messageLabel.setText(message);
    }

    // ==================== CLEAR FIELDS ====================

    private void clearFields() {
        TextField[] fields = {
                firstNameField, lastNameField, nationalIdField,
                ageField, emailField, passwordField,
                confirmPasswordField, phoneField
        };

        for (TextField field : fields) {
            field.clear();
        }

        genderComboBox.setValue(null);
        shiftComboBox.setValue(null);
    }
}