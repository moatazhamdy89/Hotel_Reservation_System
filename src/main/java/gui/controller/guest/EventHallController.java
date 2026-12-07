package gui.controller.guest;

import com.hotel.manager.EventBookingManager;
import com.hotel.model.EventBooking;
import com.hotel.model.EventHall;
import com.hotel.model.Guest;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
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
    @FXML private StackPane selectedImage;
    @FXML private Label hallName, hallLocation, hallCapacity, rentalPrice;
    @FXML private Label summaryRental, summaryDeposit, summaryRemaining, message;
    @FXML private DatePicker eventDate;
    @FXML private TextField startTime, endTime;

    public void setPageContext(BorderPane root, Guest currentGuest) {
        guestRoot = root;
        guest = currentGuest;
        try {
            var halls = manager.findAllHalls();
            hallCount.setText(halls.size() + " event halls available");
            for (EventHall item : halls) hallsContainer.getChildren().add(card(item));
        } catch (Exception ex) {
            hallCount.setText("Could not load event halls.");
            ex.printStackTrace();
        }
    }

    private VBox card(EventHall item) {
        StackPane picture = picture(item, 300, 150);
        Label name = new Label(item.getHallName());
        name.getStyleClass().add("hall-name");
        name.setWrapText(true);
        Label location = new Label("Location: " + item.getLocation());
        Label capacity = new Label("Capacity: " + item.getMaxCapacity() + " guests");
        Label price = new Label("Rental Price: " + money(item.getRentalPrice()));
        price.getStyleClass().add("hall-price");
        Label deposit = new Label("Deposit (20%): " + money(EventBooking.calculateDeposit(item)));
        Button book = new Button("Book Now");
        book.getStyleClass().add("hall-button");
        book.setMaxWidth(Double.MAX_VALUE);
        book.setOnAction(e -> openBookingForm(item));
        VBox details = new VBox(9, name, location, capacity, price, deposit, book);
        details.getStyleClass().add("hall-details");
        VBox card = new VBox(picture, details);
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
        var url = getClass().getResource("/images/events/hall_" + item.getHallId() + ".jpg");
        if (url == null) url = getClass().getResource("/images/events/default.jpg");
        if (url != null) {
            Image image = new Image(url.toExternalForm());
            if (!image.isError() && image.getWidth() > 0 && image.getHeight() > 0) {
                double w = Math.min(image.getWidth(), image.getHeight() * width / height);
                double h = Math.min(image.getHeight(), image.getWidth() * height / width);
                ImageView view = new ImageView(image);
                view.setViewport(new Rectangle2D((image.getWidth()-w)/2, (image.getHeight()-h)/2, w, h));
                view.setFitWidth(width);
                view.setFitHeight(height);
                pane.getChildren().add(view);
                return pane;
            }
        }
        pane.getChildren().add(new Label(item.getHallName()));
        return pane;
    }

    private void openBookingForm(EventHall item) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/guest/event-booking.fxml"));
            Node form = loader.load();
            EventHallController controller = loader.getController();
            controller.setBookingContext(guestRoot, guest, item);
            guestRoot.setCenter(form);
        } catch (IOException ex) {
            new Alert(Alert.AlertType.ERROR, "Could not open event booking form.").showAndWait();
            ex.printStackTrace();
        }
    }

    private void setBookingContext(BorderPane root, Guest currentGuest, EventHall selectedHall) {
        guestRoot = root;
        guest = currentGuest;
        hall = selectedHall;
        selectedImage.getChildren().setAll(picture(hall, 360, 200));
        hallName.setText(hall.getHallName());
        hallLocation.setText("Location: " + hall.getLocation());
        hallCapacity.setText("Capacity: " + hall.getMaxCapacity() + " guests");
        rentalPrice.setText(money(hall.getRentalPrice()));
        BigDecimal deposit = EventBooking.calculateDeposit(hall);
        summaryRental.setText(money(hall.getRentalPrice()));
        summaryDeposit.setText(money(deposit));
        summaryRemaining.setText(money(hall.getRentalPrice().subtract(deposit)));
    }

    @FXML
    private void continueToPayment() {
        try {
            if (guest == null) throw new IllegalArgumentException("Please log in first.");
            if (eventDate.getValue() == null) throw new IllegalArgumentException("Please select an event date.");
            LocalTime from = readTime(startTime);
            LocalTime to = readTime(endTime);
            LocalDateTime start = LocalDateTime.of(eventDate.getValue(), from);
            LocalDateTime end = LocalDateTime.of(eventDate.getValue(), to);
            if (!start.isAfter(LocalDateTime.now()))
                throw new IllegalArgumentException("Start date and time must be in the future.");
            if (!end.isAfter(start))
                throw new IllegalArgumentException("End time must be after start time on the same event date.");
            if (!manager.isHallAvailable(hall, start, end))
                throw new IllegalArgumentException("The selected hall is unavailable during this period.");

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/guest/payment.fxml"));
            Node paymentPage = loader.load();
            EventBooking booking = new EventBooking(hall, guest, start, end);
            if (!manager.addBooking(booking)) {
                message.setText("Booking could not be saved. Check availability.");
                return;
            }
            PaymentController payment = loader.getController();
            payment.setEventPaymentData(booking, this::returnToHalls);
            payment.setOnPaymentSuccess(this::returnToHalls);
            guestRoot.setCenter(paymentPage);
        } catch (Exception ex) {
            message.setText(ex.getMessage() == null ? "Something went wrong." : ex.getMessage());
            ex.printStackTrace();
        }
    }

    @FXML
    private void backToHalls() {
        returnToHalls();
    }

    private LocalTime readTime(TextField field) {
        if (field.getText() == null || field.getText().isBlank())
            throw new IllegalArgumentException("Please enter both start and end times.");
        try {
            return LocalTime.parse(field.getText().trim(), DateTimeFormatter.ofPattern("H:mm"));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Enter times in HH:mm format (for example, 18:00).");
        }
    }

    private void returnToHalls() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/guest/event-halls.fxml"));
            Node page = loader.load();
            EventHallController controller = loader.getController();
            controller.setPageContext(guestRoot, guest);
            guestRoot.setCenter(page);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private String money(BigDecimal amount) {
        if (amount == null) return "0.00 EGP";
        DecimalFormat format = new DecimalFormat("#,##0.00",
                DecimalFormatSymbols.getInstance(Locale.US));
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount) + " EGP";
    }
}
