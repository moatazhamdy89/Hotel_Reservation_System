package gui.controller.guest.components;

import com.hotel.model.EventBooking;
import com.hotel.model.EventHall;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.net.URL;
import java.math.BigDecimal;
import java.util.Locale;

public class EventHallCardController {
    @FXML private Label name, hallLocation, capacity, price, deposit, fallback;
    @FXML private ImageView image;
    private Runnable onBook;

    public void setHall(EventHall hall, Runnable onBook) {
        this.onBook = onBook;
        name.setText(hall.getHallName());
        hallLocation.setText("Location: " + hall.getLocation());
        capacity.setText("Capacity: " + hall.getMaxCapacity() + " guests");
        price.setText("Rental Price: " + money(hall.getRentalPrice()));
        deposit.setText("Deposit (20%): " + money(EventBooking.calculateDeposit(hall)));
        URL url = getClass().getResource("/images/events/hall_" + hall.getHallId() + ".jpg");
        if (url == null) url = getClass().getResource("/images/events/default.jpg");
        Image loaded = url == null ? null : new Image(url.toExternalForm());
        if (loaded != null && !loaded.isError()) image.setImage(loaded);
        else image.setVisible(false);
        fallback.setText(hall.getHallName());
        fallback.setVisible(image.getImage() == null);
    }

    @FXML private void book() { onBook.run(); }

    private String money(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f EGP", amount == null ? BigDecimal.ZERO : amount);
    }
}
