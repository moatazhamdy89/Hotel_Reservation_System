package gui.controller.guest;

import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.util.StringConverter;
import javafx.concurrent.Task;
import java.util.*;
import java.util.stream.Collectors;

public class ReviewsGUI {
    private static final String NAVY="#102344", GOLD="#E6B75C", CREAM="#FCF7F3";
    private record Data(List<Review> all, List<Reservation> stays) {}

    public Node createPage(Guest guest) {
        VBox content = new VBox(20);
        content.setPadding(new Insets(28));
        content.setStyle("-fx-background-color:"+CREAM);
        Label title=heading("Guest Reviews",32),
                intro=muted("Your experience matters. Share your memories with Elite Hotel.");
        Label average=label("—",44,GOLD), count=label("Loading reviews…",13,"#E0E5EF"), stars=label("☆☆☆☆☆",28,GOLD);
        VBox score=new VBox(6,label("OVERALL HOTEL RATING",13,"#E0E5EF"),average,stars,count);
        score.setAlignment(Pos.CENTER);
        score.setMinWidth(210);
        VBox distribution=new VBox(9);
        HBox.setHgrow(distribution,Priority.ALWAYS);
        HBox hero=new HBox(32,score,distribution);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(25));
        hero.setStyle("-fx-background-color:"+NAVY+";-fx-background-radius:18;");
        Button write=button("+  Write a Review",GOLD,NAVY); write.setDisable(true);
        Label status=muted("Loading your stays…");
        VBox invitation=panel(12,heading("Tell us about your stay",22),muted("Help us make every visit exceptional."),status,write);
        VBox cards=new VBox(12);
        content.getChildren().addAll(title,intro,hero,invitation,heading("My Reviews",24),cards);
        ScrollPane scroll=new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setStyle("-fx-background:"+CREAM+";-fx-background-color:"+CREAM+";-fx-padding:0;");
        Runnable load=new Runnable(){
            public void run(){
            write.setDisable(true);
            status.setText("Loading your stays…");
            cards.getChildren().clear();
            Task<Data> task=new Task<>(){protected Data call(){
                return new Data(Review.findAllReviews(),new ReservationManager().findAllReservations());
            }};
            task.setOnSucceeded(e->{
                Data data=task.getValue();
                int n=data.all().size();
                double avg=data.all().stream().mapToInt(Review::getRating).average().orElse(0);
                average.setText(n==0?"—":String.format(Locale.US,"%.1f / 5",avg)); count.setText(n+" hotel reviews"); stars.setText(starText((int)Math.round(avg)));
                distribution.getChildren().clear();
                for(int i=5;i>=1;i--){
                    final int rating=i;
                    long votes=data.all().stream().filter(r->r.getRating()==rating).count();
                    ProgressBar bar=new ProgressBar(n==0?0:(double)votes/n); bar.setMaxWidth(Double.MAX_VALUE); bar.setPrefHeight(10); bar.setStyle("-fx-accent:"+GOLD+";"); HBox.setHgrow(bar,Priority.ALWAYS);
                    Label number=label(i+" ★",13,GOLD), value=label(Long.toString(votes),13,"#FFFFFF"); value.setMinWidth(32);
                    HBox row=new HBox(10,number,bar,value); row.setAlignment(Pos.CENTER_LEFT); distribution.getChildren().add(row);
                }
                Set<Integer> reviewed=data.all().stream().map(r->r.getReservation().getReservationId()).collect(Collectors.toSet());
                List<Reservation> eligible=data.stays().stream().filter(r->owns(r,guest)&&r.getStatus()==ReservationStatus.CHECKED_OUT&&!reviewed.contains(r.getReservationId())).toList();
                write.setDisable(eligible.isEmpty()); status.setText(eligible.isEmpty()?"You can write a review after completing an unreviewed stay.":eligible.size()+" completed stay(s) ready to review.");
                write.setOnAction(ev->editor(scroll.getScene().getWindow(),eligible,null,this));
                for(Review r:data.all()) if(owns(r.getReservation(),guest)){
                    Button edit=button("Edit Review",NAVY,"white"); edit.setOnAction(ev->editor(scroll.getScene().getWindow(),List.of(r.getReservation()),r,this));
                    Label comment=muted(r.getComment()==null?"No comment provided.":r.getComment());
                    Region space=new Region(); HBox.setHgrow(space,Priority.ALWAYS);
                    HBox top=new HBox(10,label(starText(r.getRating()),24,"#B38D42"),space,muted(String.valueOf(r.getDate()))); top.setAlignment(Pos.CENTER_LEFT);
                    cards.getChildren().add(panel(10,top,heading("Reservation #"+r.getReservation().getReservationId(),17),comment,edit));
                }
                if(cards.getChildren().isEmpty()){VBox empty=panel(10,label("☆",42,"#B38D42"),heading("Your story starts here",20),muted("You have not written any reviews yet."));empty.setAlignment(Pos.CENTER);cards.getChildren().add(empty);}
            });
            task.setOnFailed(e->{status.setText("Could not load reviews. Check the database connection and reopen this page.");task.getException().printStackTrace();});
            Thread t=new Thread(task);t.setDaemon(true);t.start();
        }}; load.run(); return scroll;
    }
    private boolean owns(Reservation r,Guest g){return g!=null&&r!=null&&r.getGuest()!=null&&r.getGuest().getUserID()==g.getUserID();}
    private void editor(Window owner,List<Reservation> stays,Review existing,Runnable reload){
        Stage stage=new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(existing==null?"Write a Review":"Edit Review");
        ComboBox<Reservation> reservation=new ComboBox<>();
        reservation.getItems().addAll(stays);
        reservation.setConverter(new StringConverter<>(){public String toString(Reservation r){
            return r==null?"":"#"+r.getReservationId()+" | "+r.getCheckInDate()+" – "+r.getCheckOutDate();
        }public Reservation fromString(String s){return null;}});
        reservation.getSelectionModel().selectFirst();reservation.setDisable(existing!=null);reservation.setMaxWidth(Double.MAX_VALUE);reservation.setPrefHeight(42);reservation.setStyle("-fx-background-color:white;-fx-border-color:#DED4C3;-fx-border-radius:8;-fx-background-radius:8;");
        int[] rating={existing==null?5:existing.getRating()}; HBox stars=new HBox(8);stars.setAlignment(Pos.CENTER); Label ratingText=heading("",16);
        List<Button> starButtons=new ArrayList<>(); Runnable paint=()->{for(int i=0;i<5;i++){Button b=starButtons.get(i);b.setText(i<rating[0]?"★":"☆");b.setStyle("-fx-background-color:transparent;-fx-text-fill:#B38D42;-fx-font-size:34px;-fx-padding:2 5;-fx-cursor:hand;");}ratingText.setText(new String[]{"Poor","Fair","Good","Very good","Excellent"}[rating[0]-1]+"  ·  "+rating[0]+" / 5");};
        for(int i=1;i<=5;i++){final int v=i;Button b=new Button();b.setAccessibleText("Rate "+i+" out of 5");b.setOnAction(e->{rating[0]=v;paint.run();});starButtons.add(b);stars.getChildren().add(b);}paint.run();
        VBox ratingBox=panel(5,heading("How was your stay?",18),stars,ratingText);ratingBox.setAlignment(Pos.CENTER);
        TextArea comment=new TextArea(existing==null||existing.getComment()==null?"":existing.getComment());comment.setPromptText("Tell us about your experience…");comment.setWrapText(true);comment.setPrefRowCount(4);comment.setStyle("-fx-control-inner-background:white;-fx-background-color:white;-fx-border-color:#DED4C3;-fx-border-radius:8;");
        Label error=label("",13,"#A52A2A");error.setWrapText(true); Button save=button(existing==null?"Submit Review":"Save Changes",NAVY,GOLD),cancel=button("Cancel","#EDE5D8",NAVY);save.setMaxWidth(Double.MAX_VALUE);cancel.setMaxWidth(Double.MAX_VALUE);
        save.setOnAction(e->{if(reservation.getValue()==null){error.setText("Select a reservation.");return;}try{if(existing==null)Review.create(reservation.getValue(),rating[0],comment.getText());else existing.editReview(rating[0],comment.getText());}catch(Exception ex){error.setText(ex.getMessage()==null?"Could not save review.":ex.getMessage());return;}stage.close();reload.run();showSuccess(owner,existing==null?"Review Submitted!":"Review Updated!",rating[0]);});cancel.setOnAction(e->stage.close());
        VBox brand=new VBox(4,label("♛",34,"#B38D42"),heading("Elite Hotel",24));brand.setAlignment(Pos.CENTER);
        VBox form=new VBox(13,brand,new Separator(),heading(existing==null?"Share your experience":"Edit your review",25),muted("We value your feedback."),heading("Completed reservation",14),reservation,ratingBox,heading("Your comment (optional)",14),comment,error,save,cancel);form.setPadding(new Insets(24));form.setStyle("-fx-background-color:"+CREAM);ScrollPane sc=new ScrollPane(form);sc.setFitToWidth(true);sc.setStyle("-fx-background:"+CREAM+";-fx-background-color:"+CREAM);stage.setScene(new Scene(sc,480,Math.min(730,Screen.getPrimary().getVisualBounds().getHeight()-80)));stage.showAndWait();
    }
    private void showSuccess(Window owner,String title,int rating){
        Stage stage=new Stage(StageStyle.TRANSPARENT);stage.initOwner(owner);stage.initModality(Modality.WINDOW_MODAL);
        Label tick=label("✓",34,"#B38D42");tick.setAlignment(Pos.CENTER);tick.setMinSize(62,62);tick.setStyle("-fx-background-color:#F4E8CA;-fx-background-radius:50;-fx-border-color:#C9A65C;-fx-border-radius:50;-fx-font-size:34px;-fx-text-fill:#B38D42;");
        Button done=button("Done",NAVY,GOLD);done.setMaxWidth(Double.MAX_VALUE);done.setOnAction(e->stage.close());
        Label brand=heading("Elite Hotel",25);brand.setStyle("-fx-font-family:Georgia;-fx-font-style:italic;-fx-font-weight:bold;-fx-font-size:25px;-fx-text-fill:"+NAVY);
        VBox body=new VBox(14,label("♛",36,"#B38D42"),brand,new Separator(),tick,heading(title,23),label(starText(rating),27,"#B38D42"),muted("Thank you for sharing your experience."),done,muted("Exceptional stays. Unforgettable experiences."));body.setAlignment(Pos.CENTER);body.setPadding(new Insets(24));body.setPrefWidth(390);body.setStyle("-fx-background-color:#FCF9F1;-fx-background-radius:20;-fx-border-color:#D6B875;-fx-border-radius:20;");body.setEffect(new javafx.scene.effect.DropShadow(12,javafx.scene.paint.Color.rgb(0,0,0,.22)));StackPane shell=new StackPane(body);shell.setPadding(new Insets(12));shell.setStyle("-fx-background-color:transparent;");Scene scene=new Scene(shell);scene.setFill(javafx.scene.paint.Color.TRANSPARENT);stage.setScene(scene);stage.showAndWait();
    }
    private String starText(int n){n=Math.max(0,Math.min(5,n));return "★".repeat(n)+"☆".repeat(5-n);}
    private VBox panel(double gap,Node... nodes){VBox b=new VBox(gap,nodes);b.setPadding(new Insets(20));b.setStyle("-fx-background-color:white;-fx-background-radius:14;-fx-border-color:#E5DCCF;-fx-border-radius:14;");return b;}
    private Label label(String text,int size,String color){Label l=new Label(text);l.setWrapText(true);l.setStyle("-fx-font-size:"+size+"px;-fx-text-fill:"+color+";");return l;}
    private Label heading(String text,int size){Label l=label(text,size,NAVY);l.setStyle(l.getStyle()+"-fx-font-weight:bold;");return l;}
    private Label muted(String text){return label(text,13,"#716C65");}
    private Button button(String text,String bg,String fg){Button b=new Button(text);b.setStyle("-fx-background-color:"+bg+";-fx-text-fill:"+fg+";-fx-background-radius:8;-fx-padding:12 20;-fx-font-weight:bold;-fx-cursor:hand;");return b;}
}
