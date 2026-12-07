
package gui.controller.auth;

import com.hotel.manager.UserManager;
import com.hotel.model.Guest;
import com.hotel.utils.Validation;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public class RegisterController {

    private final UserManager userManager = new UserManager();
    private SceneManager sceneManager;

    @FXML private StackPane root;
    @FXML private ImageView background;

    @FXML private TextField firstName;
    @FXML private TextField lastName;
    @FXML private TextField email;
    @FXML private TextField phone;
    @FXML private TextField nationalId;
    @FXML private TextField nationality;

    @FXML private DatePicker birthDate;
    @FXML private ComboBox<String> gender;

    // Password fields
    @FXML private PasswordField password;
    @FXML private PasswordField confirmPassword;

    // Visible password fields
    @FXML private TextField visiblePassword;
    @FXML private TextField visibleConfirmPassword;

    // Eye icons
    @FXML private ImageView passwordEyeIcon;
    @FXML private ImageView confirmPasswordEyeIcon;

    // Validation labels
    @FXML private Label firstNameError;
    @FXML private Label lastNameError;
    @FXML private Label emailError;
    @FXML private Label phoneError;
    @FXML private Label nationalIdError;
    @FXML private Label birthDateError;
    @FXML private Label nationalityError;
    @FXML private Label genderError;
    @FXML private Label passwordError;
    @FXML private Label confirmPasswordError;

    @FXML private Button registerButton;
    @FXML private Label message;

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    @FXML
    private void initialize() {

        background.fitWidthProperty().bind(root.widthProperty());
        background.fitHeightProperty().bind(root.heightProperty());

        gender.getItems().addAll("Male", "Female");

        // Synchronize password fields
        visiblePassword.textProperty().bindBidirectional(
                password.textProperty()
        );

        visibleConfirmPassword.textProperty().bindBidirectional(
                confirmPassword.textProperty()
        );

        // Hide visible fields initially
        visiblePassword.setVisible(false);
        visiblePassword.setManaged(false);

        visibleConfirmPassword.setVisible(false);
        visibleConfirmPassword.setManaged(false);

        password.setVisible(true);
        password.setManaged(true);

        confirmPassword.setVisible(true);
        confirmPassword.setManaged(true);

        // Enter Keyboard Navigation
        firstName.setOnAction(e -> lastName.requestFocus());

        lastName.setOnAction(e -> email.requestFocus());

        email.setOnAction(e -> phone.requestFocus());

        phone.setOnAction(e -> nationalId.requestFocus());

        nationalId.setOnAction(e -> birthDate.requestFocus());

        birthDate.setOnAction(e -> nationality.requestFocus());

        nationality.setOnAction(e -> gender.requestFocus());

        gender.setOnAction(e -> {
            if (visiblePassword.isVisible()) {
                visiblePassword.requestFocus();
            } else {
                password.requestFocus();
            }
        });

        password.setOnAction(e -> focusConfirmPassword());

        visiblePassword.setOnAction(e -> focusConfirmPassword());

        confirmPassword.setOnAction(e -> registerButton.fire());

        visibleConfirmPassword.setOnAction(e -> registerButton.fire());
    }
    // Focus the active confirm password field
    private void focusConfirmPassword() {

        if (visibleConfirmPassword.isVisible()) {
            visibleConfirmPassword.requestFocus();
        } else {
            confirmPassword.requestFocus();
        }
    }

    // Show or hide password
    @FXML
    private void togglePassword() {

        togglePasswordVisibility(
                password,
                visiblePassword,
                passwordEyeIcon
        );
    }

    // Show or hide confirm password
    @FXML
    private void toggleConfirmPassword() {

        togglePasswordVisibility(
                confirmPassword,
                visibleConfirmPassword,
                confirmPasswordEyeIcon
        );
    }

    // Shared password visibility logic
    private void togglePasswordVisibility(
            PasswordField hiddenField,
            TextField visibleField,
            ImageView eyeIcon) {

        boolean show = !visibleField.isVisible();

        int caretPosition = show
                ? hiddenField.getCaretPosition()
                : visibleField.getCaretPosition();

        visibleField.setVisible(show);
        visibleField.setManaged(show);

        hiddenField.setVisible(!show);
        hiddenField.setManaged(!show);

        String iconPath = show
                ? "/images/eye.png"
                : "/images/eye-off.png";

        java.net.URL iconUrl = getClass().getResource(iconPath);

        if (iconUrl != null) {

            eyeIcon.setImage(
                    new Image(iconUrl.toExternalForm())
            );
        }

        TextField activeField = show
                ? visibleField
                : hiddenField;

        activeField.requestFocus();
        activeField.positionCaret(caretPosition);
    }

    @FXML
    private void handleRegister() {

        Label[] errorLabels = {
                firstNameError, lastNameError,
                emailError, phoneError,
                nationalIdError, birthDateError,
                nationalityError, genderError,
                passwordError, confirmPasswordError
        };

        for (Label errorLabel : errorLabels) {
            showFieldError(errorLabel, "");
        }

        message.setText("");
        boolean valid = true;

        if (firstName.getText().isBlank()) {

            showFieldError(
                    firstNameError,
                    "First name is required"
            );

            valid = false;
        }

        if (lastName.getText().isBlank()) {

            showFieldError(
                    lastNameError,
                    "Last name is required"
            );

            valid = false;
        }

        if (!Validation.isValidEmail(email.getText())) {

            showFieldError(
                    emailError,
                    "Invalid email format"
            );

            valid = false;
        }

        if (!phone.getText().trim().matches("^\\+?[0-9]{11}$")) {

            showFieldError(
                    phoneError,
                    "Invalid phone number"
            );

            valid = false;
        }

        if (!nationalId.getText().matches("[0-9]{14}")) {

            showFieldError(
                    nationalIdError,
                    "National ID must be 14 digits"
            );

            valid = false;
        }

        int age = 0;

        if (birthDate.getValue() == null) {

            showFieldError(
                    birthDateError,
                    "Date of birth is required"
            );

            valid = false;

        } else if (birthDate.getValue().isAfter(LocalDate.now())) {

            showFieldError(
                    birthDateError,
                    "Invalid date of birth"
            );

            valid = false;

        } else {

            age = Period.between(
                    birthDate.getValue(),
                    LocalDate.now()
            ).getYears();

            if (age < 18) {

                showFieldError(
                        birthDateError,
                        "You must be at least 18 years old"
                );

                valid = false;
            }
        }

        if (nationality.getText().isBlank()) {

            showFieldError(
                    nationalityError,
                    "Nationality is required"
            );

            valid = false;
        }

        if (gender.getValue() == null) {

            showFieldError(
                    genderError,
                    "Please select your gender"
            );

            valid = false;
        }

        List<String> passwordProblems =
                Validation.passwordProblems(
                        password.getText(),
                        email.getText()
                );

        if (!passwordProblems.isEmpty()) {

            showFieldError(
                    passwordError,
                    String.join("; ", passwordProblems)
            );

            valid = false;
        }

        if (!password.getText().equals(confirmPassword.getText())) {

            showFieldError(
                    confirmPasswordError,
                    "Passwords do not match"
            );

            valid = false;
        }

        if (!valid) {
            return;
        }

        String enteredNationalId = nationalId.getText();
        String enteredFirstName = firstName.getText();
        String enteredLastName = lastName.getText();
        String enteredGender = gender.getValue();
        String enteredEmail = email.getText();
        String enteredPassword = password.getText();
        String enteredNationality = nationality.getText();
        String enteredPhone = phone.getText();

        int enteredAge = age;

        registerButton.setDisable(true);
        message.setText("Creating your account...");

        Task<Guest> task = new Task<>() {

            @Override
            protected Guest call() {

                return userManager.registerGuest(
                        enteredNationalId,
                        enteredFirstName,
                        enteredLastName,
                        enteredGender,
                        enteredAge,
                        enteredEmail,
                        enteredPassword,
                        enteredNationality,
                        enteredPhone
                );
            }
        };

        task.setOnSucceeded(event -> {

            registerButton.setDisable(false);
            message.setText("");

            CustomAlert.success(
                    root.getScene().getWindow(),
                    "Registration Successful!",
                    "Your account has been created successfully."
                            + "\n\nWelcome to Elite Hotel. "
                            + "You can now log in and start "
                            + "exploring your next stay.",
                    "Continue to Login"
            );

            openLogin();
        });

        task.setOnFailed(event -> {

            registerButton.setDisable(false);
            message.setText("");

            Throwable error = task.getException();

            if (error instanceof IllegalArgumentException) {

                String errorMessage = error.getMessage();

                if (errorMessage != null
                        && errorMessage.contains("already registered")) {

                    showFieldError(emailError, errorMessage);

                } else {

                    message.setText(errorMessage);
                }

            } else {

                message.setText(
                        "Registration failed. Please try again."
                );

                if (error != null) {
                    error.printStackTrace();
                }
            }
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void openLogin() {

        sceneManager.switchToFXML(
                "/fxml/auth/login.fxml"
        );
    }

    private void showFieldError(Label label, String text) {

        boolean hasError = text != null && !text.isEmpty();

        label.setText(hasError ? text : "");
        label.setVisible(hasError);
        label.setManaged(hasError);
    }
}
