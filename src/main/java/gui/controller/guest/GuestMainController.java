package gui.controller.guest;

import com.hotel.manager.RoomManager;
import com.hotel.model.*;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.net.URL;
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

    // ==================== ROOMS ====================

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
            roomsContainer.getChildren().add(new Label("No rooms found."));
            return;
        }

        List<Room> shuffled = new ArrayList<>(rooms);
        Collections.shuffle(shuffled);

        shuffled.forEach(room ->
                roomsContainer.getChildren().add(createRoomCard(room)));
    }

    private HBox createRoomCard(Room room) {
        String type = typeName(room);

        StackPane picture = new StackPane();
        picture.setMinSize(205, 145);
        picture.setPrefSize(205, 145);
        picture.setMaxSize(205, 145);
        picture.getStyleClass().add("room-image-placeholder");

        var url = getClass().getResource("/images/rooms/"
                + type.toLowerCase(Locale.ROOT) + ".jpg");

        if (url != null) {
            ImageView image = new ImageView(new Image(url.toExternalForm()));
            image.setFitWidth(205);
            image.setFitHeight(145);
            image.setPreserveRatio(false);
            picture.getChildren().add(image);
        } else {
            picture.getChildren().add(new Label(type + " Room"));
        }

        String description = room.getDescription();

        VBox info = new VBox(12,
                label(type + " Room", "room-title"),
                label(description == null || description.isBlank()
                                ? "No description available." : description,
                        "room-description"),
                label("Up to " + room.getMaxGuests()
                                + " guests | View: " + room.getViewType(),
                        "room-details"));

        HBox.setHgrow(info, Priority.ALWAYS);

        Label price = label(room.getBasePrice() == null
                        ? "Price unavailable"
                        : room.getBasePrice().toPlainString() + " EGP base / night",
                "room-price");

        Button reserve = new Button("Reserve");
        reserve.getStyleClass().add("reserve-button");
        reserve.setPrefSize(115, 38);
        reserve.setOnAction(e -> reserveType(room, reserve));

        VBox right = new VBox(20, price, reserve);
        right.setAlignment(Pos.CENTER_RIGHT);
        right.setPrefWidth(170);

        HBox card = new HBox(18, picture, info, right);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("guest-room-card");

        return card;
    }

    private String typeName(Room room) {
        if (room instanceof SingleRoom) return "Single";
        if (room instanceof DoubleRoom) return "Double";
        if (room instanceof SuiteRoom) return "Suite";
        if (room instanceof VIPRoom) return "VIP";
        return "Unknown";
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

        String type = typeName(room);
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

    // ==================== NAVIGATION ====================

    @FXML
    private void showBooking() {
        guestRoot.setCenter(bookingPage);
        highlightNavigation("Book a Room");
    }

    @FXML
    private void showMyReservations() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/my-reservations.fxml"));

            Node page = loader.load();
            MyReservationsController controller = loader.getController();

            controller.setGuestData(currentGuest, this::showBooking);
            guestRoot.setCenter(page);
            highlightNavigation("My Reservations");

        } catch (Exception e) {
            showReservationError("Could not open My Reservations.", e);
        }
    }

    @FXML
    private void showMyInvoices() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/my-invoices.fxml"));

            Node page = loader.load();
            MyInvoicesController controller = loader.getController();

            controller.setGuestData(currentGuest);
            guestRoot.setCenter(page);
            highlightNavigation("My Invoices");

        } catch (Exception e) {
            showReservationError("Could not open My Invoices.", e);
        }
    }

    @FXML
    private void showEventHalls() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/event-halls.fxml"));
            Node page = loader.load();
            EventHallController controller = loader.getController();
            controller.setPageContext(guestRoot, currentGuest);

            guestRoot.setCenter(page);
            highlightNavigation("Events");

        } catch (Exception e) {
            showReservationError("Could not open Event Halls.", e);
        }
    }

    @FXML
    private void showServices() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/services.fxml"));
            Node page = loader.load();
            ServicesController controller = loader.getController();
            controller.setGuest(currentGuest);

            guestRoot.setCenter(page);
            highlightNavigation("Services");

        } catch (Exception e) {
            showReservationError("Could not open Services.", e);
        }
    }

    @FXML
    private void showReviews() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/reviews.fxml"));
            Node page = loader.load();
            ReviewsController controller = loader.getController();
            controller.setGuest(currentGuest);

            guestRoot.setCenter(page);
            highlightNavigation("Reviews");

        } catch (Exception e) {
            showReservationError("Could not open Reviews.", e);
        }
    }

    @FXML
    private void showMyProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/my-profile.fxml"));
            Node page = loader.load();
            MyProfileController controller = loader.getController();
            controller.setGuest(currentGuest);

            guestRoot.setCenter(page);
            highlightNavigation("My Profile");

        } catch (Exception e) {
            showReservationError("Could not open My Profile.", e);
        }
    }

    // ==================== BACKGROUND TASKS ====================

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

    private Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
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

    // ==================== SIDEBAR ====================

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

        URL imageUrl = getClass().getResource(
                "/images/icons/sidebar-icons/" + fileName);

        if (imageUrl != null &&
                button.getGraphic() instanceof ImageView icon) {
            icon.setImage(new Image(imageUrl.toExternalForm()));
        }
    }
}
