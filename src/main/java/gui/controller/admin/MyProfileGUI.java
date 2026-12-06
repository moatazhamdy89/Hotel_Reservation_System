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

        VBox page = new VBox(13);

        page.setPadding(new Insets(18, 25, 18, 25));
        page.setStyle("-fx-background-color: " + CREAM + ";");

        // PAGE HEADER

        page.getChildren().addAll(
                label("My Profile", 27, NAVY, true),
                label("Manage your administrator account at Elite Hotel.",
                        13, "#666666", false)
        );

        // PROFILE HEADER

        String name = admin.getFirstName() + " " + admin.getLastName();

        String initials = initial(admin.getFirstName())
                + initial(admin.getLastName());

        StackPane avatar = new StackPane(
                label(initials, 25, NAVY, true)
        );

        avatar.setMinSize(68, 68);
        avatar.setMaxSize(68, 68);

        avatar.setStyle(
                "-fx-background-color: " + GOLD
                        + "; -fx-background-radius: 50;"
        );

        VBox identity = new VBox(4,
                label("ELITE HOTEL • ADMINISTRATOR",
                        11, GOLD, true),
                label(name, 22, "white", true),
                label("Admin #" + admin.getUserID(),
                        13, "#D8DFEB", false)
        );

        HBox hero = new HBox(17, avatar, identity);

        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(17, 22, 17, 22));

        hero.setStyle(
                "-fx-background-color: " + NAVY
                        + "; -fx-background-radius: 14;"
        );

        page.getChildren().add(hero);

        // PERSONAL INFORMATION

        VBox personal = card("Personal Information");

        personal.getChildren().addAll(
                field("First name", admin.getFirstName()),
                field("Last name", admin.getLastName()),
                field("Gender", admin.getGender()),
                field("Age", String.valueOf(admin.getAge())),
                field("National ID", admin.getNationalID())
        );

        // ACCOUNT INFORMATION

        VBox account = card("Account Information");

        account.getChildren().addAll(
                field("Email address", admin.getEmail()),
                field("User ID", String.valueOf(admin.getUserID())),
                field("Account type", admin.getRole())
        );

        // DETAILS

        HBox details = new HBox(15, personal, account);

        details.setAlignment(Pos.TOP_LEFT);
        details.setFillHeight(false);

        personal.setMinWidth(0);
        account.setMinWidth(0);

        HBox.setHgrow(personal, Priority.ALWAYS);
        HBox.setHgrow(account, Priority.ALWAYS);

        page.getChildren().add(details);

        // SCROLL PANE

        ScrollPane scroll = new ScrollPane(page);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        scroll.setStyle(
                "-fx-background: " + CREAM
                        + "; -fx-background-color: " + CREAM
                        + "; -fx-background-insets: 0;"
        );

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
}