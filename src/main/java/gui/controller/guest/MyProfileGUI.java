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

        VBox page = new VBox(22);

        page.setPadding(new Insets(28));
        page.setStyle("-fx-background-color: " + CREAM + ";");

        // Page Header

        page.getChildren().addAll(
                label("My Profile", 30, NAVY, true),
                label("Manage your guest experience at Elite Hotel.",
                        14, "#666666", false)
        );

        // Guest Identity

        String name = guest.getFirstName() + " "
                + guest.getLastName();

        String initials = initial(guest.getFirstName())
                + initial(guest.getLastName());

        StackPane avatar = new StackPane(
                label(initials, 28, NAVY, true)
        );

        avatar.setMinSize(78, 78);
        avatar.setMaxSize(78, 78);

        avatar.setStyle(
                "-fx-background-color: " + GOLD + ";"
                        + "-fx-background-radius: 50;"
        );

        VBox identity = new VBox(6,
                label("ELITE HOTEL • GUEST", 12, GOLD, true),
                label(name, 25, "white", true),
                label("Guest #" + guest.getUserID(),
                        14, "#D8DFEB", false)
        );

        HBox hero = new HBox(20, avatar, identity);

        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(25));

        hero.setStyle(
                "-fx-background-color: " + NAVY + ";"
                        + "-fx-background-radius: 16;"
        );

        page.getChildren().add(hero);

        // Personal Information

        VBox personal = card("Personal Information");

        personal.getChildren().addAll(
                field("First name", guest.getFirstName()),
                field("Last name", guest.getLastName()),
                field("Gender", guest.getGender()),
                field("Age", String.valueOf(guest.getAge())),
                field("Nationality", guest.getNationality())
        );

        // Contact Information

        VBox contact = card("Contact Information");

        contact.getChildren().addAll(
                field("Email address", guest.getEmail()),
                field("Phone number", guest.getPhone()),
                field("Account type", guest.getRole())
        );

        HBox details = new HBox(18, personal, contact);

        for (VBox box : new VBox[]{personal, contact}) {

            box.setMinWidth(0);
            box.setPrefWidth(0);
            box.setMaxWidth(Double.MAX_VALUE);

            HBox.setHgrow(box, Priority.ALWAYS);
        }

        page.getChildren().add(details);

        // Loyalty Program

        VBox loyalty = card("Elite Loyalty Program");

        try {

            // Shared primary key: guest_id.
            // Avoid accessing a detached lazy association.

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

                // Membership Progress

                int target = points < 100 ? 100 : 300;

                ProgressBar progress = new ProgressBar(
                        Math.max(0, Math.min(1, (double) points / target))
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

        // Scroll Pane

        ScrollPane scroll = new ScrollPane(page);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        scroll.setStyle(
                "-fx-background: " + CREAM + ";"
                        + "-fx-background-color: " + CREAM + ";"
        );

        return scroll;
    }

    // Get Name Initial

    private String initial(String value) {

        return value == null || value.isBlank()
                ? ""
                : value.substring(0, 1)
                .toUpperCase(java.util.Locale.ROOT);
    }

    // Create Label

    private Label label(String value, int size,
                        String color, boolean bold) {

        Label label = new Label(
                value == null || value.isBlank() ? "—" : value
        );

        label.setWrapText(true);

        label.setStyle(
                "-fx-font-size: " + size + "px;"
                        + "-fx-text-fill: " + color + ";"
                        + "-fx-font-weight: "
                        + (bold ? "bold" : "normal") + ";"
        );

        return label;
    }

    // Create Information Card

    private VBox card(String title) {

        VBox box = new VBox(15,
                label(title, 20, NAVY, true)
        );

        box.setPadding(new Insets(22));

        box.setStyle(
                "-fx-background-color: white;"
                        + "-fx-background-radius: 14;"
                        + "-fx-border-radius: 14;"
                        + "-fx-border-color: #E7DED1;"
        );

        return box;
    }

    // Create Information Field

    private VBox field(String title, String value) {

        VBox box = new VBox(5,
                label(title, 12, "#777777", false),
                label(value, 15, NAVY, true)
        );

        box.setPadding(new Insets(0, 0, 9, 0));

        box.setStyle(
                "-fx-border-color: transparent transparent #EFEAE2 transparent;"
        );

        return box;
    }

    // Create Loyalty Statistics Card

    private VBox stat(String title, String value) {

        VBox box = new VBox(8,
                label(title, 13, "#D8DFEB", false),
                label(value, 22, GOLD, true)
        );

        box.setPadding(new Insets(16));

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