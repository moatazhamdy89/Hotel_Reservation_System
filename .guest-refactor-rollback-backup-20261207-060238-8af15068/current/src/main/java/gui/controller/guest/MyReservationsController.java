package gui.controller.guest;

import com.hotel.enums.ReservationStatus;
import com.hotel.manager.ReservationManager;
import com.hotel.model.Guest;
import com.hotel.model.Reservation;

import gui.utils.CustomAlert;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import gui.controller.guest.components.ReservationCardController;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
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

    private Node createCard(Reservation reservation) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/components/reservation-card.fxml"));
            Node card = loader.load();
            ReservationCardController controller = loader.getController();
            controller.setReservation(reservation, this::cancelReservation);
            return card;
        } catch (Exception e) {
            throw new IllegalStateException("Could not load reservation card.", e);
        }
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

}