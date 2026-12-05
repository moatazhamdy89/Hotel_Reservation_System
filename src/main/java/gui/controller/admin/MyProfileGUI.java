package gui.controller.admin;

import com.hotel.model.Admin;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

public class MyProfileGUI {

    private static final String NAVY = "#102344";
    private static final String GOLD = "#E6B75C";
    private static final String CREAM = "#FCF7F3";

    public Node createPage(Admin admin) {

        if (admin == null || !admin.isLoggedIn()) {
            throw new IllegalArgumentException("Please log in first.");
        }

        VBox page = new VBox(22);

        page.setPadding(new Insets(28));
        page.setStyle("-fx-background-color: " + CREAM + ";");

        page.getChildren().addAll(
                label("My Profile", 30, NAVY, true),
                label("Manage your administrator account at Elite Hotel.",
                        14, "#666666", false)
        );

        // Profile Header

        String name = admin.getFirstName() + " " + admin.getLastName();

        String initials = initial(admin.getFirstName())
                + initial(admin.getLastName());

        StackPane avatar = new StackPane(
                label(initials, 28, NAVY, true));

        avatar.setMinSize(78, 78);
        avatar.setMaxSize(78, 78);

        avatar.setStyle("-fx-background-color: " + GOLD
                + "; -fx-background-radius: 50;");

        VBox identity = new VBox(6,
                label("ELITE HOTEL • ADMINISTRATOR", 12, GOLD, true),
                label(name, 25, "white", true),
                label("Admin #" + admin.getUserID(),
                        14, "#D8DFEB", false)
        );

        HBox hero = new HBox(20, avatar, identity);

        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(25));

        hero.setStyle("-fx-background-color: " + NAVY
                + "; -fx-background-radius: 16;");

        page.getChildren().add(hero);

        // Personal Information

        VBox personal = card("Personal Information");

        personal.getChildren().addAll(
                field("First name", admin.getFirstName()),
                field("Last name", admin.getLastName()),
                field("Gender", admin.getGender()),
                field("Age", String.valueOf(admin.getAge())),
                field("National ID", admin.getNationalID())
        );

        // Account Information

        VBox account = card("Account Information");

        account.getChildren().addAll(
                field("Email address", admin.getEmail()),
                field("User ID", String.valueOf(admin.getUserID())),
                field("Account type", admin.getRole())
        );

        HBox details = new HBox(18, personal, account);

        for (VBox box : new VBox[]{personal, account}) {

            box.setMinWidth(0);
            box.setPrefWidth(0);
            box.setMaxWidth(Double.MAX_VALUE);

            HBox.setHgrow(box, Priority.ALWAYS);
        }

        page.getChildren().add(details);

        ScrollPane scroll = new ScrollPane(page);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        scroll.setStyle("-fx-background: " + CREAM
                + "; -fx-background-color: " + CREAM + ";");

        return scroll;
    }

    private String initial(String value) {

        return value == null || value.isBlank()
                ? ""
                : value.substring(0, 1)
                .toUpperCase(java.util.Locale.ROOT);
    }

    private Label label(String value, int size,
                        String color, boolean bold) {

        Label label = new Label(
                value == null || value.isBlank() ? "—" : value);

        label.setWrapText(true);

        label.setStyle(
                "-fx-font-size: " + size + "px;"
                        + "-fx-text-fill: " + color + ";"
                        + "-fx-font-weight: "
                        + (bold ? "bold" : "normal") + ";"
        );

        return label;
    }

    private VBox card(String title) {

        VBox box = new VBox(15,
                label(title, 20, NAVY, true));

        box.setPadding(new Insets(22));

        box.setStyle(
                "-fx-background-color: white;"
                        + "-fx-background-radius: 14;"
                        + "-fx-border-radius: 14;"
                        + "-fx-border-color: #E7DED1;"
        );

        return box;
    }

    private VBox field(String title, String value) {

        VBox box = new VBox(5,
                label(title, 12, "#777777", false),
                label(value, 15, NAVY, true));

        box.setPadding(new Insets(0, 0, 9, 0));

        box.setStyle(
                "-fx-border-color: transparent transparent #EFEAE2 transparent;"
        );

        return box;
    }
}