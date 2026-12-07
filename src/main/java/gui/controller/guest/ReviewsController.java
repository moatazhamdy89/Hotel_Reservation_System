
package gui.controller.guest;

import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import gui.utils.CustomAlert;

import javafx.fxml.FXML;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReviewsController {

    private Guest guest;
    private List<Review> reviews;
    private List<Reservation> stays;

    @FXML private ScrollPane page;
    @FXML private Label average, count, stars, status;
    @FXML private VBox distribution, cards;
    @FXML private Button write;

    public void setGuest(Guest guest) {
        this.guest = guest;
        load();
    }

    private void load() {
        write.setDisable(true);
        cards.getChildren().clear();
        status.setText("Loading reviews...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                reviews = Review.findAllReviews();
                stays = new ReservationManager().findAllReservations();
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            showStatistics();
            showReviews();
        });

        task.setOnFailed(e -> status.setText("Could not load reviews."));

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void showStatistics() {
        int total = 0;
        int[] votes = new int[6];

        for (Review review : reviews) {
            total += review.getRating();
            votes[review.getRating()]++;
        }

        int n = reviews.size();
        double avg = n == 0 ? 0 : (double) total / n;

        average.setText(n == 0 ? "—" :
                String.format(Locale.US, "%.1f / 5", avg));

        count.setText(n + " hotel reviews");
        stars.setText(starText((int) Math.round(avg)));
        distribution.getChildren().clear();

        for (int i = 5; i >= 1; i--) {
            ProgressBar bar = new ProgressBar(n == 0 ? 0 : (double) votes[i] / n);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setPrefHeight(10);
            bar.getStyleClass().add("rating-bar");
            HBox.setHgrow(bar, Priority.ALWAYS);

            Label number = new Label(i + " ★");
            number.setStyle("-fx-text-fill:#E6B75C;");

            Label value = new Label(String.valueOf(votes[i]));
            value.setStyle("-fx-text-fill:white;");
            value.setMinWidth(32);

            HBox row = new HBox(10, number, bar, value);
            row.setAlignment(Pos.CENTER_LEFT);
            distribution.getChildren().add(row);
        }
    }

    private void showReviews() {
        List<Integer> reviewed = new ArrayList<>();
        List<Reservation> eligible = new ArrayList<>();

        for (Review review : reviews) {
            reviewed.add(review.getReservation().getReservationId());

            if (owns(review.getReservation()))
                cards.getChildren().add(createCard(review));
        }

        for (Reservation r : stays) {
            if (owns(r) && r.getStatus() == ReservationStatus.CHECKED_OUT
                    && !reviewed.contains(r.getReservationId())) {
                eligible.add(r);
            }
        }

        write.setDisable(eligible.isEmpty());
        write.setOnAction(e -> openEditor(eligible, null));

        status.setText(eligible.isEmpty()
                ? "Complete an unreviewed stay to write a review."
                : eligible.size() + " completed stays ready to review.");

        if (cards.getChildren().isEmpty()) {
            VBox empty = new VBox(new Label("You have not written any reviews yet."));
            empty.getStyleClass().add("review-panel");
            empty.setAlignment(Pos.CENTER);
            cards.getChildren().add(empty);
        }
    }

    private VBox createCard(Review review) {
        Label rating = new Label(starText(review.getRating()));
        rating.setStyle("-fx-font-size:24px;-fx-text-fill:#B38D42;");

        Label title = new Label("Reservation #"
                + review.getReservation().getReservationId());
        title.setStyle("-fx-font-size:17px;-fx-font-weight:bold;-fx-text-fill:#102344;");

        Label comment = new Label(review.getComment() == null
                ? "No comment provided." : review.getComment());
        comment.setWrapText(true);

        Button edit = new Button("Edit Review");
        edit.setStyle("-fx-background-color:#102344;-fx-text-fill:white;"
                + "-fx-background-radius:8;-fx-padding:12 20;");
        edit.setOnAction(e -> openEditor(List.of(review.getReservation()), review));

        VBox card = new VBox(10, rating,
                new Label(String.valueOf(review.getDate())),
                title, comment, edit);

        card.getStyleClass().add("review-panel");
        return card;
    }

    private void openEditor(List<Reservation> reservations, Review review) {
        ComboBox<String> reservation = new ComboBox<>();
        reservation.setMaxWidth(Double.MAX_VALUE);

        for (Reservation r : reservations) {
            reservation.getItems().add("#" + r.getReservationId()
                    + " | " + r.getCheckInDate() + " - " + r.getCheckOutDate());
        }

        reservation.getSelectionModel().selectFirst();
        reservation.setDisable(review != null);

        ComboBox<Integer> rating = new ComboBox<>();
        rating.getItems().addAll(1, 2, 3, 4, 5);
        rating.setValue(review == null ? 5 : review.getRating());

        TextArea comment = new TextArea();
        comment.setPromptText("Tell us about your experience...");
        comment.setWrapText(true);
        comment.setPrefRowCount(4);

        if (review != null && review.getComment() != null)
            comment.setText(review.getComment());

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(page.getScene().getWindow());
        dialog.setTitle(review == null ? "Write a Review" : "Edit Review");

        Button save = new Button(review == null ? "Submit Review" : "Save Changes");
        save.setStyle("-fx-background-color:#102344;-fx-text-fill:#E6B75C;"
                + "-fx-background-radius:8;-fx-padding:12 20;");
        save.setMaxWidth(Double.MAX_VALUE);

        save.setOnAction(e -> {
            int index = reservation.getSelectionModel().getSelectedIndex();

            if (index < 0)
                return;

            try {
                if (review == null)
                    Review.create(reservations.get(index), rating.getValue(), comment.getText());
                else
                    review.editReview(rating.getValue(), comment.getText());

                dialog.close();
                load();

                CustomAlert.success(page.getScene().getWindow(),
                        "Success", "Review saved successfully.", "OK");

            } catch (Exception ex) {
                CustomAlert.error(dialog.getDialogPane().getScene().getWindow(),
                        "Error", ex.getMessage());
            }
        });

        VBox form = new VBox(12,
                new Label("Completed Reservation"), reservation,
                new Label("Rating (1 - 5)"), rating,
                new Label("Your Comment (Optional)"), comment, save);

        form.getStyleClass().add("review-form");
        form.setPrefWidth(420);

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(
                getClass().getResource("/css/guest.css").toExternalForm());

        dialog.showAndWait();
    }

    private boolean owns(Reservation r) {
        return guest != null && r != null && r.getGuest() != null
                && r.getGuest().getUserID() == guest.getUserID();
    }

    private String starText(int n) {
        String result = "";

        for (int i = 1; i <= 5; i++)
            result += i <= n ? "★" : "☆";

        return result;
    }
}
