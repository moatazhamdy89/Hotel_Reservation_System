package gui.controller.guest;

import com.hotel.manager.ServiceOrderManager;
import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import gui.utils.CustomAlert;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Modality;
import java.util.Locale;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.time.LocalDate;
import java.util.List;
import java.text.DecimalFormat;

public class ServicesController {
    private final ServiceOrderManager manager = new ServiceOrderManager();
    private final ReservationManager reservations = new ReservationManager();
    private Guest guest;
    private Service service;
    private Stage stage;
    private final javafx.beans.property.IntegerProperty quantity = new javafx.beans.property.SimpleIntegerProperty(1);

    @FXML private TilePane cards;
    @FXML private Label status;
    private Label count, total, message, dateHint;
    private ComboBox<Reservation> stay;
    private ComboBox<LocalDate> date;
    private Button check, submit;

    public void setGuest(Guest currentGuest) {
        guest = currentGuest;
        loadServices();
    }

    private void loadServices() {
        status.setText("Loading activities...");
        cards.getChildren().clear();
        javafx.concurrent.Task<List<Service>> task = new javafx.concurrent.Task<>() {
            @Override protected List<Service> call() {
                return manager.findAvailableServices();
            }
        };
        task.setOnSucceeded(e -> {
            List<Service> services = task.getValue();
            status.setText(services.isEmpty() ? "No available activities." : services.size() + " activities available");
            for (Service item : services) cards.getChildren().add(card(item));
        });
        task.setOnFailed(e -> {
            status.setText("Could not load activities. Check the database connection.");
            task.getException().printStackTrace();
        });
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private VBox card(Service item) {
        StackPane picture = picture(item, 300, 150);
        Label description = new Label(item.getDescription() == null ? "" : item.getDescription());
        description.setWrapText(true);
        Button book = new Button("Book Service");
        book.getStyleClass().add("service-button");
        book.setOnAction(e -> openBooking(item, book));
        VBox details = new VBox(9, heading(item.getServiceName(), 21), description,
                new Label("Every " + item.getServiceDay() + (item.getStartTime() == null ? "" : " | " + item.getStartTime())),
                heading(money(item.getPrice()) + " / unit", 18), book);
        details.getStyleClass().add("service-details");
        VBox card = new VBox(picture, details);
        card.getStyleClass().add("service-card");
        card.setPrefWidth(300);
        card.setMaxWidth(300);
        return card;
    }

    private StackPane picture(Service item, double width, double height) {
        StackPane pane = new StackPane();
        pane.setPrefSize(width, height); pane.setMinSize(width, height); pane.setMaxSize(width, height);
        pane.getStyleClass().add("service-picture");
        String name = item.getServiceName().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        var url = getClass().getResource("/images/services/" + name + ".jpg");
        if (url == null) url = getClass().getResource("/images/services/service_" + item.getServiceId() + ".jpg");
        if (url == null) url = getClass().getResource("/images/services/default.jpg");
        if (url != null) {
            Image image = new Image(url.toExternalForm());
            if (!image.isError() && image.getWidth() > 0 && image.getHeight() > 0) {
                double w = Math.min(image.getWidth(), image.getHeight() * width / height);
                double h = Math.min(image.getHeight(), image.getWidth() * height / width);
                ImageView view = new ImageView(image);
                view.setViewport(new Rectangle2D((image.getWidth()-w)/2, (image.getHeight()-h)/2, w, h));
                view.setFitWidth(width); view.setFitHeight(height);
                pane.getChildren().add(view); return pane;
            }
        }
        pane.getChildren().add(heading(item.getServiceName(), 18));
        return pane;
    }

    private void openBooking(Service item, Button owner) {
        if (guest == null) {
            new Alert(Alert.AlertType.WARNING, "Please login first.").showAndWait();
            return;
        }
        try {
            ServicesController controller = new ServicesController();
            ScrollPane root = controller.buildBookingForm(item);
            Stage dialog = new Stage();
            dialog.initOwner(owner.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("Reserve Your Activity");
            controller.setBookingContext(item, guest, dialog);
            dialog.setScene(new Scene(root, 610, 760));
            dialog.setMaxHeight(javafx.stage.Screen.getPrimary().getVisualBounds().getHeight());
            dialog.show();
        } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, "Could not open activity booking.").showAndWait();
            ex.printStackTrace();
        }
    }

    private ScrollPane buildBookingForm(Service item) {
        stay = new ComboBox<>();
        stay.setPromptText("Select your room reservation");
        stay.setMaxWidth(Double.MAX_VALUE);
        stay.setPrefHeight(40);
        date = new ComboBox<>();
        date.setPromptText("Select a room reservation first");
        date.setMaxWidth(Double.MAX_VALUE);
        date.setPrefHeight(40);
        date.setDisable(true);
        count = new Label("1");
        total = new Label("—");
        total.getStyleClass().add("summary-total");
        message = new Label();
        message.setWrapText(true);
        dateHint = new Label();
        dateHint.setWrapText(true);
        dateHint.setMaxWidth(Double.MAX_VALUE);
        dateHint.setVisible(false);
        dateHint.getStyleClass().add("date-hint");
        check = new Button("Check Availability");
        check.getStyleClass().add("check-button");
        check.setMaxWidth(Double.MAX_VALUE);
        check.setDisable(true);
        check.setOnAction(e -> checkAvailability());
        submit = new Button("Confirm Booking");
        submit.getStyleClass().add("service-button");
        submit.setMaxWidth(Double.MAX_VALUE);
        submit.setDisable(true);
        submit.setOnAction(e -> confirmBooking());

        Button minus = new Button("−");
        Button plus = new Button("+");
        minus.getStyleClass().add("step-button");
        plus.getStyleClass().add("step-button");
        minus.setOnAction(e -> decrease());
        plus.setOnAction(e -> increase());
        HBox stepper = new HBox(15, minus, count, plus);
        stepper.setAlignment(Pos.CENTER);
        stepper.getStyleClass().add("stepper");
        VBox dateField = new VBox(6, heading("Activity Date", 14), date);
        VBox quantityField = new VBox(6, heading("Quantity", 14), stepper);
        HBox fields = new HBox(14, dateField, quantityField);
        HBox.setHgrow(dateField, Priority.ALWAYS);
        HBox.setHgrow(quantityField, Priority.ALWAYS);

        Label name = heading(item.getServiceName(), 28);
        Label schedule = new Label("Every " + item.getServiceDay() + " | " + item.getStartTime());
        Label price = heading(money(item.getPrice()) + " / unit", 22);
        price.getStyleClass().add("booking-price");
        VBox header = new VBox(7, new Label("ELITE HOTEL EXPERIENCES"), name, schedule, price);
        Label summaryTitle = heading("Booking Summary", 19);
        summaryTitle.getStyleClass().add("summary-title");
        VBox summary = new VBox(12, summaryTitle, new Separator(),
                new HBox(10, new Label("Total Amount"), new Region(), total));
        summary.getStyleClass().add("booking-summary");
        HBox totalRow = (HBox) summary.getChildren().get(2);
        HBox.setHgrow(totalRow.getChildren().get(1), Priority.ALWAYS);
        VBox root = new VBox(16, picture(item, 540, 200), header, new Separator(),
                heading("Plan your experience", 20), new VBox(6, heading("Room Reservation", 14), stay),
                fields, dateHint, summary, check, submit, message);
        root.getStyleClass().add("booking-page");
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStylesheets().add(getClass().getResource("/css/guest.css").toExternalForm());
        return scroll;
    }

    private void setBookingContext(Service item, Guest currentGuest, Stage dialog) {
        service = item;
        guest = currentGuest;
        stage = dialog;
        stay.setConverter(new StringConverter<>() {
            public String toString(Reservation r) {
                return r == null ? "" : "#" + r.getReservationId() + " | " + r.getCheckInDate() + " to " + r.getCheckOutDate();
            }
            public Reservation fromString(String text) { return null; }
        });
        dateHint.managedProperty().bind(dateHint.visibleProperty());
        count.textProperty().bind(quantity.asString());
        stay.valueProperty().addListener((o,a,b) -> loadDates());
        date.valueProperty().addListener((o,a,b) -> {check.setDisable(b==null); submit.setDisable(true);});
        quantity.addListener((o,a,b) -> {updateTotal(); submit.setDisable(true);});
        try {
            stay.getItems().setAll(reservations.findAllReservations().stream()
                    .filter(r -> r.getGuest()!=null && r.getGuest().getUserID()==guest.getUserID())
                    .filter(r -> r.getStatus()==ReservationStatus.CONFIRMED || r.getStatus()==ReservationStatus.CHECKED_IN)
                    .filter(r -> r.getCheckOutDate()!=null && r.getCheckOutDate().isAfter(LocalDate.now())).toList());
            if (stay.getItems().isEmpty())
                message.setText("You need a confirmed or checked-in room reservation to book an activity.");
            else stay.getSelectionModel().selectFirst();
            updateTotal();
        } catch(Exception ex) {
            message.setText("Could not load reservations: " + ex.getMessage());
        }
    }

    private void updateTotal() {
        try { total.setText(money(manager.calculateServiceTotal(service.getServiceId(), quantity.get()))); }
        catch (Exception ex) { total.setText("Price unavailable"); }
    }

    private void loadDates() {
        date.getItems().clear();
        date.setValue(null);
        submit.setDisable(true);
        check.setDisable(true);
        date.setDisable(true);
        date.setPromptText("Select a room reservation first");
        dateHint.setVisible(false);
        message.setText("");
        if (stay.getValue()==null) return;
        try {
            date.getItems().setAll(manager.getAvailableDates(stay.getValue().getReservationId(),service.getServiceId()));
            if (date.getItems().isEmpty()) {
                date.setPromptText("No available dates");
                String day = service.getServiceDay().getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH);
                dateHint.setText(service.getServiceName() + " takes place every " + day
                        + ". There are no bookable dates during your selected stay ("
                        + stay.getValue().getCheckInDate() + " to " + stay.getValue().getCheckOutDate()
                        + "). Please select another room reservation.");
                dateHint.setVisible(true);
            } else {
                date.setPromptText("Select available date");
                date.setDisable(false);
                date.getSelectionModel().selectFirst();
            }
        } catch (Exception ex) {
            date.setPromptText("Dates unavailable");
            dateHint.setText("Could not load activity dates. Please check the database connection or select another reservation.");
            dateHint.setVisible(true);
        }
    }

    private void decrease() { quantity.set(Math.max(1, quantity.get()-1)); }
    private void increase() { quantity.set(Math.min(100, quantity.get()+1)); }

    private void checkAvailability() {
        try {
            boolean ok = stay.getValue()!=null && date.getValue()!=null
                    && manager.getAvailableDates(stay.getValue().getReservationId(),service.getServiceId()).contains(date.getValue());
            if (ok) {
                ServiceOrder order = manager.findOrderByReservationId(stay.getValue().getReservationId());
                if (order!=null) for (ServiceOrderItem item:order.getItems()) {
                    if (item.getService().getServiceId()==service.getServiceId() && !date.getValue().equals(item.getScheduledDate())) {
                        ok=false; break;
                    }
                }
            }
            submit.setDisable(!ok);
            message.setText(ok ? "Selected date is available for your stay." : "Date unavailable or activity already booked for another date.");
            message.setStyle(ok ? "-fx-text-fill:#287348;" : "-fx-text-fill:#A53030;");
        } catch(Exception ex) {
            submit.setDisable(true);
            message.setText("Availability check failed: " + ex.getMessage());
        }
    }

    private void confirmBooking() {
        submit.setDisable(true);
        try {
            if (!manager.bookService(stay.getValue().getReservationId(),service.getServiceId(),quantity.get(),date.getValue())) {
                message.setText("Booking failed. Check availability again.");
                return;
            }
            showSuccess();
            stage.close();
        } catch(Exception ex) { message.setText("Booking failed: " + ex.getMessage()); }
    }

    private void showSuccess() {
        CustomAlert.success(stage, "Activity Booked!",
                "Your activity reservation was created successfully.\n\n"
                        + "Activity: " + service.getServiceName()
                        + "\nReservation ID: #" + stay.getValue().getReservationId()
                        + "\nDate: " + date.getValue() + " | " + service.getStartTime()
                        + "\nQuantity: " + quantity.get()
                        + "\nTotal: " + total.getText()
                        + "\n\nNo payment was collected. Thank you for choosing Elite Hotel!",
                "Done");
    }

    private String money(java.math.BigDecimal amount) {
        return new DecimalFormat("#,##0.##", java.text.DecimalFormatSymbols.getInstance(Locale.US)).format(amount) + " EGP";
    }
    private Label heading(String text, int size) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size:" + size + "px;-fx-font-weight:bold;-fx-text-fill:#102344;");
        return label;
    }
}
