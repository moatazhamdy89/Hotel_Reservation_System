package gui.controller.auth;

import com.hotel.manager.UserManager;
import com.hotel.model.User;
import com.hotel.model.Guest;
import com.hotel.model.Receptionist;
import com.hotel.model.Admin;

import gui.navigation.SceneManager;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

public class LoginController {

    private final UserManager userManager = new UserManager();

    private SceneManager sceneManager;

    @FXML private StackPane root;
    @FXML private ImageView background, eyeIcon;
    @FXML private TextField emailField, visiblePassword;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label message;


    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }


    @FXML
    private void initialize() {

        background.fitWidthProperty().bind(root.widthProperty());
        background.fitHeightProperty().bind(root.heightProperty());

        visiblePassword.textProperty().bindBidirectional(
                passwordField.textProperty()
        );

        visiblePassword.setVisible(false);
        visiblePassword.setManaged(false);

        passwordField.setVisible(true);
        passwordField.setManaged(true);

        // Enter Keyboard Navigation

        emailField.setOnAction(e -> {
            if (visiblePassword.isVisible()) {
                visiblePassword.requestFocus();
            } else {
                passwordField.requestFocus();
            }
        });

        passwordField.setOnAction(e -> loginButton.fire());

        visiblePassword.setOnAction(e -> loginButton.fire());
    }


    // Show or Hide Password

    @FXML
    private void togglePassword() {

        boolean show = !visiblePassword.isVisible();

        int caretPosition = show
                ? passwordField.getCaretPosition()
                : visiblePassword.getCaretPosition();

        visiblePassword.setVisible(show);
        visiblePassword.setManaged(show);

        passwordField.setVisible(!show);
        passwordField.setManaged(!show);

        String iconPath = show
                ? "/images/eye.png"
                : "/images/eye-off.png";

        var iconUrl = getClass().getResource(iconPath);

        if (iconUrl != null) {
            eyeIcon.setImage(
                    new Image(iconUrl.toExternalForm())
            );
        }

        TextField activeField = show
                ? visiblePassword
                : passwordField;

        activeField.requestFocus();
        activeField.positionCaret(caretPosition);
    }


    // User Authentication

    public User login(String email, String password) {

        if (email == null || password == null
                || email.isBlank() || password.isBlank()) {

            return null;
        }

        for (User user : userManager.findAllUsers()) {

            if (user.getEmail() != null
                    && user.getEmail().equalsIgnoreCase(email.trim())) {

                if (user.login(email, password)) {
                    return user;
                }

                return null;
            }
        }

        return null;
    }


    // Handle Login

    @FXML
    private void handleLogin() {

        String email = emailField.getText().trim();
        String password = passwordField.getText();

        loginButton.setDisable(true);

        message.setText("Checking your account...");

        Task<User> loginTask = new Task<>() {

            @Override
            protected User call() {
                return login(email, password);
            }
        };


        loginTask.setOnSucceeded(event -> {

            loginButton.setDisable(false);

            User user = loginTask.getValue();

            if (user == null) {

                message.setText("Invalid email or password.");

                return;
            }

            if (sceneManager == null) {

                message.setText("Navigation error.");

                return;
            }

            passwordField.clear();
            message.setText("");


            // Guest Login

            if (user instanceof Guest guest) {

                sceneManager.openGuestHome(guest);
            }


            // Receptionist Login

            else if (user instanceof Receptionist receptionist) {

                sceneManager.openReceptionistHome(receptionist);
            }


            // Admin Login

            else if (user instanceof Admin admin) {

                sceneManager.openAdminHome(admin);
            }


            // Other Employee Roles

            else {

                message.setText(
                        "Welcome, " + user.getFirstName()
                                + "! Role: " + user.getRole()
                );
            }
        });


        loginTask.setOnFailed(event -> {

            loginButton.setDisable(false);

            message.setText("Login failed. Please try again.");

            loginTask.getException().printStackTrace();
        });


        Thread thread = new Thread(loginTask);

        thread.setDaemon(true);
        thread.start();
    }


    // Open Registration Page

    @FXML
    private void openRegister() {

        if (sceneManager == null) {

            message.setText("Navigation error. Please try again.");

            return;
        }

        sceneManager.switchToFXML("/fxml/auth/register.fxml");
    }
}