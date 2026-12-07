
package gui.controller.auth;

import com.hotel.manager.UserManager;
import com.hotel.model.*;
import gui.navigation.SceneManager;
import gui.utils.PasswordHelper;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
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

        PasswordHelper.setup(passwordField, visiblePassword);

        emailField.setOnAction(e -> {
            if (visiblePassword.isVisible())
                visiblePassword.requestFocus();
            else
                passwordField.requestFocus();
        });

        passwordField.setOnAction(e -> loginButton.fire());
        visiblePassword.setOnAction(e -> loginButton.fire());
    }

    @FXML
    private void togglePassword() {
        PasswordHelper.toggle(passwordField, visiblePassword, eyeIcon);
    }

    public User login(String email, String password) {
        if (email == null || password == null
                || email.isBlank() || password.isBlank())
            return null;

        for (User user : userManager.findAllUsers()) {
            if (email.trim().equalsIgnoreCase(user.getEmail())) {
                if (user.login(email, password))
                    return user;

                return null;
            }
        }

        return null;
    }

    @FXML
    private void handleLogin() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isBlank() || password.isBlank()) {
            message.setText("Please enter your email and password.");
            return;
        }

        loginButton.setDisable(true);
        message.setText("Checking your account...");

        Task<User> task = new Task<>() {
            @Override
            protected User call() {
                return login(email, password);
            }
        };

        task.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            User user = task.getValue();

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

            if (user instanceof Guest)
                sceneManager.openGuestHome((Guest) user);

            else if (user instanceof Receptionist)
                sceneManager.openReceptionistHome((Receptionist) user);

            else if (user instanceof Admin)
                sceneManager.openAdminHome((Admin) user);

            else
                message.setText("Welcome, " + user.getFirstName()
                        + "! Role: " + user.getRole());
        });

        task.setOnFailed(e -> {
            loginButton.setDisable(false);
            message.setText("Login failed. Please try again.");
            task.getException().printStackTrace();
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void openRegister() {
        if (sceneManager == null) {
            message.setText("Navigation error. Please try again.");
            return;
        }

        sceneManager.switchToFXML("/fxml/auth/register.fxml");
    }
}
