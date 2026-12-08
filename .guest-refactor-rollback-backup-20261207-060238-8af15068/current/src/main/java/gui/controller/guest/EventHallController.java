
package gui.controller.guest;

import com.hotel.manager.EventBookingManager;
import com.hotel.model.EventBooking;
import com.hotel.model.EventHall;
import com.hotel.model.Guest;
import gui.utils.CustomAlert;
import gui.controller.guest.components.EventHallCardController;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class EventHallController {

    private final EventBookingManager manager = new EventBookingManager();

    private BorderPane guestRoot;
    private Guest guest;
    private EventHall hall;

    @FXML private TilePane hallsContainer;
    @FXML private Label hallCount;
    @FXML private ImageView selectedHallImage;
    @FXML private Label selectedHallFallback;
    @FXML private Label hallName, hallLocation, hallCapacity, rentalPrice;
    @FXML private Label summaryRental, summaryDeposit, summaryRemaining, message;
    @FXML private DatePicker eventDate;
    @FXML private TextField startTime, endTime;

    public void setPageContext(BorderPane root, Guest guest) {
        guestRoot = root;
        this.guest = guest;

        try {
            var halls = manager.findAllHalls();
            hallsContainer.getChildren().clear();
            hallCount.setText(halls.size() + " event halls available");

            for (EventHall item : halls) {
                FXMLLoader cardLoader = new FXMLLoader(getClass().getResource(
                        "/fxml/guest/components/event-hall-card.fxml"));
                hallsContainer.getChildren().add(cardLoader.load());
                EventHallCardController card = cardLoader.getController();
                card.setHall(item, () -> openBookingForm(item));
            }

        } catch (Exception e) {
            hallCount.setText("Could not load event halls.");
        }
    }

    private void openBookingForm(EventHall item) {
        try {
            FXMLLoader loader = loader("event-booking");
            Node page = loader.load();

            EventHallController controller = loader.getController();
            controller.guestRoot = guestRoot;
            controller.guest = guest;
            controller.hall = item;
            controller.showHallDetails();

            guestRoot.setCenter(page);

        } catch (Exception e) {
            showError("Could not open booking form.");
        }
    }

    private void showHallDetails() {
        URL url = getClass().getResource("/images/events/hall_" + hall.getHallId() + ".jpg");
        if (url == null) url = getClass().getResource("/images/events/default.jpg");
        Image loaded = url == null ? null : new Image(url.toExternalForm());
        selectedHallImage.setImage(loaded != null && !loaded.isError() ? loaded : null);
        selectedHallImage.setVisible(selectedHallImage.getImage() != null);
        selectedHallFallback.setText(hall.getHallName());
        selectedHallFallback.setVisible(selectedHallImage.getImage() == null);

        hallName.setText(hall.getHallName());
        hallLocation.setText("Location: " + hall.getLocation());
        hallCapacity.setText("Capacity: " + hall.getMaxCapacity() + " guests");

        BigDecimal price = hall.getRentalPrice();
        BigDecimal deposit = EventBooking.calculateDeposit(hall);

        rentalPrice.setText(money(price));
        summaryRental.setText(money(price));
        summaryDeposit.setText(money(deposit));
        summaryRemaining.setText(money(price.subtract(deposit)));
    }

    @FXML
    private void continueToPayment() {
        try {
            if (guest == null)
                throw new IllegalArgumentException("Please log in first.");

            if (eventDate.getValue() == null)
                throw new IllegalArgumentException("Select an event date.");

            LocalDateTime start = LocalDateTime.of(eventDate.getValue(), readTime(startTime));
            LocalDateTime end = LocalDateTime.of(eventDate.getValue(), readTime(endTime));

            if (!start.isAfter(LocalDateTime.now()))
                throw new IllegalArgumentException("Start time must be in the future.");

            if (!end.isAfter(start))
                throw new IllegalArgumentException("End time must be after start time.");

            if (!manager.isHallAvailable(hall, start, end))
                throw new IllegalArgumentException("Hall is unavailable.");

            FXMLLoader loader = loader("payment");
            Node page = loader.load();

            EventBooking booking = new EventBooking(hall, guest, start, end);

            if (!manager.addBooking(booking))
                throw new IllegalArgumentException("Booking could not be saved.");

            PaymentController payment = loader.getController();
            payment.setEventPaymentData(booking, this::backToHalls);
            payment.setOnPaymentSuccess(this::backToHalls);

            guestRoot.setCenter(page);

        } catch (Exception e) {
            message.setText(e.getMessage() == null ? "Something went wrong." : e.getMessage());
        }
    }

    private LocalTime readTime(TextField field) {
        try {
            return LocalTime.parse(field.getText().trim(),
                    DateTimeFormatter.ofPattern("H:mm"));
        } catch (Exception e) {
            throw new IllegalArgumentException("Enter time in HH:mm format.");
        }
    }

    @FXML
    private void backToHalls() {
        try {
            FXMLLoader loader = loader("event-halls");
            Node page = loader.load();

            EventHallController controller = loader.getController();
            controller.setPageContext(guestRoot, guest);

            guestRoot.setCenter(page);

        } catch (Exception e) {
            showError("Could not open event halls.");
        }
    }

    private FXMLLoader loader(String page) {
        return new FXMLLoader(getClass().getResource("/fxml/guest/" + page + ".fxml"));
    }

    private String money(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f EGP",
                amount == null ? BigDecimal.ZERO : amount);
    }

    private void showError(String message) {
        CustomAlert.error(guestRoot.getScene().getWindow(), "Error", message);
    }
}
