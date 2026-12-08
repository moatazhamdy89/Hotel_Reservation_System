package gui.controller.guest.components;

import com.hotel.enums.ReservationStatus;
import com.hotel.model.Reservation;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

public class ReservationCardController {
    @FXML private Label roomTitle, reservationId, accommodation, status;
    @FXML private Label checkIn, checkOut, duration, depositStatus, total, paid, remaining;
    @FXML private ImageView image;
    @FXML private HBox actions;
    private Reservation reservation;
    private Consumer<Reservation> onCancel;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    public void setReservation(Reservation reservation, Consumer<Reservation> onCancel) {
        this.reservation = reservation;
        this.onCancel = onCancel;
        String type = reservation.getRoom().getClass().getSimpleName().replace("Room", "");
        var url = getClass().getResource("/images/rooms/" + type.toLowerCase(Locale.ROOT) + ".jpg");
        if (url != null) image.setImage(new Image(url.toExternalForm()));
        roomTitle.setText(type + " Room");
        reservationId.setText("Reservation #" + reservation.getReservationId() + " | Room " + reservation.getRoom().getRoomNumber());
        accommodation.setText(reservation.getAccommodation().getType().name().replace("_", " "));
        ReservationStatus state = reservation.getStatus();
        status.setText(state.name().replace("_", " "));
        status.getStyleClass().add("status-" + state.name().toLowerCase(Locale.ROOT).replace("_", "-"));
        checkIn.setText(reservation.getCheckInDate().format(formatter));
        checkOut.setText(reservation.getCheckOutDate().format(formatter));
        duration.setText(reservation.calculateNights() + " Night(s)");
        depositStatus.setText(reservation.isDepositPaid() ? "Paid" : "Not Paid");
        depositStatus.getStyleClass().add(reservation.isDepositPaid() ? "deposit-paid" : "deposit-unpaid");
        BigDecimal cost = reservation.calculateAccommodationCost();
        BigDecimal deposit = reservation.isDepositPaid() ? reservation.getDepositAmount() : BigDecimal.ZERO;
        total.setText(money(cost));
        paid.setText(money(deposit));
        remaining.setText(switch (state) {
            case CANCELLED -> "Not Applicable";
            case CHECKED_OUT -> "See Final Invoice";
            default -> money(cost.subtract(deposit));
        });
        boolean canCancel = state == ReservationStatus.PENDING || state == ReservationStatus.CONFIRMED;
        actions.setVisible(canCancel);
        actions.setManaged(canCancel);
    }

    @FXML private void cancel() { onCancel.accept(reservation); }

    private String money(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f EGP", amount);
    }
}
