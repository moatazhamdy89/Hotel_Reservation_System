package gui.controller.receptionist;

import com.hotel.model.Receptionist;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class ProfileController {

    // Profile Header
    @FXML private Label initialsLabel, headerName, headerRole;
    @FXML private Label headerId, headerShift;

    // Personal Information
    @FXML private Label fullName, nationalId, gender, age;

    // Contact Information
    @FXML private Label email, phone;

    // Employment Information
    @FXML private Label userId, role, shift;

    public void setReceptionist(Receptionist receptionist) {

        if (receptionist == null) {
            return;
        }

        String firstName = receptionist.getFirstName();
        String lastName = receptionist.getLastName();
        String name = firstName + " " + lastName;
        String id = "#" + receptionist.getUserID();

        // Profile Header
        initialsLabel.setText(getInitials(firstName, lastName));
        headerName.setText(name);
        headerRole.setText("Receptionist");
        headerId.setText("Employee ID: " + id);
        headerShift.setText(receptionist.getShift() + " Shift");

        // Personal Information
        fullName.setText(name);
        nationalId.setText(receptionist.getNationalID());
        gender.setText(receptionist.getGender());
        age.setText(receptionist.getAge() + " years");

        // Contact Information
        email.setText(receptionist.getEmail());
        phone.setText(receptionist.getPhone());

        // Employment Information
        userId.setText(id);
        role.setText("Receptionist");
        shift.setText(receptionist.getShift());
    }

    private String getInitials(String firstName, String lastName) {
        String first = firstName.trim();
        String last = lastName.trim();

        if (first.isEmpty() || last.isEmpty()) {
            return "";
        }

        return (first.substring(0, 1)
                + last.substring(0, 1)).toUpperCase();
    }
}