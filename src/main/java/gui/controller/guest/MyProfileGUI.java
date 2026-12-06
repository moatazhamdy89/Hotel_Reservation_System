package gui.controller.guest;

import com.hotel.model.Guest;
import com.hotel.model.LoyaltyProgram;
import com.hotel.repository.HibernateRepository;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

public class MyProfileGUI {

    private static final String NAVY = "#102344";
    private static final String GOLD = "#E6B75C";
    private static final String CREAM = "#FCF7F3";

    public Node createPage(Guest guest) {

        if (guest == null) {
            throw new IllegalArgumentException("Please log in first.");
        }

        VBox page = new VBox(13);

        page.setPadding(new Insets(18, 25, 18, 25));
        page.setStyle("-fx-background-color: " + CREAM + ";");

        // PAGE HEADER

        page.getChildren().addAll(
                label("My Profile", 27, NAVY, true),
                label("Manage your guest experience at Elite Hotel.",
                        13, "#666666", false)
        );

        // GUEST IDENTITY

        String name = guest.getFirstName() + " "
                + guest.getLastName();

        String initials = initial(guest.getFirstName())
                + initial(guest.getLastName());

        StackPane avatar = new StackPane(
                label(initials, 25, NAVY, true)
        );

        avatar.setMinSize(68, 68);
        avatar.setMaxSize(68, 68);

        avatar.setStyle(
                "-fx-background-color: " + GOLD + ";"
                        + "-fx-background-radius: 50;"
        );

        VBox identity = new VBox(4,
                label("ELITE HOTEL • GUEST", 11, GOLD, true),
                label(name, 22, "white", true),
                label("Guest #" + guest.getUserID(),
                        13, "#D8DFEB", false)
        );

        HBox hero = new HBox(17, avatar, identity);

        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(17, 22, 17, 22));

        hero.setStyle(
                "-fx-background-color: " + NAVY + ";"
                        + "-fx-background-radius: 14;"
        );

        page.getChildren().add(hero);

        // PERSONAL INFORMATION

        VBox personal = card("Personal Information");

        personal.getChildren().addAll(
                field("First name", guest.getFirstName()),
                field("Last name", guest.getLastName()),
                field("Gender", guest.getGender()),
                field("Age", String.valueOf(guest.getAge())),
                field("Nationality", guest.getNationality())
        );

        // CONTACT INFORMATION

        VBox contact = card("Contact Information");

        contact.getChildren().addAll(
                field("Email address", guest.getEmail()),
                field("Phone number", guest.getPhone()),
                field("Account type", guest.getRole())
        );

        // DETAILS

        HBox details = new HBox(15, personal, contact);

        details.setAlignment(Pos.TOP_LEFT);
        details.setFillHeight(false);

        personal.setMinWidth(0);
        contact.setMinWidth(0);

        HBox.setHgrow(personal, Priority.ALWAYS);
        HBox.setHgrow(contact, Priority.ALWAYS);

        page.getChildren().add(details);

        // LOYALTY PROGRAM

        VBox loyalty = card("Elite Loyalty Program");

        try {

            LoyaltyProgram program = new HibernateRepository()
                    .findById(LoyaltyProgram.class, guest.getUserID());

            if (program == null) {

                loyalty.getChildren().add(
                        label("No loyalty membership found.",
                                14, "#666666", false)
                );

            } else {

                int points = program.getPoints();

                String level = String.valueOf(
                        program.getMembershipLevel()
                );

                String discount = program.calculateDiscount() == null
                        ? "Unavailable"
                        : program.calculateDiscount()
                        .movePointRight(2)
                        .stripTrailingZeros()
                        .toPlainString() + "%";

                HBox stats = new HBox(16,
                        stat("Membership", level),
                        stat("Loyalty points", String.valueOf(points)),
                        stat("Discount", discount)
                );

                loyalty.getChildren().add(stats);

                // MEMBERSHIP PROGRESS

                int target = points < 100 ? 100 : 300;

                ProgressBar progress = new ProgressBar(
                        Math.max(0, Math.min(1,
                                (double) points / target))
                );

                progress.setMaxWidth(Double.MAX_VALUE);
                progress.setStyle("-fx-accent: #C49A48;");

                loyalty.getChildren().addAll(
                        progress,
                        label(
                                points >= 300
                                        ? "You have reached Gold membership."
                                        : (target - points) + " points to "
                                        + (target == 100 ? "Silver" : "Gold")
                                        + " membership",
                                13, "#666666", false
                        )
                );
            }

        } catch (RuntimeException ex) {

            loyalty.getChildren().add(
                    label("Loyalty details are currently unavailable. "
                                    + "Please reopen this page later.",
                            13, "#9B4B36", false)
            );
        }

        page.getChildren().add(loyalty);

        // SCROLL PANE

        ScrollPane scroll = new ScrollPane(page);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        scroll.setStyle(
                "-fx-background: " + CREAM + ";"
                        + "-fx-background-color: " + CREAM + ";"
                        + "-fx-background-insets: 0;"
        );

        return scroll;
    }

    // GET NAME INITIAL

    private String initial(String value) {

        return value == null || value.isBlank()
                ? ""
                : value.substring(0, 1)
                .toUpperCase(java.util.Locale.ROOT);
    }

    // CREATE LABEL

    private Label label(String value, int size,
                        String color, boolean bold) {

        Label label = new Label(
                value == null || value.isBlank() ? "—" : value
        );

        label.setWrapText(true);

        label.setStyle(
                "-fx-font-family: 'Segoe UI';"
                        + "-fx-font-size: " + size + "px;"
                        + "-fx-text-fill: " + color + ";"
                        + "-fx-font-weight: "
                        + (bold ? "bold" : "normal") + ";"
        );

        return label;
    }

    // CREATE INFORMATION CARD

    private VBox card(String title) {

        VBox box = new VBox(10,
                label(title, 18, NAVY, true)
        );

        box.setPadding(new Insets(17));

        box.setStyle(
                "-fx-background-color: white;"
                        + "-fx-background-radius: 14;"
                        + "-fx-border-radius: 14;"
                        + "-fx-border-color: #E7DED1;"
        );

        return box;
    }

    // CREATE INFORMATION FIELD

    private VBox field(String title, String value) {

        VBox box = new VBox(3,
                label(title, 11, "#777777", false),
                label(value, 14, NAVY, true)
        );

        box.setPadding(new Insets(0, 0, 6, 0));

        box.setStyle(
                "-fx-border-color: transparent transparent #EFEAE2 transparent;"
        );

        return box;
    }

    // CREATE LOYALTY STATISTICS CARD

    private VBox stat(String title, String value) {

        VBox box = new VBox(6,
                label(title, 12, "#D8DFEB", false),
                label(value, 20, GOLD, true)
        );

        box.setPadding(new Insets(13));

        box.setMinWidth(0);
        box.setPrefWidth(0);
        box.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(box, Priority.ALWAYS);

        box.setStyle(
                "-fx-background-color: " + NAVY + ";"
                        + "-fx-background-radius: 10;"
        );

        return box;
    }
}