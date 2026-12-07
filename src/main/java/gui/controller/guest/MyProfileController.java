package gui.controller.guest;

import com.hotel.model.Guest;
import com.hotel.model.LoyaltyProgram;
import com.hotel.repository.HibernateRepository;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;

import java.util.Locale;

public class MyProfileController {
    @FXML private Label initials, fullName, guestId;
    @FXML private Label firstName, lastName, gender, age, nationality;
    @FXML private Label email, phone, role;
    @FXML private Label membership, points, discount, progressText;
    @FXML private ProgressBar progress;
    @FXML private HBox loyaltyStats;

    public void setGuest(Guest guest) {
        if (guest == null) throw new IllegalArgumentException("Please log in first.");
        initials.setText(initial(guest.getFirstName()) + initial(guest.getLastName()));
        fullName.setText(guest.getFirstName() + " " + guest.getLastName());
        guestId.setText("Guest #" + guest.getUserID());
        set(firstName, guest.getFirstName());
        set(lastName, guest.getLastName());
        set(gender, guest.getGender());
        set(age, String.valueOf(guest.getAge()));
        set(nationality, guest.getNationality());
        set(email, guest.getEmail());
        set(phone, guest.getPhone());
        set(role, guest.getRole());
        try {
            LoyaltyProgram program = new HibernateRepository()
                    .findById(LoyaltyProgram.class, guest.getUserID());
            if (program == null) {
                loyaltyStats.setVisible(false);
                loyaltyStats.setManaged(false);
                progress.setVisible(false);
                progress.setManaged(false);
                progressText.setText("No loyalty membership found.");
                return;
            }
            int value = program.getPoints();
            membership.setText(String.valueOf(program.getMembershipLevel()));
            points.setText(String.valueOf(value));
            discount.setText(program.calculateDiscount() == null ? "Unavailable"
                    : program.calculateDiscount().movePointRight(2)
                    .stripTrailingZeros().toPlainString() + "%");
            int target = value < 100 ? 100 : 300;
            progress.setProgress(Math.max(0, Math.min(1, (double) value / target)));
            progressText.setText(value >= 300 ? "You have reached Gold membership."
                    : (target - value) + " points to " + (target == 100 ? "Silver" : "Gold") + " membership");
        } catch (RuntimeException ex) {
            loyaltyStats.setVisible(false);
            loyaltyStats.setManaged(false);
            progress.setVisible(false);
            progress.setManaged(false);
            progressText.setText("Loyalty details are currently unavailable. Please reopen this page later.");
            progressText.getStyleClass().add("loyalty-error");
        }
    }

    private void set(Label label, String value) {
        label.setText(value == null || value.isBlank() ? "—" : value);
    }

    private String initial(String value) {
        return value == null || value.isBlank() ? ""
                : value.substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
