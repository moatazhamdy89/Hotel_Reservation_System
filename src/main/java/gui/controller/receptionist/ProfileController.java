
package gui.controller.receptionist;

import com.hotel.model.Receptionist;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class ProfileController {

    // Profile Header

    @FXML private Label headerName;
    @FXML private Label headerRole;
    @FXML private Label headerId;
    @FXML private Label headerShift;


    // Personal Information

    @FXML private Label fullName;
    @FXML private Label nationalId;
    @FXML private Label gender;
    @FXML private Label age;


    // Contact Information

    @FXML private Label email;
    @FXML private Label phone;


    // Employment Information

    @FXML private Label userId;
    @FXML private Label role;
    @FXML private Label shift;


    public void setReceptionist(Receptionist receptionist) {

        if (receptionist == null) {
            return;
        }

        String name = receptionist.getFirstName()
                + " " + receptionist.getLastName();


        // Profile Header

        headerName.setText(name);

        headerRole.setText("Receptionist");

        headerId.setText(
                "Employee ID: #" + receptionist.getUserID()
        );

        headerShift.setText(
                receptionist.getShift() + " Shift"
        );


        // Personal Information

        fullName.setText(name);

        nationalId.setText(
                receptionist.getNationalID()
        );

        gender.setText(
                receptionist.getGender()
        );

        age.setText(
                receptionist.getAge() + " years"
        );


        // Contact Information

        email.setText(
                receptionist.getEmail()
        );

        phone.setText(
                receptionist.getPhone()
        );


        // Employment Information

        userId.setText(
                "#" + receptionist.getUserID()
        );

        role.setText("Receptionist");

        shift.setText(
                receptionist.getShift()
        );
    }
}
