package gui.controller.admin;

import com.hotel.model.Admin;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.util.Locale;

public class MyProfileController {

    @FXML private Label initials, fullName, adminId;

    @FXML private Label firstName, lastName, gender,
            age, nationalId;

    @FXML private Label email, userId, role;

    public void setAdmin(Admin admin) {
        if (admin == null || !admin.isLoggedIn()) {
            throw new IllegalArgumentException("Please log in first.");
        }

        String id = String.valueOf(admin.getUserID());

        initials.setText(initial(admin.getFirstName())
                + initial(admin.getLastName()));

        fullName.setText(admin.getFirstName() + " " + admin.getLastName());
        adminId.setText("Admin #" + id);

        set(firstName, admin.getFirstName());
        set(lastName, admin.getLastName());
        set(gender, admin.getGender());
        set(age, String.valueOf(admin.getAge()));
        set(nationalId, admin.getNationalID());

        set(email, admin.getEmail());
        set(userId, id);
        set(role, admin.getRole());
    }

    private void set(Label label, String value) {
        label.setText(value == null || value.isBlank() ? "—" : value);
    }

    private String initial(String value) {
        return value == null || value.isBlank()
                ? "" : value.substring(0, 1).toUpperCase(Locale.ROOT);
    }
}