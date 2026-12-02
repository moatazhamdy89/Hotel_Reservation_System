
package gui.controller.guest;

import com.hotel.manager.EventBookingManager;
import com.hotel.model.EventBooking;
import com.hotel.model.EventHall;
import com.hotel.model.Guest;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.Modality;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class EventHallGUI {

    private final EventBookingManager manager =
            new EventBookingManager();

    private final String NAVY = "#102344";
    private final String GOLD = "#E6B75C";
    private final String CREAM = "#FCF7F3";

    public Node createPage(Guest guest) {

        Label title = new Label("Event Halls");

        title.setStyle(
                "-fx-font-size: 32px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: " + NAVY + ";"
        );

        Label subtitle = new Label(
                "Find the perfect venue for your special event."
        );

        subtitle.setStyle(
                "-fx-font-size: 15px;" +
                        "-fx-text-fill: #777777;"
        );

        // Event hall cards
        TilePane halls = new TilePane();

        halls.setHgap(20);
        halls.setVgap(20);
        halls.setPrefColumns(3);
        halls.setAlignment(Pos.TOP_LEFT);

        // Load halls from database
        for (EventHall hall : manager.findAllHalls()) {

            halls.getChildren().add(
                    createHallCard(hall, guest)
            );
        }

        if (halls.getChildren().isEmpty()) {
            halls.getChildren().add(
                    new Label("No event halls found.")
            );
        }

        VBox content = new VBox(
                15, title, subtitle, halls
        );

        content.setPadding(new Insets(25));

        content.setStyle(
                "-fx-background-color: " + CREAM + ";"
        );

        ScrollPane scrollPane = new ScrollPane(content);

        scrollPane.setFitToWidth(true);

        scrollPane.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        scrollPane.setStyle(
                "-fx-background-color: " + CREAM + ";"
        );

        return scrollPane;
    }

    // Create card for each hall
    private VBox createHallCard(EventHall hall,
                                Guest guest) {

        StackPane imageBox = new StackPane();

        imageBox.setPrefSize(270, 170);
        imageBox.setMinSize(270, 170);
        imageBox.setMaxSize(270, 170);

        imageBox.setStyle(
                "-fx-background-color: #DDD5C8;"
        );

        // Load hall image
        String imagePath = "/images/events/hall_"
                + hall.getHallId() + ".jpg";

        var url = getClass().getResource(imagePath);

        if (url == null) {

            url = getClass().getResource(
                    "/images/events/default.jpg"
            );
        }

        if (url != null) {

            ImageView imageView = new ImageView(
                    new Image(url.toExternalForm())
            );

            imageView.setFitWidth(270);
            imageView.setFitHeight(170);
            imageView.setPreserveRatio(false);

            imageBox.getChildren().add(imageView);

        } else {

            imageBox.getChildren().add(
                    new Label(hall.getHallName())
            );
        }

        // Hall name
        Label name = new Label(hall.getHallName());

        name.setStyle(
                "-fx-font-size: 21px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: " + NAVY + ";"
        );

        // Hall location
        Label location = new Label(
                "Location: " + hall.getLocation()
        );

        // Hall capacity
        Label capacity = new Label(
                "Capacity: " + hall.getMaxCapacity()
                        + " Guests"
        );

        // Hall price
        Label price = new Label(
                String.format("%,.2f EGP",
                        hall.getRentalPrice())
        );

        price.setStyle(
                "-fx-font-size: 20px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #A1844E;"
        );

        // Book Now button
        Button bookButton = new Button("Book Now");

        bookButton.setMaxWidth(Double.MAX_VALUE);

        bookButton.setStyle(
                "-fx-background-color: " + NAVY + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 14px;" +
                        "-fx-background-radius: 7;" +
                        "-fx-padding: 10;" +
                        "-fx-cursor: hand;"
        );

        bookButton.setOnAction(e ->
                openBookingForm(hall, guest, bookButton)
        );

        VBox details = new VBox(
                10, name, location,
                capacity, price, bookButton
        );

        details.setPadding(new Insets(15));

        VBox card = new VBox(imageBox, details);

        card.setPrefWidth(270);
        card.setMaxWidth(270);

        card.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 10;" +
                        "-fx-border-color: #E1D9CC;" +
                        "-fx-border-radius: 10;" +
                        "-fx-effect: dropshadow(" +
                        "gaussian, #00000018, 10, 0, 0, 3);"
        );

        return card;
    }

    // Open booking form
    private void openBookingForm(EventHall hall, Guest guest, Button sourceButton) {
        if (guest == null) {
            new Alert(Alert.AlertType.WARNING, "Please login first.").showAndWait();
            return;
        }
        Stage stage = new Stage();
        stage.setTitle("Reserve Your Event");
        stage.initOwner(sourceButton.getScene().getWindow());
        stage.initModality(Modality.WINDOW_MODAL);

        Label title = heading("Reserve Your Event", 26);
        StackPane picture = new StackPane();
        picture.setPrefSize(150, 105);
        picture.setMinSize(150, 105);
        picture.setStyle("-fx-background-color:#DDD5C8;");
        var url = getClass().getResource("/images/events/hall_" + hall.getHallId() + ".jpg");
        if (url == null) url = getClass().getResource("/images/events/default.jpg");
        if (url != null) {
            ImageView image = new ImageView(new Image(url.toExternalForm()));
            image.setFitWidth(150);
            image.setFitHeight(105);
            picture.getChildren().add(image);
        } else picture.getChildren().add(new Label(hall.getHallName()));
        BigDecimal rental = hall.getRentalPrice();
        Label price = heading(money(rental), 20);
        price.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#A1844E;");
        VBox info = new VBox(7, heading(hall.getHallName(), 21),
                new Label(hall.getLocation()),
                new Label("Maximum capacity: " + hall.getMaxCapacity() + " guests"), price);
        HBox header = new HBox(18, picture, info);
        header.setAlignment(Pos.CENTER_LEFT);

        DatePicker startDate = new DatePicker();
        DatePicker endDate = new DatePicker();
        ComboBox<String> startTime = timeBox();
        ComboBox<String> endTime = timeBox();
        TextField deposit = new TextField();
        deposit.setPromptText("Enter amount in EGP");
        GridPane schedule = new GridPane();
        schedule.setHgap(14);
        schedule.setVgap(12);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(50);
            col.setHgrow(Priority.ALWAYS);
            schedule.getColumnConstraints().add(col);
        }
        schedule.add(field("Start Date", startDate), 0, 0);
        schedule.add(field("Start Time", startTime), 1, 0);
        schedule.add(field("End Date", endDate), 0, 1);
        schedule.add(field("End Time", endTime), 1, 1);
        Label remaining = heading("—", 18);
        deposit.textProperty().addListener((obs, old, value) -> {
            try {
                remaining.setText(money(rental.subtract(readDeposit(deposit, rental))));
            } catch (Exception ex) { remaining.setText("—"); }
        });
        VBox summary = new VBox(10, heading("Booking Summary", 18),
                amountRow("Rental price", new Label(money(rental))),
                field("Deposit amount (EGP)", deposit),
                amountRow("Remaining after deposit", remaining));
        summary.setPadding(new Insets(16));
        summary.setStyle("-fx-background-color:white;-fx-background-radius:12;" +
                "-fx-border-color:#E1D9CC;-fx-border-radius:12;");
        Label message = new Label();
        message.setWrapText(true);
        Label note = new Label("Booking remains pending until the deposit is paid and the booking is confirmed.");
        note.setWrapText(true);
        note.setStyle("-fx-text-fill:#687180;");
        Button check = actionButton("Check Availability", GOLD, NAVY);
        Button submit = actionButton("Submit Booking", NAVY, "white");
        check.setOnAction(e -> {
            try {
                LocalDateTime start = readDateTime(startDate, startTime);
                LocalDateTime end = readDateTime(endDate, endTime);
                validatePeriod(start, end);
                boolean available = manager.isHallAvailable(hall, start, end);
                feedback(message, available ? "Hall is available!" : "Hall is not available.", available);
            } catch (Exception ex) { feedback(message, ex.getMessage(), false); }
        });
        submit.setOnAction(e -> {
            try {
                LocalDateTime start = readDateTime(startDate, startTime);
                LocalDateTime end = readDateTime(endDate, endTime);
                validatePeriod(start, end);
                BigDecimal amount = readDeposit(deposit, rental);
                EventBooking booking = new EventBooking(hall, guest, start, end, amount);
                if (!manager.addBooking(booking)) {
                    feedback(message, "Booking could not be saved. Please check availability again.", false);
                    return;
                }
                submit.setDisable(true);
                showBookingSuccess(stage, booking, hall, start, end, rental, amount);
                stage.close();
            } catch (Exception ex) { feedback(message, ex.getMessage(), false); }
        });
        HBox buttons = new HBox(12, check, submit);
        HBox.setHgrow(check, Priority.ALWAYS);
        HBox.setHgrow(submit, Priority.ALWAYS);
        VBox root = new VBox(16, title, header, new Separator(),
                heading("Event Schedule", 18), schedule, summary, buttons, message, note);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:" + CREAM + ";");
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        stage.setScene(new Scene(scroll, 590, 690));
        stage.show();
    }

    private void showBookingSuccess(Stage owner, EventBooking booking, EventHall hall,
                                    LocalDateTime start, LocalDateTime end,
                                    BigDecimal rental, BigDecimal deposit) {
        java.time.format.DateTimeFormatter format = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", java.util.Locale.ENGLISH);
        showEliteSuccess(owner, "Event Booking Created!", "Your event reservation was created successfully.",
                "Booking ID: #" + booking.getBookingId() + "\nHall: " + hall.getHallName()
                        + "\nStart: " + start.format(format) + "\nEnd: " + end.format(format)
                        + "\nTotal: " + money(rental) + "\nRequired deposit: " + money(deposit)
                        + "\nRemaining after deposit: " + money(rental.subtract(deposit)) + "\nStatus: " + booking.getStatus(),
                "Deposit payment is still required to confirm your reservation.");
    }

    private void showEliteSuccess(Stage owner, String title, String subtitle, String details, String note) {
        Stage dialog = new Stage(javafx.stage.StageStyle.TRANSPARENT);
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        Label crown = new Label("♛");
        crown.setStyle("-fx-font-size:36px;-fx-text-fill:#B38D42;");
        Label brand = new Label("Elite Hotel");
        brand.setStyle("-fx-font-family:Georgia;-fx-font-size:25px;-fx-font-style:italic;-fx-font-weight:bold;-fx-text-fill:#102344;");
        Region line = new Region();
        line.setMinHeight(1); line.setMaxHeight(1);
        line.setStyle("-fx-background-color:#D6B875;");
        Label tick = new Label("✓");
        tick.setAlignment(Pos.CENTER); tick.setMinSize(62,62); tick.setMaxSize(62,62);
        tick.setStyle("-fx-background-color:#F4E8CA;-fx-background-radius:50;-fx-border-color:#C9A65C;-fx-border-radius:50;-fx-font-size:34px;-fx-text-fill:#B38D42;");
        Label heading = new Label(title);
        heading.setStyle("-fx-font-family:Georgia;-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#102344;");
        Label message = successText(subtitle);
        Label info = successText(details);
        Label reminder = successText(note);
        Button done = new Button("Done");
        done.setMaxWidth(Double.MAX_VALUE); done.setPrefHeight(42);
        done.setStyle("-fx-background-color:#102344;-fx-background-radius:8;-fx-text-fill:#E6B75C;-fx-font-weight:bold;-fx-cursor:hand;");
        done.setOnAction(e -> dialog.close());
        Label footer = successText("Exceptional stays. Unforgettable experiences.");
        footer.setStyle("-fx-font-size:10px;-fx-font-style:italic;-fx-text-fill:#93897A;");
        VBox body = new VBox(12,crown,brand,line,tick,heading,message,info,reminder,done,footer);
        body.setAlignment(Pos.CENTER); body.setPadding(new Insets(24));
        body.setPrefWidth(390);
        body.setStyle("-fx-background-color:#FCF9F1;-fx-background-radius:20;-fx-border-color:#D6B875;-fx-border-radius:20;");
        StackPane shell = new StackPane(body); shell.setPadding(new Insets(12));
        shell.setStyle("-fx-background-color:transparent;");
        body.setEffect(new javafx.scene.effect.DropShadow(12, javafx.scene.paint.Color.rgb(0,0,0,0.22)));
        Scene scene = new Scene(shell); scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
        dialog.setScene(scene); dialog.sizeToScene(); dialog.showAndWait();
    }

    private Label successText(String value) {
        Label label = new Label(value); label.setWrapText(true);
        label.setMaxWidth(340); label.setAlignment(Pos.CENTER);
        label.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        label.setStyle("-fx-font-size:13px;-fx-text-fill:#716C65;");
        return label;
    }

    private Label heading(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size:" + size + "px;-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";");
        return label;
    }

    private VBox field(String text, Control control) {
        control.setMaxWidth(Double.MAX_VALUE);
        control.setPrefHeight(40);
        Label label = new Label(text);
        label.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-weight:bold;");
        return new VBox(6, label, control);
    }

    private HBox amountRow(String text, Label value) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(8, new Label(text), spacer, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Button actionButton(String text, String background, String foreground) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(43);
        button.setStyle("-fx-background-color:" + background + ";-fx-text-fill:" + foreground +
                ";-fx-font-weight:bold;-fx-background-radius:8;-fx-cursor:hand;");
        return button;
    }

    private ComboBox<String> timeBox() {
        ComboBox<String> box = new ComboBox<>();
        for (int h = 0; h < 24; h++) {
            for (int m = 0; m < 60; m += 15) {
                box.getItems().add(String.format(java.util.Locale.ROOT, "%02d:%02d", h, m));
            }
        }
        box.setEditable(true);
        box.setPromptText("HH:mm");
        return box;
    }

    private LocalDateTime readDateTime(DatePicker date, ComboBox<String> time) {
        if (date.getValue() == null) throw new IllegalArgumentException("Please select a date.");
        try {
            return LocalDateTime.of(date.getValue(), LocalTime.parse(time.getEditor().getText().trim()));
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("Please enter a valid time (HH:mm).");
        }
    }

    private BigDecimal readDeposit(TextField field, BigDecimal rental) {
        BigDecimal amount;
        try { amount = new BigDecimal(field.getText().trim()).setScale(2, java.math.RoundingMode.UNNECESSARY); }
        catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException("Enter a valid deposit with up to two decimal places.");
        }
        if (amount.signum() < 0 || amount.compareTo(rental) > 0 || amount.precision() > 10)
            throw new IllegalArgumentException("Deposit must be between zero and the rental price, within the allowed amount limit.");
        return amount;
    }

    private String money(BigDecimal amount) {
        return String.format(java.util.Locale.US, "%,.2f EGP", amount);
    }

    private void feedback(Label label, String text, boolean success) {
        label.setText(text == null ? "Operation failed." : text);
        label.setStyle("-fx-text-fill:" + (success ? "#217A45" : "#B3261E") + ";");
    }

    // Validate event period
    private void validatePeriod(LocalDateTime start,
                                LocalDateTime end) {

        if (start.isBefore(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Start date must be in the future."
            );
        }

        if (!end.isAfter(start)) {

            throw new IllegalArgumentException(
                    "End date must be after start date."
            );
        }
    }
}
