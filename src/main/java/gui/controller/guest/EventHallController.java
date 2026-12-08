
package gui.controller.guest;

import com.hotel.manager.EventBookingManager;
import com.hotel.model.EventBooking;
import com.hotel.model.EventHall;
import com.hotel.model.Guest;
import gui.utils.CustomAlert;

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
import java.util.List;

public class EventHallController {

    private final EventBookingManager manager = new EventBookingManager();

    private BorderPane guestRoot;
    private Guest guest;
    private EventHall hall;

    @FXML private TilePane hallsContainer;
    @FXML private Label hallCount;
    @FXML private StackPane selectedImage;
    @FXML private Label hallName, hallLocation, hallCapacity, rentalPrice;
    @FXML private Label summaryRental, summaryDeposit, summaryRemaining, message;
    @FXML private DatePicker eventDate;
    @FXML private TextField startTime, endTime;

    public void setPageContext(BorderPane root, Guest guest) {
        guestRoot = root;
        this.guest = guest;

        try {
            List<EventHall> halls = manager.findAllHalls();
            hallsContainer.getChildren().clear();
            hallCount.setText(halls.size() + " event halls available");

            for (EventHall item : halls)
                hallsContainer.getChildren().add(createCard(item));

        } catch (Exception e) {
            hallCount.setText("Could not load event halls.");
        }
    }

    private VBox createCard(EventHall item) {
        Label name = new Label(item.getHallName());
        name.getStyleClass().add("hall-name");
        name.setWrapText(true);

        Label price = new Label("Rental Price: " + money(item.getRentalPrice()));
        price.getStyleClass().add("hall-price");

        Button book = new Button("Book Now");
        book.getStyleClass().add("hall-button");
        book.setMaxWidth(Double.MAX_VALUE);
        book.setOnAction(e -> openBookingForm(item));

        VBox details = new VBox(9, name,
                new Label("Location: " + item.getLocation()),
                new Label("Capacity: " + item.getMaxCapacity() + " guests"),
                price,
                new Label("Deposit (20%): " + money(EventBooking.calculateDeposit(item))),
                book);

        details.getStyleClass().add("hall-details");

        VBox card = new VBox(picture(item, 300, 150), details);
        card.getStyleClass().add("hall-card");
        card.setPrefWidth(300);
        card.setMaxWidth(300);

        return card;
    }

    private StackPane picture(EventHall item, double width, double height) {
        StackPane pane = new StackPane();
        pane.getStyleClass().add("hall-picture");
        pane.setMinSize(width, height);
        pane.setPrefSize(width, height);
        pane.setMaxSize(width, height);

        URL url = getClass().getResource("/images/events/hall_" + item.getHallId() + ".jpg");

        if (url == null)
            url = getClass().getResource("/images/events/default.jpg");

        if (url != null) {
            ImageView image = new ImageView(new Image(url.toExternalForm()));

            if (!image.getImage().isError()) {
                image.setFitWidth(width);
                image.setFitHeight(height);
                image.setPreserveRatio(true);
                pane.getChildren().add(image);
                return pane;
            }
        }

        pane.getChildren().add(new Label(item.getHallName()));
        return pane;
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
        selectedImage.getChildren().setAll(picture(hall, 360, 200));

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
            payment.setEventPaymentData(booking, () -> backToHalls());
            payment.setOnPaymentSuccess(() -> backToHalls());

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
