package gui.controller.admin;

import com.hotel.model.Admin;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.util.Locale;

public class MyProfileController {

    @FXML private Label initials;
    @FXML private Label fullName;
    @FXML private Label adminId;

    @FXML private Label firstName;
    @FXML private Label lastName;
    @FXML private Label gender;
    @FXML private Label age;
    @FXML private Label nationalId;

    @FXML private Label email;
    @FXML private Label userId;
    @FXML private Label role;

    public void setAdmin(Admin admin) {

        if (admin == null || !admin.isLoggedIn()) {
            throw new IllegalArgumentException(
                    "Please log in first."
            );
        }

        initials.setText(
                initial(admin.getFirstName())
                        + initial(admin.getLastName())
        );

        fullName.setText(
                admin.getFirstName() + " " + admin.getLastName()
        );

        adminId.setText("Admin #" + admin.getUserID());

        set(firstName, admin.getFirstName());
        set(lastName, admin.getLastName());
        set(gender, admin.getGender());
        set(age, String.valueOf(admin.getAge()));
        set(nationalId, admin.getNationalID());

        set(email, admin.getEmail());
        set(userId, String.valueOf(admin.getUserID()));
        set(role, admin.getRole());
    }

    private void set(Label label, String value) {

        label.setText(
                value == null || value.isBlank() ? "—" : value
        );
    }

    private String initial(String value) {

        return value == null || value.isBlank()
                ? ""
                : value.substring(0, 1)
                .toUpperCase(Locale.ROOT);
    }
}