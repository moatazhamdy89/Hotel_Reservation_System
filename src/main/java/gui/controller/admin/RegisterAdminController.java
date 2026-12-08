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

    @FXML
    public void initialize() {
        genderComboBox.getItems().setAll("Male", "Female");
        roleComboBox.getItems().setAll("Admin", "Receptionist");
        shiftComboBox.getItems().setAll("Morning", "Evening", "Night");

        roleComboBox.valueProperty().addListener((obs, old, value) -> {
            boolean receptionist = "Receptionist".equals(value);

            receptionistFields.setVisible(receptionist);
            receptionistFields.setManaged(receptionist);
            messageLabel.setText("");
        });

        roleComboBox.setValue("Admin");
        receptionistFields.setVisible(false);
        receptionistFields.setManaged(false);
    }

    @FXML
    private void handleRegister() {
        try {
            messageLabel.setText("");

            if (currentAdmin == null) {
                showMessage("Please login as an admin first.", false);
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

            String[] required = {
                    firstName, lastName, nationalID, email,
                    ageField.getText(), password, confirmPassword
            };

            if (role == null || gender == null) {
                showMessage("Please fill in all fields.", false);
                return;
            }

            for (String value : required) {
                if (value.isBlank()) {
                    showMessage("Please fill in all fields.", false);
                    return;
                }
            }

            if (!nationalID.matches("[0-9]{14}")) {
                showMessage("National ID must contain 14 digits.", false);
                return;
            }

            if (!password.equals(confirmPassword)) {
                showMessage("Passwords do not match.", false);
                return;
            }

            int age = Integer.parseInt(ageField.getText().trim());

            if (age <= 0) {
                showMessage("Please enter a valid age.", false);
                return;
            }

            int adminId = currentAdmin.getUserID();

            if ("Admin".equals(role)) {
                userManager.registerAdmin(adminId, nationalID,
                        firstName, lastName, gender, age, email, password);

            } else if ("Receptionist".equals(role)) {
                String phone = phoneField.getText().trim();
                String shift = shiftComboBox.getValue();

                if (phone.isEmpty() || shift == null) {
                    showMessage("Please enter phone number and select shift.", false);
                    return;
                }

                userManager.registerReceptionist(adminId, nationalID,
                        firstName, lastName, gender, age, email, password,
                        phone, shift);

            } else {
                showMessage("Please select a valid role.", false);
                return;
            }

            clearFields();
            showMessage(role + " registered successfully!", true);

        } catch (NumberFormatException e) {
            showMessage("Please enter a valid age.", false);

        } catch (IllegalArgumentException | SecurityException e) {
            showMessage(e.getMessage(), false);

        } catch (Exception e) {
            showMessage("Registration failed.", false);
            e.printStackTrace();
        }
    }

    private void showMessage(String message, boolean success) {
        String color = success ? "#27864b" : "#c0392b";

        messageLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 12px;");
        messageLabel.setText(message);
    }

    private void clearFields() {
        TextField[] fields = {
                firstNameField, lastNameField, nationalIdField,
                ageField, emailField, passwordField,
                confirmPasswordField, phoneField
        };

        for (TextField field : fields)
            field.clear();

        genderComboBox.setValue(null);
        shiftComboBox.setValue(null);
    }
}