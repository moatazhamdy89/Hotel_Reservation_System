package gui.controller.guest;

import com.hotel.manager.ServiceOrderManager;
import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Modality;
import javafx.geometry.Rectangle2D;
import java.util.Locale;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.time.LocalDate;
import java.util.List;
import java.text.DecimalFormat;

public class ServicesGUI {
    private final ServiceOrderManager manager = new ServiceOrderManager();
    private final ReservationManager reservations = new ReservationManager();
    private static final String NAVY = "#102344", GOLD = "#E6B75C", CREAM = "#FCF7F3";

    public Node createPage(Guest guest) {
        VBox content = new VBox(18, heading("Hotel Activities", 30),
                new Label("Explore our activities and book during your stay."));
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color:" + CREAM);
        TilePane cards = new TilePane();
        cards.setHgap(16); cards.setVgap(16); cards.setPrefColumns(2);
        cards.setAlignment(Pos.TOP_LEFT);
        Label status = new Label("Loading activities...");
        content.getChildren().addAll(status, cards);
        Runnable load = () -> {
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
                for (Service service : services) cards.getChildren().add(card(service, guest));
            });
            task.setOnFailed(e -> {
                status.setText("Could not load activities. Check the database connection.");
                task.getException().printStackTrace();
            });
            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        };
        load.run();
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private VBox card(Service service, Guest guest) {
        StackPane picture = picture(service, 300, 150);
        Label description = new Label(service.getDescription() == null ? "" : service.getDescription());
        description.setWrapText(true);
        Button book = button("Book Service", NAVY, "white");
        book.setOnAction(e -> openBooking(service, guest, book));
        VBox details = new VBox(9, heading(service.getServiceName(), 21), description,
                new Label("Every " + service.getServiceDay() + (service.getStartTime() == null ? "" : " | " + service.getStartTime())),
                heading(money(service.getPrice()) + " / unit", 18), book);
        details.setPadding(new Insets(15));
        VBox card = new VBox(picture, details);
        card.setPrefWidth(300); card.setMaxWidth(300);
        card.setStyle("-fx-background-color:white;-fx-background-radius:10;-fx-border-color:#E1D9CC;-fx-border-radius:10;");
        return card;
    }

    private StackPane picture(Service service, double width, double height) {
        StackPane pane = new StackPane();
        pane.setPrefSize(width, height); pane.setMinSize(width, height); pane.setMaxSize(width, height);
        pane.setStyle("-fx-background-color:#E9DFD1;");
        String name = service.getServiceName().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        var url = getClass().getResource("/images/services/" + name + ".jpg");
        if (url == null) url = getClass().getResource("/images/services/service_" + service.getServiceId() + ".jpg");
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
        pane.getChildren().add(heading(service.getServiceName(), 18));
        return pane;
    }

    private void openBooking(Service service, Guest guest, Button owner) {
        if (guest == null) {
            alert("Please login first.");
            return;
        }
        Stage stage = new Stage();
        stage.initOwner(owner.getScene().getWindow());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Reserve Your Activity");
        Label price = heading(money(service.getPrice()) + " / unit", 22);
        price.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#A1844E;");
        VBox header = new VBox(7, new Label("ELITE HOTEL EXPERIENCES"), heading(service.getServiceName(),28),
                new Label("Every " + service.getServiceDay() + " | " + service.getStartTime()), price);
        ComboBox<Reservation> stay = new ComboBox<>();
        stay.setConverter(new StringConverter<Reservation>() {
            public String toString(Reservation r) {
                return r == null ? "" : "#" + r.getReservationId() + " | " + r.getCheckInDate() + " to " + r.getCheckOutDate();
            }
            public Reservation fromString(String text) {
                return null;
            }
        });
        stay.setPromptText("Select your room reservation");

        ComboBox<LocalDate> date = new ComboBox<>();

        date.setPromptText("Select a room reservation first");
        date.setDisable(true);
        Label dateHint = new Label();
        dateHint.setWrapText(true);
        dateHint.setMaxWidth(Double.MAX_VALUE);
        dateHint.setStyle("-fx-text-fill:#92703B;-fx-font-size:13px;-fx-background-color:#F3E9D7;-fx-background-radius:8;-fx-padding:10;");
        dateHint.setVisible(false);
        dateHint.managedProperty().bind(dateHint.visibleProperty());
        javafx.beans.property.IntegerProperty quantity = new javafx.beans.property.SimpleIntegerProperty(1);
        Label count = heading("1",18);
        Button minus = button("−", "#F0E6D5", NAVY), plus = button("+", "#F0E6D5", NAVY);
        minus.setOnAction(e -> quantity.set(Math.max(1, quantity.get()-1)));
        plus.setOnAction(e -> quantity.set(Math.min(100, quantity.get()+1)));
        count.textProperty().bind(quantity.asString());
        HBox stepper = new HBox(15,minus,count,plus); stepper.setAlignment(Pos.CENTER);
        stepper.setStyle("-fx-background-color:white;-fx-background-radius:8;-fx-border-color:#DCCFB9;-fx-border-radius:8;");
        for (ComboBox<?> combo : List.of(stay,date)) combo.setStyle("-fx-background-color:white;-fx-background-radius:8;-fx-border-color:#DCCFB9;-fx-border-radius:8;");
        Label total = heading("—",20), message = new Label(); message.setWrapText(true);
        Button check = button("Check Availability", GOLD, NAVY), submit = button("Confirm Booking", NAVY,"white");
        submit.setDisable(true); check.setDisable(true);
        Runnable updateTotal = () -> {
            try {
                total.setText(money(manager.calculateServiceTotal(service.getServiceId(),quantity.get())));
            }
            catch (Exception ex) { total.setText("Price unavailable");
            }
        };
        Runnable loadDates = () -> {
            date.getItems().clear();
            date.setValue(null);
            submit.setDisable(true);
            check.setDisable(true);
            date.setDisable(true);
            date.setPromptText("Select a room reservation first");
            dateHint.setVisible(false);
            message.setText("");
            if (stay.getValue()==null)
                return;
            try {
                date.getItems().setAll(manager.getAvailableDates(stay.getValue().getReservationId(),service.getServiceId()));
                if (date.getItems().isEmpty())
                {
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
        };
        stay.valueProperty().addListener((o,a,b)->loadDates.run());
        date.valueProperty().addListener((o,a,b)->{check.setDisable(b==null); submit.setDisable(true);});
        quantity.addListener((o,a,b)->{updateTotal.run(); submit.setDisable(true);});
        check.setOnAction(e->{
            try {
                boolean ok = stay.getValue()!=null && date.getValue()!=null && manager.getAvailableDates(stay.getValue().getReservationId(),service.getServiceId()).contains(date.getValue());
                if (ok) { ServiceOrder order = manager.findOrderByReservationId(stay.getValue().getReservationId());
                    if (order!=null) for (ServiceOrderItem item:order.getItems()) {
                        if (item.getService().getServiceId()==service.getServiceId() && !date.getValue().equals(item.getScheduledDate())) { ok=false; break; }
                    }
                }
                submit.setDisable(!ok); message.setText(ok?"Selected date is available for your stay.":"Date unavailable or activity already booked for another date.");
                message.setStyle(ok?"-fx-text-fill:#287348;":"-fx-text-fill:#A53030;");
            } catch(Exception ex) { submit.setDisable(true); message.setText("Availability check failed: "+ex.getMessage()); }
        });
        submit.setOnAction(e->{
            submit.setDisable(true);
            try {
                if (!manager.bookService(stay.getValue().getReservationId(),service.getServiceId(),quantity.get(),date.getValue())) { message.setText("Booking failed. Check availability again."); return; }
                showSuccess(stage, service, stay.getValue(), date.getValue(), quantity.get(), total.getText()); stage.close();
            } catch(Exception ex) { message.setText("Booking failed: "+ex.getMessage()); }
        });
        HBox fields = new HBox(14, field("Activity Date",date),new VBox(6,heading("Quantity",14),stepper));
        for (Node n:fields.getChildren()) HBox.setHgrow(n,Priority.ALWAYS);
        Label summaryTitle = heading("Booking Summary",19);
        summaryTitle.setStyle("-fx-text-fill:#E6B75C;-fx-font-size:19px;-fx-font-weight:bold;");
        total.setStyle("-fx-text-fill:#E6B75C;-fx-font-size:25px;-fx-font-weight:bold;");
        Label totalCaption = new Label("Total Amount"); totalCaption.setStyle("-fx-text-fill:white;");
        Region spacer = new Region(); HBox.setHgrow(spacer,Priority.ALWAYS);
        VBox summary = new VBox(12,summaryTitle,new Separator(),new HBox(10,totalCaption,spacer,total));
        summary.setPadding(new Insets(20)); summary.setStyle("-fx-background-color:"+NAVY+";-fx-background-radius:12;");
        VBox root = new VBox(16,picture(service,540,200),header,new Separator(),heading("Plan your experience",20),field("Room Reservation",stay),fields,dateHint,summary,check,submit,message);
        root.setPadding(new Insets(24)); root.setStyle("-fx-background-color:"+CREAM+";");
        ScrollPane scroll = new ScrollPane(root); scroll.setFitToWidth(true); scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        stage.setScene(new Scene(scroll,610,760)); stage.setMaxHeight(javafx.stage.Screen.getPrimary().getVisualBounds().getHeight()); stage.show();
        try {
            stay.getItems().setAll(reservations.findAllReservations().stream()
                    .filter(r->r.getGuest()!=null && r.getGuest().getUserID()==guest.getUserID())
                    .filter(r->r.getStatus()==ReservationStatus.CONFIRMED || r.getStatus()==ReservationStatus.CHECKED_IN)
                    .filter(r->r.getCheckOutDate()!=null && r.getCheckOutDate().isAfter(LocalDate.now())).toList());
            if (stay.getItems().isEmpty())
                message.setText("You need a confirmed or checked-in room reservation to book an activity.");
            else
                stay.getSelectionModel().selectFirst();
            updateTotal.run();
        } catch(Exception ex) {
            message.setText("Could not load reservations: "+ex.getMessage());
        }
    }

    private String money(java.math.BigDecimal amount) {
        return new DecimalFormat("#,##0.##", java.text.DecimalFormatSymbols.getInstance(Locale.US)).format(amount) + " EGP";
    }

    private void showSuccess(Stage owner, Service service, Reservation stay, LocalDate date, int quantity, String total) {
        showEliteSuccess(owner, "Activity Booked!", "Your activity reservation was created successfully.",
                "Activity: " + service.getServiceName() + "\nReservation ID: #" + stay.getReservationId()
                        + "\nDate: " + date + " | " + service.getStartTime() + "\nQuantity: " + quantity + "\nTotal: " + total,
                "No payment was collected. Thank you for choosing Elite Hotel!");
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
        Scene scene = new Scene(shell);
        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.sizeToScene();
        dialog.showAndWait();
    }

    private Label successText(String value) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.setMaxWidth(340);
        label.setAlignment(Pos.CENTER);
        label.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        label.setStyle("-fx-font-size:13px;-fx-text-fill:#716C65;");
        return label;
    }

    private VBox field(String text, Control control) {
        control.setMaxWidth(Double.MAX_VALUE);
        control.setPrefHeight(40);
        return new VBox(6,heading(text,14),control);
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
    private void alert(String message) {
        new Alert(Alert.AlertType.WARNING, message).showAndWait();
    }
}
