package gui.controller.guest;

import com.hotel.manager.ServiceOrderManager;
import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.time.LocalDate;
import java.util.List;

public class ServicesGUI {
    private final ServiceOrderManager manager = new ServiceOrderManager();
    private final ReservationManager reservations = new ReservationManager();
    private static final String NAVY = "#102344", GOLD = "#E6B75C", CREAM = "#FCF7F3";

    public Node createPage(Guest guest) {
        VBox content = new VBox(18, heading("Hotel Services", 30),
                new Label("Explore our activities and book during your stay."));
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color:" + CREAM);
        TilePane cards = new TilePane();
        cards.setHgap(16); cards.setVgap(16); cards.setPrefColumns(2);
        cards.setAlignment(Pos.TOP_LEFT);
        List<Service> services = manager.findAvailableServices();
        for (Service service : services) cards.getChildren().add(card(service, guest));
        if (services.isEmpty()) content.getChildren().add(new Label("No available services."));
        content.getChildren().add(cards);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private VBox card(Service service, Guest guest) {
        StackPane picture = new StackPane();
        picture.setPrefSize(300, 150); picture.setMinHeight(150); picture.setMaxHeight(150);
        picture.setStyle("-fx-background-color:#E9DFD1;");
        var url = getClass().getResource("/images/services/service_" + service.getServiceId() + ".jpg");
        if (url == null) url = getClass().getResource("/images/services/default.jpg");
        if (url != null) {
            ImageView image = new ImageView(new Image(url.toExternalForm()));
            image.setFitWidth(300); image.setFitHeight(150);
            picture.getChildren().add(image);
        } else picture.getChildren().add(heading(service.getServiceName(), 20));
        Label description = new Label(service.getDescription() == null ? "" : service.getDescription());
        description.setWrapText(true);
        Button book = button("Book Service", NAVY, "white");
        book.setOnAction(e -> openBooking(service, guest, book));
        VBox details = new VBox(9, heading(service.getServiceName(), 21), description,
                new Label("Every " + service.getServiceDay() + (service.getStartTime() == null ? "" : " | " + service.getStartTime())),
                heading(service.getPrice().toPlainString() + " EGP / unit", 18), book);
        details.setPadding(new Insets(15));
        VBox card = new VBox(picture, details);
        card.setPrefWidth(300); card.setMaxWidth(300);
        card.setStyle("-fx-background-color:white;-fx-background-radius:10;-fx-border-color:#E1D9CC;-fx-border-radius:10;");
        return card;
    }

    private void openBooking(Service service, Guest guest, Button owner) {
        if (guest == null) { alert("Please login first."); return; }
        try {
            List<Reservation> stays = reservations.findAllReservations().stream()
                    .filter(r -> r.getGuest() != null && r.getGuest().getUserID() == guest.getUserID())
                    .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN)
                    .filter(r -> r.getCheckOutDate() != null && r.getCheckOutDate().isAfter(LocalDate.now()))
                    .toList();
            if (stays.isEmpty()) { alert("You need a confirmed or checked-in room reservation."); return; }
            Dialog<Void> dialog = new Dialog<>();
            dialog.initOwner(owner.getScene().getWindow());
            dialog.setTitle("Book Service");
            ComboBox<Reservation> stay = new ComboBox<>();
            stay.getItems().setAll(stays);
            stay.setConverter(new StringConverter<Reservation>() {
                public String toString(Reservation r) { return r == null ? "" : "#" + r.getReservationId() + " | " + r.getCheckInDate() + " to " + r.getCheckOutDate(); }
                public Reservation fromString(String s) { return null; }
            });
            ComboBox<LocalDate> date = new ComboBox<>();
            Spinner<Integer> quantity = new Spinner<>(1, 100, 1);
            Label total = heading("", 20);
            Label message = new Label(); message.setWrapText(true);
            Button submit = button("Submit Booking", NAVY, "white");
            stay.setMaxWidth(Double.MAX_VALUE); date.setMaxWidth(Double.MAX_VALUE); quantity.setMaxWidth(Double.MAX_VALUE);
            Runnable loadDates = () -> {
                date.getItems().clear(); date.setValue(null); submit.setDisable(true);
                try {
                    date.getItems().setAll(manager.getAvailableDates(stay.getValue().getReservationId(), service.getServiceId()));
                    if (!date.getItems().isEmpty()) date.getSelectionModel().selectFirst();
                    message.setText(date.getItems().isEmpty() ? "No service dates during this stay." : "");
                } catch (Exception ex) { message.setText("Could not load dates: " + ex.getMessage()); }
            };
            Runnable updateTotal = () -> {
                try { total.setText(manager.calculateServiceTotal(service.getServiceId(), quantity.getValue()).toPlainString() + " EGP"); }
                catch (Exception ex) { total.setText("Price unavailable"); }
            };
            date.valueProperty().addListener((o,a,b) -> submit.setDisable(b == null));
            stay.valueProperty().addListener((o,a,b) -> { if (b != null) loadDates.run(); });
            quantity.valueProperty().addListener((o,a,b) -> updateTotal.run());
            stay.getSelectionModel().selectFirst(); updateTotal.run();
            submit.setOnAction(e -> {
                try {
                    if (stay.getValue() == null || date.getValue() == null) return;
                    if (manager.bookService(stay.getValue().getReservationId(), service.getServiceId(), quantity.getValue(), date.getValue())) {
                        submit.setDisable(true);
                        Alert success = new Alert(Alert.AlertType.INFORMATION, "Service booked successfully. No payment was collected.");
                        success.initOwner(dialog.getDialogPane().getScene().getWindow());
                        success.showAndWait(); dialog.close();
                    } else message.setText("Booking failed. Please check availability again.");
                } catch (Exception ex) { message.setText("Booking failed: " + ex.getMessage()); }
            });
            VBox form = new VBox(12, heading(service.getServiceName(), 25),
                    new Label("Select your room reservation"), stay,
                    new Label("Available date"), date,
                    new Label("Quantity"), quantity,
                    new Separator(), new Label("Total price"), total, submit, message);
            form.setPadding(new Insets(22)); form.setPrefWidth(440);
            form.setStyle("-fx-background-color:" + CREAM);
            dialog.getDialogPane().setContent(form);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();
        } catch (Exception ex) { alert("Could not open booking: " + ex.getMessage()); }
    }

    private Label heading(String text, int size) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size:" + size + "px;-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";");
        return label;
    }
    private Button button(String text, String background, String foreground) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setStyle("-fx-background-color:" + background + ";-fx-text-fill:" + foreground + ";-fx-padding:11;-fx-background-radius:8;-fx-cursor:hand;");
        return button;
    }
    private void alert(String message) { new Alert(Alert.AlertType.WARNING, message).showAndWait(); }
}
