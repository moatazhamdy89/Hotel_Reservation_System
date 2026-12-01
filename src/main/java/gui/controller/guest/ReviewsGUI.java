package gui.controller.guest;

import com.hotel.manager.ReservationManager;
import com.hotel.model.Guest;
import com.hotel.model.Reservation;
import com.hotel.model.Review;
import com.hotel.enums.ReservationStatus;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import javafx.concurrent.Task;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ReviewsGUI {
    private static final String NAVY="#102344", GOLD="#E6B75C", CREAM="#FCF7F3";
    private record Data(List<Review> all, List<Reservation> stays) {}

    public Node createPage(Guest guest) {
        VBox content = new VBox(18);
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color:"+CREAM);
        Label summary = heading("Hotel rating", 22);
        Label status = new Label();
        Button refresh = button("Refresh");
        Button write = button("Write a Review");
        VBox cards = new VBox(12);
        content.getChildren().addAll(heading("Guest Reviews",30),
                new Label("Share your experience at Elite Hotel."), summary,
                new HBox(12,write,refresh),status,heading("My Reviews",22),cards);
        Runnable load = () -> {
            refresh.setDisable(true); write.setDisable(true);
            cards.getChildren().clear(); status.setText("Loading reviews...");
            summary.setText("Hotel rating —");
            Task<Data> task = new Task<>() {
                @Override protected Data call() {
                    return new Data(Review.findAllReviews(), new ReservationManager().findAllReservations());
                }
            };
            task.setOnSucceeded(e -> {
                refresh.setDisable(false);
                Data data = task.getValue();
                double avg = data.all().stream().mapToInt(Review::getRating).average().orElse(0);
                summary.setText(data.all().isEmpty() ? "No hotel ratings yet" : String.format("★ %.1f / 5  ·  %d reviews",avg,data.all().size()));
                Set<Integer> reviewed = data.all().stream().map(r -> r.getReservation().getReservationId()).collect(Collectors.toSet());
                List<Reservation> eligible = data.stays().stream().filter(r -> owns(r,guest) && r.getStatus()==ReservationStatus.CHECKED_OUT && !reviewed.contains(r.getReservationId())).toList();
                write.setDisable(eligible.isEmpty());
                status.setText(eligible.isEmpty()?"No completed, unreviewed stays available.":"You can review your completed stays.");
                write.setOnAction(ev -> editor(eligible,null,refresh::fire));
                for (Review review : data.all()) {
                    if (!owns(review.getReservation(),guest)) continue;
                    Label stars = heading("★".repeat(review.getRating())+"☆".repeat(5-review.getRating()),22);
                    stars.setStyle("-fx-text-fill:#B88A32;-fx-font-size:22px;");
                    Label comment = new Label(review.getComment()==null?"No comment":review.getComment());
                    comment.setWrapText(true);
                    Button edit = button("Edit Review");
                    edit.setOnAction(ev -> editor(List.of(review.getReservation()),review,refresh::fire));
                    VBox card = new VBox(9,stars,new Label("Reservation #"+review.getReservation().getReservationId()+"  |  "+review.getDate()),comment,edit);
                    card.setPadding(new Insets(18)); card.setStyle("-fx-background-color:white;-fx-background-radius:12;-fx-border-color:#E8DED2;-fx-border-radius:12;");
                    cards.getChildren().add(card);
                }
                if(cards.getChildren().isEmpty()) cards.getChildren().add(new Label("You have not written any reviews yet."));
            });
            task.setOnFailed(e -> {refresh.setDisable(false);status.setText("Could not load reviews. Check the database connection and try Refresh.");task.getException().printStackTrace();});
            Thread t=new Thread(task);t.setDaemon(true);t.start();
        };
        refresh.setOnAction(e -> load.run()); load.run();
        ScrollPane scroll=new ScrollPane(content);scroll.setFitToWidth(true);return scroll;
    }

    private boolean owns(Reservation r, Guest guest) {
        return guest!=null && r!=null && r.getGuest()!=null && r.getGuest().getUserID()==guest.getUserID();
    }

    private void editor(List<Reservation> stays, Review existing, Runnable reload) {
        Dialog<Void> dialog=new Dialog<>();dialog.setTitle(existing==null?"Write a Review":"Edit Review");
        ComboBox<Reservation> reservation=new ComboBox<>();reservation.getItems().addAll(stays);
        reservation.setConverter(new StringConverter<>() {
            public String toString(Reservation r){return r==null?"":"Reservation #"+r.getReservationId()+" | "+r.getCheckInDate()+" – "+r.getCheckOutDate();}
            public Reservation fromString(String s){return null;}
        });
        reservation.getSelectionModel().selectFirst();reservation.setDisable(existing!=null);reservation.setMaxWidth(Double.MAX_VALUE);
        ToggleGroup group=new ToggleGroup(); HBox stars=new HBox(5);
        for(int i=1;i<=5;i++){
            ToggleButton star=new ToggleButton("★");star.setUserData(i);star.setToggleGroup(group);
            star.setStyle("-fx-font-size:24px;-fx-text-fill:#B88A32;");stars.getChildren().add(star);
            if(i==(existing==null?5:existing.getRating()))star.setSelected(true);
        }
        TextArea comment=new TextArea(existing==null||existing.getComment()==null?"":existing.getComment());comment.setPromptText("Tell us about your stay (optional)");comment.setWrapText(true);comment.setPrefRowCount(4);
        Label error=new Label();error.setWrapText(true);error.setStyle("-fx-text-fill:#A52A2A;");
        VBox form=new VBox(12,new Label("Reservation"),reservation,new Label("Rating (1–5 stars, left to right)"),stars,new Label("Comment"),comment,error);
        form.setPadding(new Insets(18));form.setPrefWidth(430);form.setStyle("-fx-background-color:"+CREAM);
        dialog.getDialogPane().setContent(form);
        ButtonType save=new ButtonType(existing==null?"Submit Review":"Save Changes",ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save,ButtonType.CANCEL);
        Button submit=(Button)dialog.getDialogPane().lookupButton(save);
        submit.setStyle("-fx-background-color:"+NAVY+";-fx-text-fill:white;");
        submit.addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            e.consume();
            if(reservation.getValue()==null||group.getSelectedToggle()==null){error.setText("Select a reservation and rating.");return;}
            try {
                int rating=(Integer)group.getSelectedToggle().getUserData();
                if(existing==null) Review.create(reservation.getValue(),rating,comment.getText());
                else existing.editReview(rating,comment.getText());
                dialog.close();reload.run();
            }catch(Exception ex){error.setText(ex.getMessage()==null?"Could not save review.":ex.getMessage());}
        });
        dialog.showAndWait();
    }
    private Label heading(String text,int size){Label l=new Label(text);l.setStyle("-fx-text-fill:"+NAVY+";-fx-font-size:"+size+"px;-fx-font-weight:bold;");return l;}
    private Button button(String text){Button b=new Button(text);b.setStyle("-fx-background-color:"+NAVY+";-fx-text-fill:white;-fx-background-radius:7;-fx-padding:9 16;");return b;}
}
