package gui.controller.guest;

import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import gui.utils.CustomAlert;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.util.StringConverter;
import javafx.concurrent.Task;
import java.util.*;
import java.util.stream.Collectors;

public class ReviewsController {
    private record Data(List<Review> all, List<Reservation> stays) {}
    private Guest guest;
    private Review existing;
    private Runnable reload;
    private Stage stage;
    private int rating = 5;

    @FXML private ScrollPane page;
    @FXML private Label average, count, stars, status;
    private Label ratingText, formTitle, error;
    @FXML private VBox distribution, cards;
    @FXML private Button write;
    private Button save;
    private ComboBox<Reservation> reservation;
    private HBox starButtons;
    private TextArea comment;

    public void setGuest(Guest currentGuest) {
        guest = currentGuest;
        load();
    }

    private void load() {
        write.setDisable(true);
        status.setText("Loading your stays…");
        cards.getChildren().clear();
        Task<Data> task = new Task<>() {
            protected Data call() {
                return new Data(Review.findAllReviews(), new ReservationManager().findAllReservations());
            }
        };
        task.setOnSucceeded(e -> {
            Data data = task.getValue();
            int n = data.all().size();
            double avg = data.all().stream().mapToInt(Review::getRating).average().orElse(0);
            average.setText(n==0 ? "—" : String.format(Locale.US, "%.1f / 5", avg));
            count.setText(n + " hotel reviews");
            stars.setText(starText((int)Math.round(avg)));
            distribution.getChildren().clear();
            for (int i=5; i>=1; i--) {
                final int score = i;
                long votes = data.all().stream().filter(r -> r.getRating()==score).count();
                ProgressBar bar = new ProgressBar(n==0 ? 0 : (double)votes/n);
                bar.setMaxWidth(Double.MAX_VALUE);
                bar.setPrefHeight(10);
                bar.getStyleClass().add("rating-bar");
                HBox.setHgrow(bar, Priority.ALWAYS);
                Label number = label(i + " ★", 13, "#E6B75C");
                Label value = label(Long.toString(votes), 13, "#FFFFFF");
                value.setMinWidth(32);
                HBox row = new HBox(10, number, bar, value);
                row.setAlignment(Pos.CENTER_LEFT);
                distribution.getChildren().add(row);
            }
            Set<Integer> reviewed = data.all().stream()
                    .map(r -> r.getReservation().getReservationId()).collect(Collectors.toSet());
            List<Reservation> eligible = data.stays().stream()
                    .filter(r -> owns(r, guest) && r.getStatus()==ReservationStatus.CHECKED_OUT
                            && !reviewed.contains(r.getReservationId())).toList();
            write.setDisable(eligible.isEmpty());
            status.setText(eligible.isEmpty()
                    ? "You can write a review after completing an unreviewed stay."
                    : eligible.size() + " completed stay(s) ready to review.");
            write.setOnAction(ev -> editor(eligible, null));
            for (Review r : data.all()) if (owns(r.getReservation(), guest)) {
                Button edit = button("Edit Review", "#102344", "white");
                edit.setOnAction(ev -> editor(List.of(r.getReservation()), r));
                Label reviewComment = muted(r.getComment()==null ? "No comment provided." : r.getComment());
                Region space = new Region();
                HBox.setHgrow(space, Priority.ALWAYS);
                HBox top = new HBox(10, label(starText(r.getRating()),24,"#B38D42"), space,
                        muted(String.valueOf(r.getDate())));
                top.setAlignment(Pos.CENTER_LEFT);
                cards.getChildren().add(panel(10, top,
                        heading("Reservation #" + r.getReservation().getReservationId(),17), reviewComment, edit));
            }
            if (cards.getChildren().isEmpty()) {
                VBox empty = panel(10, label("☆",42,"#B38D42"),
                        heading("Your story starts here",20), muted("You have not written any reviews yet."));
                empty.setAlignment(Pos.CENTER);
                cards.getChildren().add(empty);
            }
        });
        task.setOnFailed(e -> {
            status.setText("Could not load reviews. Check the database connection and reopen this page.");
            task.getException().printStackTrace();
        });
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private boolean owns(Reservation r, Guest g) {
        return g!=null && r!=null && r.getGuest()!=null && r.getGuest().getUserID()==g.getUserID();
    }

    private void editor(List<Reservation> stays, Review review) {
        try {
            ReviewsController controller = new ReviewsController();
            ScrollPane root = controller.buildReviewForm();
            Stage dialog = new Stage();
            dialog.initOwner(page.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle(review==null ? "Write a Review" : "Edit Review");
            controller.setEditor(stays, review, this::load, dialog);
            dialog.setScene(new Scene(root, 480,
                    Math.min(730, Screen.getPrimary().getVisualBounds().getHeight()-80)));
            dialog.showAndWait();
        } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, "Could not open review form.").showAndWait();
            ex.printStackTrace();
        }
    }

    private ScrollPane buildReviewForm() {
        reservation = new ComboBox<>();
        reservation.setMaxWidth(Double.MAX_VALUE);
        reservation.setPrefHeight(42);
        starButtons = new HBox(8);
        starButtons.setAlignment(Pos.CENTER);
        for (int i=1; i<=5; i++) {
            final int value = i;
            Button button = new Button("★");
            button.setAccessibleText("Rate " + i + " out of 5");
            button.getStyleClass().add("star-button");
            button.setOnAction(e -> rate(value));
            starButtons.getChildren().add(button);
        }
        ratingText = heading("", 16);
        VBox ratingBox = panel(5, heading("How was your stay?", 18), starButtons, ratingText);
        ratingBox.setAlignment(Pos.CENTER);
        comment = new TextArea();
        comment.setPromptText("Tell us about your experience…");
        comment.setWrapText(true);
        comment.setPrefRowCount(4);
        error = label("", 13, "#A52A2A");
        error.setWrapText(true);
        save = button("Submit Review", "#102344", "#E6B75C");
        save.setMaxWidth(Double.MAX_VALUE);
        save.setOnAction(e -> saveReview());
        Button cancelButton = button("Cancel", "#EDE5D8", "#102344");
        cancelButton.setMaxWidth(Double.MAX_VALUE);
        cancelButton.setOnAction(e -> cancel());
        VBox brand = new VBox(4, label("♛", 34, "#B38D42"), heading("Elite Hotel", 24));
        brand.setAlignment(Pos.CENTER);
        formTitle = heading("", 25);
        VBox form = new VBox(13, brand, new Separator(), formTitle, muted("We value your feedback."),
                heading("Completed reservation", 14), reservation, ratingBox,
                heading("Your comment (optional)", 14), comment, error, save, cancelButton);
        form.getStyleClass().add("review-form");
        ScrollPane scroll = new ScrollPane(form);
        scroll.setFitToWidth(true);
        scroll.getStylesheets().add(getClass().getResource("/css/guest.css").toExternalForm());
        return scroll;
    }

    private void setEditor(List<Reservation> stays, Review review, Runnable refresh, Stage dialog) {
        existing = review;
        reload = refresh;
        stage = dialog;
        reservation.getItems().addAll(stays);
        reservation.setConverter(new StringConverter<>() {
            public String toString(Reservation r) {
                return r==null ? "" : "#" + r.getReservationId() + " | "
                        + r.getCheckInDate() + " – " + r.getCheckOutDate();
            }
            public Reservation fromString(String s) { return null; }
        });
        reservation.getSelectionModel().selectFirst();
        reservation.setDisable(existing!=null);
        rating = existing==null ? 5 : existing.getRating();
        comment.setText(existing==null || existing.getComment()==null ? "" : existing.getComment());
        formTitle.setText(existing==null ? "Share your experience" : "Edit your review");
        save.setText(existing==null ? "Submit Review" : "Save Changes");
        paintStars();
    }

    private void rate(int value) { rating = value; paintStars(); }
    private void paintStars() {
        for (int i=0; i<5; i++)
            ((Button)starButtons.getChildren().get(i)).setText(i<rating ? "★" : "☆");
        ratingText.setText(new String[]{"Poor","Fair","Good","Very good","Excellent"}[rating-1]
                + "  ·  " + rating + " / 5");
    }

    private void saveReview() {
        if (reservation.getValue()==null) {
            error.setText("Select a reservation.");
            return;
        }
        try {
            if (existing==null) Review.create(reservation.getValue(), rating, comment.getText());
            else existing.editReview(rating, comment.getText());
        } catch(Exception ex) {
            error.setText(ex.getMessage()==null ? "Could not save review." : ex.getMessage());
            return;
        }
        stage.close();
        reload.run();
        showSuccess();
    }

    private void cancel() { stage.close(); }

    private void showSuccess() {
        CustomAlert.success(stage.getOwner(),
                existing==null ? "Review Submitted!" : "Review Updated!",
                starText(rating) + "\nThank you for sharing your experience.", "Done");
    }

    private String starText(int n) { n=Math.max(0,Math.min(5,n)); return "★".repeat(n)+"☆".repeat(5-n); }
    private VBox panel(double gap, Node... nodes) {
        VBox box = new VBox(gap,nodes);
        box.getStyleClass().add("review-panel");
        return box;
    }
    private Label label(String text,int size,String color) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size:"+size+"px;-fx-text-fill:"+color+";");
        return label;
    }
    private Label heading(String text,int size) {
        Label label = label(text,size,"#102344");
        label.setStyle(label.getStyle()+"-fx-font-weight:bold;");
        return label;
    }
    private Label muted(String text) { return label(text,13,"#716C65"); }
    private Button button(String text,String bg,String fg) {
        Button button = new Button(text);
        button.setStyle("-fx-background-color:"+bg+";-fx-text-fill:"+fg
                +";-fx-background-radius:8;-fx-padding:12 20;-fx-font-weight:bold;-fx-cursor:hand;");
        return button;
    }
}
