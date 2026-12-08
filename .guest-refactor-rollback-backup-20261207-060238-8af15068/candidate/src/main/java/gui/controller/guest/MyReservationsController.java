package gui.controller.guest;

import com.hotel.enums.ReservationStatus;
import com.hotel.manager.ReservationManager;
import com.hotel.model.Guest;
import com.hotel.model.Reservation;

import gui.utils.CustomAlert;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MyReservationsController {

    @FXML private ToggleGroup filterGroup;
    @FXML private ToggleButton allFilter, upcomingFilter,
            completedFilter, cancelledFilter;
    @FXML private Button refreshButton, browseRoomsButton;
    @FXML private Label reservationCountLabel, emptyMessageLabel, errorLabel;
    @FXML private VBox reservationsContainer, loadingContainer, emptyContainer;

    private final ReservationManager manager = new ReservationManager();
    private List<Reservation> reservations = new ArrayList<>();

    private Guest currentGuest;
    private Runnable onBrowseRooms;
    private boolean loading;

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    @FXML
    public void initialize() {
        allFilter.setSelected(true);

        filterGroup.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null && old != null)
                old.setSelected(true);
            else if (!loading)
                displayReservations();
        });

        refreshButton.setOnAction(e -> loadReservations());

        browseRoomsButton.setOnAction(e -> {
            if (onBrowseRooms != null)
                onBrowseRooms.run();
        });
    }

    public void setGuestData(Guest guest, Runnable onBrowseRooms) {
        this.currentGuest = guest;
        this.onBrowseRooms = onBrowseRooms;
        loadReservations();
    }

    private void loadReservations() {
        if (currentGuest == null || loading) return;

        int guestId = currentGuest.getUserID();

        runTask(() -> {
            List<Reservation> result = new ArrayList<>();
            for (Reservation r : manager.findAllReservations()) {
                if (r.getGuest() != null && r.getGuest().getUserID() == guestId)
                    result.add(r);
            }
            result.sort((a, b) -> Integer.compare(b.getReservationId(), a.getReservationId()));
            return result;
        }, result -> {
            reservations = result;
            displayReservations();
        });
    }

    private void displayReservations() {
        reservationsContainer.getChildren().clear();

        List<Reservation> filtered = new ArrayList<>();
        for (Reservation r : reservations) {
            if (matchesFilter(r))
                filtered.add(r);
        }

        reservationCountLabel.setText(filtered.size() + " Reservations");

        setVisible(emptyContainer, filtered.isEmpty());
        setVisible(browseRoomsButton, allFilter.isSelected());

        emptyMessageLabel.setText(allFilter.isSelected()
                ? "You don't have any reservations yet."
                : "No reservations match this filter.");

        for (Reservation r : filtered)
            reservationsContainer.getChildren().add(createCard(r));
    }

    private boolean matchesFilter(Reservation r) {
        ReservationStatus status = r.getStatus();

        if (upcomingFilter.isSelected())
            return (status == ReservationStatus.PENDING
                    || status == ReservationStatus.CONFIRMED)
                    && !r.getCheckInDate().isBefore(LocalDate.now());

        if (completedFilter.isSelected())
            return status == ReservationStatus.CHECKED_OUT;

        if (cancelledFilter.isSelected())
            return status == ReservationStatus.CANCELLED;

        return true;
    }

    private VBox createCard(Reservation r) {
        String roomType = r.getRoom().getClass().getSimpleName()
                .replace("Room", "");

        String accommodation = r.getAccommodation().getType()
                .name().replace("_", " ");

        ReservationStatus status = r.getStatus();

        Label statusLabel = label(status.name().replace("_", " "), "status-badge");
        statusLabel.getStyleClass().add("status-" +
                status.name().toLowerCase(Locale.ROOT).replace("_", "-"));

        ImageView image = new ImageView();
        java.net.URL imageUrl = getClass().getResource("/images/rooms/"
                + roomType.toLowerCase(Locale.ROOT) + ".jpg");

        if (imageUrl != null)
            image.setImage(new Image(imageUrl.toExternalForm()));

        image.setFitWidth(160);
        image.setFitHeight(120);
        image.setPreserveRatio(false);

        StackPane imageBox = new StackPane(image);
        imageBox.getStyleClass().add("card-room-image");

        VBox headerInfo = new VBox(8,
                label(roomType + " Room", "card-room-title"),
                label("Reservation #" + r.getReservationId()
                                + " | Room " + r.getRoom().getRoomNumber(),
                        "card-reservation-id"),
                label(accommodation, "card-accommodation"),
                statusLabel);

        HBox header = new HBox(20, imageBox, headerInfo);
        header.setAlignment(Pos.CENTER_LEFT);

        GridPane details = new GridPane();
        details.setHgap(30);
        details.setVgap(20);

        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            details.getColumnConstraints().add(column);
        }

        details.add(detail("Check-in",
                r.getCheckInDate().format(formatter)), 0, 0);

        details.add(detail("Check-out",
                r.getCheckOutDate().format(formatter)), 1, 0);

        details.add(detail("Duration",
                r.calculateNights() + " Night(s)"), 0, 1);

        VBox depositStatus = new VBox(6,
                label("Deposit Status", "detail-title"),
                label(r.isDepositPaid() ? "Paid" : "Not Paid",
                        r.isDepositPaid() ? "deposit-paid" : "deposit-unpaid"));

        details.add(depositStatus, 1, 1);

        BigDecimal total = r.calculateAccommodationCost();
        BigDecimal paid = r.isDepositPaid()
                ? r.getDepositAmount() : BigDecimal.ZERO;

        String remaining = switch (status) {
            case CANCELLED -> "Not Applicable";
            case CHECKED_OUT -> "See Final Invoice";
            default -> money(total.subtract(paid));
        };

        VBox prices = new VBox(12,
                priceRow("Total Stay Cost", money(total), "price-value"),
                priceRow("Deposit Paid", money(paid), "paid-price"),
                new Separator(),
                priceRow("Remaining Balance", remaining, "remaining-value"));

        prices.getStyleClass().add("price-summary");

        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_RIGHT);

        if (status == ReservationStatus.PENDING
                || status == ReservationStatus.CONFIRMED) {

            Button cancelButton = new Button("Cancel Reservation");
            cancelButton.getStyleClass().add("cancel-reservation-button");
            cancelButton.setOnAction(e -> cancelReservation(r));
            actions.getChildren().add(cancelButton);
        }

        VBox card = new VBox(20, header, new Separator(),
                details, prices);

        if (!actions.getChildren().isEmpty())
            card.getChildren().add(actions);

        card.getStyleClass().add("reservation-card");
        return card;
    }

    private void cancelReservation(Reservation r) {
        if (loading || currentGuest == null) return;

        if (!CustomAlert.confirm(reservationsContainer.getScene().getWindow(),
                "Cancel Reservation",
                "Are you sure you want to cancel this reservation?", "Yes"))
            return;

        int id = r.getReservationId();
        int guestId = currentGuest.getUserID();

        runTask(() -> {
            Reservation saved = manager.findReservationById(id);

            return saved != null && saved.getGuest() != null
                    && saved.getGuest().getUserID() == guestId
                    && manager.cancelReservation(id);

        }, success -> {
            if (success) {
                loadReservations();
            } else {
                errorLabel.setText("Unable to cancel this reservation.");
                setVisible(errorLabel, true);
            }
        });
    }

    private <T> void runTask(java.util.concurrent.Callable<T> work,
                             java.util.function.Consumer<T> onSuccess) {
        setLoading(true);
        setVisible(errorLabel, false);

        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };

        task.setOnSucceeded(e -> {
            setLoading(false);
            onSuccess.accept(task.getValue());
        });

        task.setOnFailed(e -> {
            setLoading(false);
            errorLabel.setText("Something went wrong. Please try again.");
            setVisible(errorLabel, true);
            task.getException().printStackTrace();
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void setLoading(boolean value) {
        loading = value;
        setVisible(loadingContainer, value);

        for (Control control : List.of(refreshButton, allFilter,
                upcomingFilter, completedFilter, cancelledFilter))
            control.setDisable(value);

        reservationsContainer.setDisable(value);

        if (value) setVisible(emptyContainer, false);
    }

    private void setVisible(Node node, boolean value) {
        node.setVisible(value);
        node.setManaged(value);
    }

    private Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    private VBox detail(String title, String value) {
        return new VBox(6, label(title, "detail-title"),
                label(value, "detail-value"));
    }

    private HBox priceRow(String title, String value, String style) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(10, label(title, "price-title"),
                spacer, label(value, style));

        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private String money(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f EGP", amount);
    }
}