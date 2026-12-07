
package gui.controller.auth;

import com.hotel.manager.UserManager;
import com.hotel.model.Guest;
import com.hotel.utils.Validation;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;
import gui.utils.PasswordHelper;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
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

    @FXML private TextField firstName, lastName, email;
    @FXML private TextField phone, nationalId, nationality;
    @FXML private DatePicker birthDate;
    @FXML private ComboBox<String> gender;

    @FXML private PasswordField password, confirmPassword;
    @FXML private TextField visiblePassword, visibleConfirmPassword;
    @FXML private ImageView passwordEyeIcon, confirmPasswordEyeIcon;

    @FXML private Label firstNameError, lastNameError, emailError;
    @FXML private Label phoneError, nationalIdError, birthDateError;
    @FXML private Label nationalityError, genderError;
    @FXML private Label passwordError, confirmPasswordError;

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

        PasswordHelper.setup(password, visiblePassword);
        PasswordHelper.setup(confirmPassword, visibleConfirmPassword);

        firstName.setOnAction(e -> lastName.requestFocus());
        lastName.setOnAction(e -> email.requestFocus());
        email.setOnAction(e -> phone.requestFocus());
        phone.setOnAction(e -> nationalId.requestFocus());
        nationalId.setOnAction(e -> birthDate.requestFocus());
        birthDate.setOnAction(e -> nationality.requestFocus());
        nationality.setOnAction(e -> gender.requestFocus());

        gender.setOnAction(e -> {
            if (visiblePassword.isVisible())
                visiblePassword.requestFocus();
            else
                password.requestFocus();
        });

        password.setOnAction(e -> focusConfirmPassword());
        visiblePassword.setOnAction(e -> focusConfirmPassword());

        confirmPassword.setOnAction(e -> registerButton.fire());
        visibleConfirmPassword.setOnAction(e -> registerButton.fire());
    }

    private void focusConfirmPassword() {
        if (visibleConfirmPassword.isVisible())
            visibleConfirmPassword.requestFocus();
        else
            confirmPassword.requestFocus();
    }

    @FXML
    private void togglePassword() {
        PasswordHelper.toggle(password, visiblePassword, passwordEyeIcon);
    }

    @FXML
    private void toggleConfirmPassword() {
        PasswordHelper.toggle(confirmPassword, visibleConfirmPassword,
                confirmPasswordEyeIcon);
    }

    private boolean validateFields() {
        showFieldError(firstNameError, firstName.getText().isBlank()
                ? "First name is required" : "");

        showFieldError(lastNameError, lastName.getText().isBlank()
                ? "Last name is required" : "");

        showFieldError(emailError, !Validation.isValidEmail(email.getText())
                ? "Invalid email format" : "");

        showFieldError(phoneError, !phone.getText().trim().matches("^\\+?[0-9]{11}$")
                ? "Invalid phone number" : "");

        showFieldError(nationalIdError, !nationalId.getText().matches("[0-9]{14}")
                ? "National ID must be 14 digits" : "");

        LocalDate date = birthDate.getValue();
        String dateError = "";

        if (date == null)
            dateError = "Date of birth is required";
        else if (date.isAfter(LocalDate.now()))
            dateError = "Invalid date of birth";
        else if (Period.between(date, LocalDate.now()).getYears() < 18)
            dateError = "You must be at least 18 years old";

        showFieldError(birthDateError, dateError);

        showFieldError(nationalityError, nationality.getText().isBlank()
                ? "Nationality is required" : "");

        showFieldError(genderError, gender.getValue() == null
                ? "Please select your gender" : "");

        List<String> problems = Validation.passwordProblems(
                password.getText(), email.getText());

        showFieldError(passwordError, String.join("; ", problems));

        showFieldError(confirmPasswordError,
                !password.getText().equals(confirmPassword.getText())
                        ? "Passwords do not match" : "");

        Label[] errors = {
                firstNameError, lastNameError, emailError, phoneError,
                nationalIdError, birthDateError, nationalityError,
                genderError, passwordError, confirmPasswordError
        };

        for (Label error : errors) {
            if (error.isVisible())
                return false;
        }

        return true;
    }

    @FXML
    private void handleRegister() {
        message.setText("");

        if (!validateFields())
            return;

        String id = nationalId.getText();
        String first = firstName.getText();
        String last = lastName.getText();
        String selectedGender = gender.getValue();
        String mail = email.getText();
        String pass = password.getText();
        String nation = nationality.getText();
        String mobile = phone.getText();

        int age = Period.between(birthDate.getValue(), LocalDate.now()).getYears();

        registerButton.setDisable(true);
        message.setText("Creating your account...");

        Task<Guest> task = new Task<>() {
            @Override
            protected Guest call() {
                return userManager.registerGuest(id, first, last,
                        selectedGender, age, mail, pass, nation, mobile);
            }
        };

        task.setOnSucceeded(e -> {
            registerButton.setDisable(false);
            message.setText("");

            CustomAlert.success(
                    root.getScene().getWindow(),
                    "Registration Successful!",
                    "Your account has been created successfully."
                            + "\n\nWelcome to Elite Hotel. "
                            + "You can now log in and start exploring your next stay.",
                    "Continue to Login"
            );

            openLogin();
        });

        task.setOnFailed(e -> {
            registerButton.setDisable(false);
            message.setText("");

            Throwable error = task.getException();

            if (error instanceof IllegalArgumentException) {
                String text = error.getMessage();

                if (text != null && text.contains("already registered"))
                    showFieldError(emailError, text);
                else
                    message.setText(text);
            } else {
                message.setText("Registration failed. Please try again.");

                if (error != null)
                    error.printStackTrace();
            }
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void showFieldError(Label label, String text) {
        boolean hasError = text != null && !text.isEmpty();

        label.setText(hasError ? text : "");
        label.setVisible(hasError);
        label.setManaged(hasError);
    }

    @FXML
    private void openLogin() {
        sceneManager.switchToFXML("/fxml/auth/login.fxml");
    }
}
