
package gui.controller.guest;

import com.hotel.manager.ServiceOrderManager;
import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import gui.utils.CustomAlert;
import gui.controller.guest.components.ServiceCardController;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

public class ServicesController {

    private final ServiceOrderManager manager = new ServiceOrderManager();
    private final ReservationManager reservations = new ReservationManager();

    private Guest guest;

    @FXML private TilePane cards;
    @FXML private Label status;

    public void setGuest(Guest guest) {
        this.guest = guest;
        loadServices();
    }

    private void loadServices() {
        cards.getChildren().clear();
        status.setText("Loading activities...");

        Task<List<Service>> task = new Task<>() {
            @Override
            protected List<Service> call() {
                return manager.findAvailableServices();
            }
        };

        task.setOnSucceeded(e -> {
            for (Service service : task.getValue()) {
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource(
                            "/fxml/guest/components/service-card.fxml"));
                    cards.getChildren().add(loader.load());
                    ServiceCardController controller = loader.getController();
                    controller.setService(service, () -> openBooking(service));
                } catch (Exception ex) {
                    status.setText("Could not load activities.");
                }
            }

            status.setText(task.getValue().size() + " activities available");
        });

        task.setOnFailed(e -> status.setText("Could not load activities."));

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void openBooking(Service service) {
        Window owner = cards.getScene().getWindow();

        if (guest == null) {
            CustomAlert.warning(owner, "Login Required", "Please login first.");
            return;
        }

        FXMLLoader formLoader = new FXMLLoader(getClass().getResource(
                "/fxml/guest/components/service-booking.fxml"));
        VBox form;
        try {
            form = formLoader.load();
        } catch (Exception e) {
            CustomAlert.error(owner, "Error", "Could not open booking form.");
            return;
        }
        ComboBox<String> stay = (ComboBox<String>) formLoader.getNamespace().get("stay");
        ComboBox<LocalDate> date = (ComboBox<LocalDate>) formLoader.getNamespace().get("date");
        Spinner<Integer> quantity = (Spinner<Integer>) formLoader.getNamespace().get("quantity");
        quantity.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 1));
        Label total = (Label) formLoader.getNamespace().get("total");
        Label message = (Label) formLoader.getNamespace().get("message");
        Button check = (Button) formLoader.getNamespace().get("check");
        Button book = (Button) formLoader.getNamespace().get("book");

        List<Reservation> guestReservations = new ArrayList<>();

        try {
            for (Reservation r : reservations.findAllReservations()) {
                if (r.getGuest() != null
                        && r.getGuest().getUserID() == guest.getUserID()
                        && (r.getStatus() == ReservationStatus.CONFIRMED
                        || r.getStatus() == ReservationStatus.CHECKED_IN)
                        && r.getCheckOutDate() != null
                        && r.getCheckOutDate().isAfter(LocalDate.now())) {

                    guestReservations.add(r);
                    stay.getItems().add("#" + r.getReservationId()
                            + " | " + r.getCheckInDate() + " to " + r.getCheckOutDate());
                }
            }
        } catch (Exception e) {
            CustomAlert.error(owner, "Error", e.getMessage());
            return;
        }

        if (guestReservations.isEmpty()) {
            CustomAlert.warning(owner, "No Reservations",
                    "You need a confirmed or checked-in room reservation.");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Book Activity");
        dialog.setHeaderText(service.getServiceName());

        stay.setOnAction(e -> {
            book.setDisable(true);
            date.getItems().clear();
            date.setValue(null);

            int index = stay.getSelectionModel().getSelectedIndex();

            if (index < 0)
                return;

            try {
                Reservation r = guestReservations.get(index);

                date.getItems().setAll(manager.getAvailableDates(
                        r.getReservationId(), service.getServiceId()));

                date.getSelectionModel().selectFirst();

            } catch (Exception ex) {
                message.setText(ex.getMessage());
            }
        });

        date.setOnAction(e -> book.setDisable(true));

        quantity.valueProperty().addListener((obs, old, value) -> {
            book.setDisable(true);
            updateTotal(service, value, total);
        });

        check.setOnAction(e -> {
            book.setDisable(true);

            if (stay.getValue() == null || date.getValue() == null) {
                message.setText("Select a reservation and date.");
                return;
            }

            Reservation r = guestReservations.get(
                    stay.getSelectionModel().getSelectedIndex());

            try {
                boolean available = manager.getAvailableDates(
                                r.getReservationId(), service.getServiceId())
                        .contains(date.getValue());

                ServiceOrder order = manager.findOrderByReservationId(
                        r.getReservationId());

                if (available && order != null) {
                    for (ServiceOrderItem item : order.getItems()) {
                        if (item.getService().getServiceId() == service.getServiceId()
                                && !date.getValue().equals(item.getScheduledDate())) {
                            available = false;
                            break;
                        }
                    }
                }

                book.setDisable(!available);
                message.setText(available ? "Available" : "Not available");

            } catch (Exception ex) {
                message.setText(ex.getMessage());
            }
        });

        book.setOnAction(e -> {
            book.setDisable(true);

            Reservation r = guestReservations.get(
                    stay.getSelectionModel().getSelectedIndex());

            try {
                boolean booked = manager.bookService(
                        r.getReservationId(), service.getServiceId(),
                        quantity.getValue(), date.getValue());

                if (booked) {
                    CustomAlert.success(owner, "Success",
                            "Activity booked successfully.", "OK");
                    dialog.close();
                } else {
                    message.setText("Booking failed. Check availability again.");
                }

            } catch (Exception ex) {
                message.setText(ex.getMessage());
            }
        });

        stay.getSelectionModel().selectFirst();
        updateTotal(service, 1, total);

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(
                getClass().getResource("/css/guest.css").toExternalForm());

        dialog.showAndWait();
    }

    private void updateTotal(Service service, int quantity, Label total) {
        try {
            total.setText(manager.calculateServiceTotal(
                    service.getServiceId(), quantity) + " EGP");

        } catch (Exception e) {
            total.setText("Price unavailable");
        }
    }
}
