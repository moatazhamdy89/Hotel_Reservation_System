package gui.controller.guest;

import com.hotel.manager.RoomManager;
import com.hotel.model.*;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;
import gui.utils.RoomCardHelper;
import gui.utils.SidebarHelper;
import gui.controller.guest.components.RoomCardController;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public class GuestMainController {

    @FXML private DatePicker checkInPicker, checkOutPicker;
    @FXML private ComboBox<String> roomTypeCombo;
    @FXML private ComboBox<Integer> guestsCombo;
    @FXML private Button searchButton;
    @FXML private VBox roomsContainer;
    @FXML private Label statusLabel, welcomeLabel;
    @FXML private Label noRoomsLabel;
    @FXML private BorderPane guestRoot;

    private Node bookingPage;
    private SceneManager sceneManager;
    private Guest currentGuest;
    private boolean reservationInProgress;

    private final RoomManager roomManager = new RoomManager();
    private List<Room> allRooms = new ArrayList<>();

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("9999999999.99");

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void setGuest(Guest guest) {
        currentGuest = guest;
        welcomeLabel.setText(guest == null ? "Welcome!" :
                "Welcome, " + guest.getFirstName()
                        + " " + guest.getLastName() + "!");
    }

    @FXML
    private void initialize() {
        bookingPage = guestRoot.getCenter();

        roomTypeCombo.getItems().addAll(
                "All Types", "Single", "Double", "Suite", "VIP");
        roomTypeCombo.setValue("All Types");

        for (int i = 1; i <= 20; i++)
            guestsCombo.getItems().add(i);

        guestsCombo.setValue(2);
        checkInPicker.setValue(LocalDate.now().plusDays(1));
        checkOutPicker.setValue(LocalDate.now().plusDays(2));

        highlightNavigation("Book a Room");
        loadRooms();
    }

    private void loadRooms() {
        statusLabel.setText("Loading rooms from database...");

        runTask(roomManager::findAllRooms, rooms -> {
            allRooms = rooms;
            showAllRooms();
        });
    }

    @FXML
    private void showAllRooms() {
        roomTypeCombo.setValue("All Types");

        statusLabel.setText("Browsing " + allRooms.size()
                + " rooms. Availability is checked when you reserve.");

        displayRooms(allRooms);
    }

    private void displayRooms(List<Room> rooms) {
        roomsContainer.getChildren().clear();

        if (rooms.isEmpty()) {
            roomsContainer.getChildren().add(noRoomsLabel);
            noRoomsLabel.setVisible(true);
            noRoomsLabel.setManaged(true);
            return;
        }
        noRoomsLabel.setVisible(false);
        noRoomsLabel.setManaged(false);

        List<Room> shuffled = new ArrayList<>(rooms);
        Collections.shuffle(shuffled);

        for (Room room : shuffled) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(
                        "/fxml/guest/components/room-card.fxml"));
                Node card = loader.load();
                RoomCardController controller = loader.getController();
                controller.setRoom(room, button -> reserveType(room, button));
                roomsContainer.getChildren().add(card);
            } catch (Exception e) {
                showReservationError("Could not display a room.", e);
            }
        }
    }

    private Class<? extends Room> typeClass(String type) {
        return switch (type) {
            case "Single" -> SingleRoom.class;
            case "Double" -> DoubleRoom.class;
            case "Suite" -> SuiteRoom.class;
            case "VIP" -> VIPRoom.class;
            default -> null;
        };
    }

    private boolean validDates() {
        LocalDate in = checkInPicker.getValue();
        LocalDate out = checkOutPicker.getValue();

        if (in == null || out == null
                || in.isBefore(LocalDate.now()) || !out.isAfter(in)) {
            new Alert(Alert.AlertType.WARNING,
                    "Select valid check-in and check-out dates.")
                    .showAndWait();
            return false;
        }
        return true;
    }

    private Room findRoom(String type, LocalDate in,
                          LocalDate out, int guests) {
        RoomSearchFilter filter = new RoomSearchFilter(
                typeClass(type), null,
                BigDecimal.ZERO, MAX_PRICE, guests);

        return roomManager.findMatchingRoom(filter, in, out);
    }

    @FXML
    private void findMatches() {
        if (reservationInProgress || !validDates()) return;

        String selected = roomTypeCombo.getValue();
        int guests = guestsCombo.getValue();
        LocalDate in = checkInPicker.getValue();
        LocalDate out = checkOutPicker.getValue();

        statusLabel.setText("Checking availability...");

        runTask(() -> {
            List<Room> matches = new ArrayList<>();

            List<String> types = "All Types".equals(selected)
                    ? List.of("Single", "Double", "Suite", "VIP")
                    : List.of(selected);

            for (String type : types) {
                Room match = findRoom(type, in, out, guests);
                if (match != null) matches.add(match);
            }

            return matches;

        }, matches -> {
            statusLabel.setText(matches.size()
                    + " matching room type(s) available.");
            displayRooms(matches);
        });
    }

    private void reserveType(Room room, Button reserveButton) {
        if (reservationInProgress) return;

        String type = RoomCardHelper.typeName(room);
        roomTypeCombo.setValue(type);

        if (!validDates()) return;

        Integer guests = guestsCombo.getValue();

        if (guests == null || guests <= 0) {
            new Alert(Alert.AlertType.WARNING,
                    "Select the number of guests.").showAndWait();
            return;
        }

        LocalDate in = checkInPicker.getValue();
        LocalDate out = checkOutPicker.getValue();

        reserveButton.setText("Checking...");
        statusLabel.setText("Finding an available " + type + " room...");

        runTask(() -> findRoom(type, in, out, guests), matched -> {
            if (matched == null) {
                statusLabel.setText("No matching " + type + " room available.");
                new Alert(Alert.AlertType.INFORMATION,
                        "No " + type + " room is available.")
                        .showAndWait();
                return;
            }

            statusLabel.setText(type + " room available.");
            openReservationDetails(matched, in, out, guests);

        }, () -> reserveButton.setText("Reserve"));
    }

    private void openReservationDetails(Room matched, LocalDate in,
                                        LocalDate out, int guests) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/reservation-details.fxml"));

            Node page = loader.load();
            ReservationDetailsController controller = loader.getController();

            controller.setPaymentContext(
                    guestRoot, currentGuest, this::showMyReservations);

            controller.setReservationData(
                    matched, in, out, guests, this::showBooking);

            guestRoot.setCenter(page);
            highlightNavigation("Book a Room");

        } catch (Exception e) {
            showReservationError("Could not open reservation details.", e);
        }
    }

    @FXML
    private void showBooking() {
        guestRoot.setCenter(bookingPage);
        highlightNavigation("Book a Room");
    }

    @FXML
    private void showMyReservations() {
        openPage("my-reservations", "My Reservations",
                (MyReservationsController controller) -> controller.setGuestData(currentGuest, this::showBooking));
    }

    @FXML
    private void showMyInvoices() {
        openPage("my-invoices", "My Invoices",
                (MyInvoicesController controller) -> controller.setGuestData(currentGuest));
    }

    @FXML
    private void showEventHalls() {
        openPage("event-halls", "Events",
                (EventHallController controller) -> controller.setPageContext(guestRoot, currentGuest));
    }

    @FXML
    private void showServices() {
        openPage("services", "Services",
                (ServicesController controller) -> controller.setGuest(currentGuest));
    }

    @FXML
    private void showReviews() {
        openPage("reviews", "Reviews",
                (ReviewsController controller) -> controller.setGuest(currentGuest));
    }

    @FXML
    private void showMyProfile() {
        openPage("my-profile", "My Profile",
                (MyProfileController controller) -> controller.setGuest(currentGuest));
    }

    private <T> void openPage(String file, String title, Consumer<T> setup) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/" + file + ".fxml"));
            Node page = loader.load();
            setup.accept(loader.getController());
            guestRoot.setCenter(page);
            highlightNavigation(title);
        } catch (Exception e) {
            showReservationError("Could not open " + title + ".", e);
        }
    }

    private <T> void runTask(Callable<T> work, Consumer<T> success) {
        runTask(work, success, () -> {});
    }

    private <T> void runTask(Callable<T> work, Consumer<T> success,
                             Runnable cleanup) {
        setBusy(true);

        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };

        task.setOnSucceeded(e -> {
            setBusy(false);
            cleanup.run();
            success.accept(task.getValue());
        });

        task.setOnFailed(e -> {
            setBusy(false);
            cleanup.run();
            statusLabel.setText("Operation failed.");
            showReservationError("Operation failed.", task.getException());
        });

        task.setOnCancelled(e -> {
            setBusy(false);
            cleanup.run();
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void setBusy(boolean busy) {
        reservationInProgress = busy;
        searchButton.setDisable(busy);
        roomsContainer.setDisable(busy);
    }

    private void showReservationError(String message, Throwable error) {
        if (error != null) error.printStackTrace();

        CustomAlert.error(guestRoot.getScene().getWindow(),
                "Something Went Wrong", message);
    }

    @FXML
    private void logout() {
        boolean confirmed = CustomAlert.confirm(
                guestRoot.getScene().getWindow(),
                "Confirm Logout",
                "Are you sure you want to log out of your account?",
                "Logout");

        if (confirmed) {
            sceneManager.logout();
            currentGuest = null;
        }
    }

    private void highlightNavigation(String selectedPage) {
        for (Node node : guestRoot.getLeft()
                .lookupAll(".elite-nav-button")) {

            if (node instanceof Button button) {
                boolean active = button.getText().equals(selectedPage);

                button.getStyleClass().remove("elite-nav-active");

                if (active) {
                    button.getStyleClass().add("elite-nav-active");
                }

                updateSidebarIcon(button, active);
            }
        }
    }

    private void updateSidebarIcon(Button button, boolean active) {
        String fileName = switch (button.getText()) {
            case "Book a Room" ->
                    active ? "rooms-active.png" : "rooms1.png";
            case "My Reservations" ->
                    active ? "reservations-active.png" : "reservations.png";
            case "My Invoices" ->
                    active ? "invoices-active.png" : "invoices1.png";
            case "Services" ->
                    active ? "services-active.png" : "services.png";
            case "Events" ->
                    active ? "events-active.png" : "events.png";
            case "Reviews" ->
                    active ? "reviews-active.png" : "reviews.png";
            case "My Profile" ->
                    active ? "my-profile-active.png" : "my-profile.png";
            case "Logout" ->
                    active ? "logout-active.png" : "logout.png";
            default -> null;
        };

        if (fileName == null) return;

        SidebarHelper.updateIcon(button, "/images/icons/sidebar-icons/" + fileName);
    }
}
