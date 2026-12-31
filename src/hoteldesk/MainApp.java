package hoteldesk;

import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class MainApp extends Application {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/grand_axum_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    private static class AuthResult {
        final boolean ok;
        final String role;

        AuthResult(boolean ok, String role) {
            this.ok = ok;
            this.role = role;
        }
    }

    private static class ActivityLogItem {
        final int id;
        final String actor;
        final String role;
        final String action;
        final String details;
        final String createdAt;

        ActivityLogItem(int id, String actor, String role, String action, String details, String createdAt) {
            this.id = id;
            this.actor = actor;
            this.role = role;
            this.action = action;
            this.details = details;
            this.createdAt = createdAt;
        }
    }

    private Stage stage;
    private String currentUser = "guest";
    private String currentRole = "RECEPTION";

    private final ObservableList<RoomItem> rooms = FXCollections.observableArrayList();
    private final ObservableList<BookingItem> bookings = FXCollections.observableArrayList();
    private final FilteredList<BookingItem> filteredBookings = new FilteredList<>(bookings, p -> true);
    private final ObservableList<ActivityLogItem> activityLogs = FXCollections.observableArrayList();

    private final TableView<RoomItem> roomTable = new TableView<>();
    private final TableView<BookingItem> bookingTable = new TableView<>();
    private final TableView<ActivityLogItem> logTable = new TableView<>();
    private final ComboBox<RoomItem> roomCombo = new ComboBox<>();

    private final Label activeCountLabel = new Label("Active Reservations (0 Found)");
    private final Label cleanCountBadge = new Label("0 Clean");
    private final Label dirtyCountBadge = new Label("0 Dirty");
    private final Label cleaningCountBadge = new Label("0 Cleaning");

    private String searchQuery = "";
    private String roomTypeFilter = "All Rooms";

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        buildTables();
        stage.setTitle("Grand Axum Hotel & Resort - Management System");
        stage.setScene(loginScene());
        stage.setMinWidth(1020);
        stage.setMinHeight(660);
        stage.show();
    }

    private Connection connect() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {
            try {
                Class.forName("com.mysql.jdbc.Driver");
            } catch (ClassNotFoundException ignored2) {
            }
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    private void ensureActivityLogTable(Connection c) throws SQLException {
        String ddl =
            "CREATE TABLE IF NOT EXISTS activity_logs (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, " +
            "actor VARCHAR(100) NOT NULL, " +
            "role VARCHAR(40) NOT NULL, " +
            "action VARCHAR(60) NOT NULL, " +
            "details VARCHAR(255) NOT NULL, " +
            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
        try (Statement st = c.createStatement()) {
            st.execute(ddl);
        }
    }

    private void logActivity(String action, String details) {
        String sql = "INSERT INTO activity_logs (actor, role, action, details) VALUES (?, ?, ?, ?)";
        try (Connection c = connect()) {
            ensureActivityLogTable(c);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, currentUser);
                ps.setString(2, currentRole);
                ps.setString(3, action);
                ps.setString(4, details);
                ps.executeUpdate();
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private AuthResult authenticate(String user, String pass) {
        String sql = "SELECT role FROM users WHERE username = ? AND password = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user);
            ps.setString(2, pass);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new AuthResult(true, rs.getString("role"));
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return new AuthResult(false, "");
    }

    private Background imageBackground(String resourcePath) {
        try {
            URL url = getClass().getResource(resourcePath);
            if (url == null) {
                System.err.println("Missing resource: " + resourcePath);
                return null;
            }
            Image img = new Image(url.toExternalForm(), false);
            if (img.isError()) {
                System.err.println("Image error (" + resourcePath + "): " + img.getException());
                return null;
            }
            BackgroundSize size = new BackgroundSize(100, 100, true, true, false, true);
            BackgroundImage bi = new BackgroundImage(
                img, BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER, size
            );
            return new Background(bi);
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

    private String roomTypeForNumber(int roomNumber) {
        for (RoomItem r : rooms) {
            if (r.getRoomNumber() == roomNumber) return r.getRoomType();
        }
        return "";
    }

    private double priceForRoomNumber(int roomNumber) {
        for (RoomItem r : rooms) {
            if (r.getRoomNumber() == roomNumber) return r.getPricePerNight();
        }
        return 0.0;
    }

    private void applyBookingFilter() {
        String q = searchQuery == null ? "" : searchQuery.trim().toLowerCase();
        String type = roomTypeFilter == null ? "All Rooms" : roomTypeFilter;

        filteredBookings.setPredicate(b -> {
            boolean matchesType = "All Rooms".equalsIgnoreCase(type)
                || roomTypeForNumber(b.getRoomNumber()).equalsIgnoreCase(type);
            if (!matchesType) return false;

            if (q.isEmpty()) return true;
            return b.getGuestName().toLowerCase().contains(q)
                || b.getPhone().toLowerCase().contains(q)
                || String.valueOf(b.getRoomNumber()).contains(q)
                || b.getCheckIn().toLowerCase().contains(q);
        });
        activeCountLabel.setText("Active Reservations (" + filteredBookings.size() + " Found)");
    }

    private void reloadData() {
        rooms.clear();
        bookings.clear();
        activityLogs.clear();

        try (Connection c = connect()) {
            ensureActivityLogTable(c);

            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM rooms ORDER BY room_number")) {
                while (rs.next()) {
                    String updated = "—";
                    try {
                        Timestamp ts = rs.getTimestamp("updated_at");
                        if (ts != null) updated = ts.toString().substring(0, 16);
                    } catch (SQLException ignored) {
                    }
                    rooms.add(new RoomItem(
                        rs.getInt("room_number"),
                        rs.getString("room_type"),
                        rs.getDouble("price_per_night"),
                        rs.getString("availability_status"),
                        rs.getString("housekeeping_status"),
                        updated
                    ));
                }
            }

            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM reservations ORDER BY id DESC")) {
                while (rs.next()) {
                    bookings.add(new BookingItem(
                        rs.getInt("id"),
                        rs.getString("guest_name"),
                        rs.getString("phone"),
                        rs.getInt("room_number"),
                        rs.getString("check_in_date"),
                        rs.getInt("nights"),
                        rs.getDouble("total_amount")
                    ));
                }
            }

            if ("MANAGER".equalsIgnoreCase(currentRole)) {
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM activity_logs ORDER BY id DESC LIMIT 200")) {
                    while (rs.next()) {
                        Timestamp ts = rs.getTimestamp("created_at");
                        String timeStr = ts == null ? "—" : ts.toString().substring(0, 16);
                        activityLogs.add(new ActivityLogItem(
                            rs.getInt("id"),
                            rs.getString("actor"),
                            rs.getString("role"),
                            rs.getString("action"),
                            rs.getString("details"),
                            timeStr
                        ));
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            alert(Alert.AlertType.ERROR, "Database Error", "Cannot connect to MySQL. Start Apache & MySQL in XAMPP.");
        }

        ObservableList<RoomItem> available = FXCollections.observableArrayList();
        int clean = 0, dirty = 0, cleaning = 0;
        for (RoomItem r : rooms) {
            if ("Available".equalsIgnoreCase(r.getAvailability()) && "Clean".equalsIgnoreCase(r.getHousekeeping())) {
                available.add(r);
            }
            if ("Clean".equalsIgnoreCase(r.getHousekeeping())) clean++;
            else if ("Dirty".equalsIgnoreCase(r.getHousekeeping())) dirty++;
            else cleaning++;
        }
        roomCombo.setItems(available);
        cleanCountBadge.setText(clean + " Clean");
        dirtyCountBadge.setText(dirty + " Dirty");
        cleaningCountBadge.setText(cleaning + " Cleaning");
        applyBookingFilter();
    }

    private void buildTables() {
        // --- RESERVATIONS TABLE ---
        TableColumn<BookingItem, String> cGuest = new TableColumn<>("Guest Name");
        cGuest.setCellValueFactory(d -> d.getValue().guestNameProperty());
        cGuest.setPrefWidth(175);

        TableColumn<BookingItem, String> cPhone = new TableColumn<>("Phone Number");
        cPhone.setCellValueFactory(d -> d.getValue().phoneProperty());
        cPhone.setPrefWidth(130);

        TableColumn<BookingItem, String> cRoom = new TableColumn<>("Room #");
        cRoom.setCellValueFactory(d -> {
            int num = d.getValue().getRoomNumber();
            String type = roomTypeForNumber(num);
            return new SimpleStringProperty(type.isEmpty() ? "Room " + num : "Room " + num + " (" + type + ")");
        });
        cRoom.setPrefWidth(160);

        TableColumn<BookingItem, String> cDate = new TableColumn<>("Check-In Date");
        cDate.setCellValueFactory(d -> d.getValue().checkInProperty());
        cDate.setPrefWidth(120);

        TableColumn<BookingItem, String> cNights = new TableColumn<>("Nights");
        cNights.setCellValueFactory(d -> {
            int n = d.getValue().getNights();
            return new SimpleStringProperty(n + (n == 1 ? " Night" : " Nights"));
        });
        cNights.setPrefWidth(90);

        TableColumn<BookingItem, String> cTotal = new TableColumn<>("Total (ETB)");
        cTotal.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.1f ETB", d.getValue().getTotal())));
        cTotal.setPrefWidth(125);

        TableColumn<BookingItem, String> cStatus = new TableColumn<>("Status");
        cStatus.setCellValueFactory(d -> new SimpleStringProperty("Active"));
        cStatus.setPrefWidth(95);
        cStatus.setCellFactory(col -> new TableCell<BookingItem, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(item);
                    badge.setStyle("-fx-background-color: #2e7d32; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3 10 3 10; -fx-background-radius: 4; -fx-font-size: 11px;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                    setText(null);
                }
            }
        });

        bookingTable.getColumns().clear();
        bookingTable.getColumns().addAll(cGuest, cPhone, cRoom, cDate, cNights, cTotal, cStatus);
        bookingTable.setItems(filteredBookings);
        bookingTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        bookingTable.setPlaceholder(new Label("No active reservations match the current filter."));

        // --- ROOM HOUSEKEEPING TABLE ---
        TableColumn<RoomItem, Number> rNum = new TableColumn<>("Room #");
        rNum.setCellValueFactory(d -> d.getValue().roomNumberProperty());
        rNum.setPrefWidth(80);

        TableColumn<RoomItem, String> rType = new TableColumn<>("Room Type");
        rType.setCellValueFactory(d -> d.getValue().roomTypeProperty());
        rType.setPrefWidth(130);

        TableColumn<RoomItem, String> rPrice = new TableColumn<>("Price / Night (ETB)");
        rPrice.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.2f", d.getValue().getPricePerNight())));
        rPrice.setPrefWidth(140);

        TableColumn<RoomItem, String> rAvail = new TableColumn<>("Availability");
        rAvail.setCellValueFactory(d -> d.getValue().availabilityProperty());
        rAvail.setPrefWidth(120);
        rAvail.setCellFactory(col -> badgeCell(true));

        TableColumn<RoomItem, String> rHk = new TableColumn<>("Housekeeping Status");
        rHk.setCellValueFactory(d -> d.getValue().housekeepingProperty());
        rHk.setPrefWidth(150);
        rHk.setCellFactory(col -> badgeCell(false));

        TableColumn<RoomItem, String> rUpdated = new TableColumn<>("Last Updated");
        rUpdated.setCellValueFactory(d -> d.getValue().lastUpdatedProperty());
        rUpdated.setPrefWidth(160);

        roomTable.getColumns().clear();
        roomTable.getColumns().addAll(rNum, rType, rPrice, rAvail, rHk, rUpdated);
        roomTable.setItems(rooms);
        roomTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // --- ACTIVITY LOG TABLE ---
        TableColumn<ActivityLogItem, String> lTime = new TableColumn<>("Timestamp");
        lTime.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().createdAt));
        lTime.setPrefWidth(145);

        TableColumn<ActivityLogItem, String> lActor = new TableColumn<>("Staff");
        lActor.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().actor + " (" + d.getValue().role + ")"));
        lActor.setPrefWidth(170);

        TableColumn<ActivityLogItem, String> lAction = new TableColumn<>("Action");
        lAction.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().action));
        lAction.setPrefWidth(145);

        TableColumn<ActivityLogItem, String> lDetails = new TableColumn<>("Details");
        lDetails.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().details));
        lDetails.setPrefWidth(420);

        logTable.getColumns().clear();
        logTable.getColumns().addAll(lTime, lActor, lAction, lDetails);
        logTable.setItems(activityLogs);
        logTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        logTable.setPlaceholder(new Label("No staff activity recorded yet."));
    }

    private TableCell<RoomItem, String> badgeCell(boolean isAvailability) {
        return new TableCell<RoomItem, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    String bg = "#546e7a";
                    if (isAvailability) {
                        bg = "Available".equalsIgnoreCase(item) ? "#2e7d32" : "#c62828";
                    } else {
                        if ("Clean".equalsIgnoreCase(item)) bg = "#2e7d32";
                        else if ("Dirty".equalsIgnoreCase(item)) bg = "#c62828";
                        else bg = "#ef6c00";
                    }
                    Label badge = new Label(item);
                    badge.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3 10 3 10; -fx-background-radius: 4; -fx-font-size: 11px;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                    setText(null);
                }
            }
        };
    }

    private Scene loginScene() {
        StackPane root = new StackPane();
        Background lobbyBg = imageBackground("/hoteldesk/images/lobby.jpg");
        if (lobbyBg != null) {
            root.setBackground(lobbyBg);
        } else {
            root.setStyle("-fx-background-color: linear-gradient(to bottom right, #0f2027, #1c313a, #2c5364);");
        }

        Region scrim = new Region();
        scrim.setStyle("-fx-background-color: rgba(15, 32, 39, 0.35);");

        BorderPane layout = new BorderPane();

        VBox centerBox = new VBox(22);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.setPadding(new Insets(28, 20, 16, 20));

        VBox brandBox = new VBox(4);
        brandBox.setAlignment(Pos.CENTER);
        Label stars = new Label("✦  ★  ✦");
        stars.setStyle("-fx-text-fill: #d4af37; -fx-font-size: 20px;");
        Label title = new Label("GRAND AXUM");
        title.setStyle("-fx-font-family: 'Georgia'; -fx-font-size: 40px; -fx-font-weight: bold; -fx-text-fill: white;");
        title.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.65)));
        Label sub = new Label("HOTEL & RESORT");
        sub.setStyle("-fx-text-fill: #e8c967; -fx-font-weight: bold; -fx-font-size: 15px;");
        Line line = new Line(0, 0, 160, 0);
        line.setStroke(Color.web("#d4af37"));
        Label portal = new Label("Staff & Management Portal");
        portal.setStyle("-fx-text-fill: #f1f5f9; -fx-font-size: 14px;");
        brandBox.getChildren().addAll(stars, title, sub, line, portal);

        VBox card = new VBox(12);
        card.setMaxWidth(340);
        card.setPadding(new Insets(26, 28, 26, 28));
        card.setStyle(
            "-fx-background-color: rgba(20, 38, 46, 0.86);" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: rgba(212, 175, 55, 0.45);" +
            "-fx-border-radius: 12;" +
            "-fx-border-width: 1;"
        );
        card.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.5)));

        Label heading = new Label("SYSTEM SIGN IN");
        heading.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #e8c967;");
        heading.setMaxWidth(Double.MAX_VALUE);
        heading.setAlignment(Pos.CENTER);

        Label hint = new Label("Enter your credentials to access the system");
        hint.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #cfd8dc;");
        hint.setMaxWidth(Double.MAX_VALUE);
        hint.setAlignment(Pos.CENTER);

        Label uLabel = new Label("Username");
        uLabel.setStyle("-fx-text-fill: #f1f5f9; -fx-font-size: 12px;");
        TextField userField = new TextField();
        userField.setPromptText("Enter username");
        userField.setPrefHeight(36);
        userField.setStyle("-fx-background-color: rgba(255,255,255,0.12); -fx-text-fill: white; -fx-prompt-text-fill: #b0bec5; -fx-background-radius: 6; -fx-border-color: rgba(255,255,255,0.22); -fx-border-radius: 6;");

        Label pLabel = new Label("Password");
        pLabel.setStyle("-fx-text-fill: #f1f5f9; -fx-font-size: 12px;");
        PasswordField passField = new PasswordField();
        passField.setPromptText("Enter password");
        passField.setPrefHeight(36);
        passField.setStyle("-fx-background-color: rgba(255,255,255,0.12); -fx-text-fill: white; -fx-prompt-text-fill: #b0bec5; -fx-background-radius: 6; -fx-border-color: rgba(255,255,255,0.22); -fx-border-radius: 6;");

        ComboBox<String> roleHint = new ComboBox<>();
        roleHint.getItems().addAll("Staff / Manager", "Reception", "Manager");
        roleHint.setValue("Staff / Manager");
        roleHint.setMaxWidth(Double.MAX_VALUE);
        roleHint.setPrefHeight(34);

        Label msg = new Label();
        msg.setStyle("-fx-text-fill: #ff8a80; -fx-font-size: 11.5px;");

        Button btn = new Button("SIGN IN");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setPrefHeight(38);
        btn.setStyle(
            "-fx-background-color: #102027;" +
            "-fx-text-fill: #e8c967;" +
            "-fx-font-weight: bold;" +
            "-fx-border-color: #d4af37;" +
            "-fx-border-radius: 6;" +
            "-fx-background-radius: 6;"
        );

        Runnable loginAction = () -> {
            String u = userField.getText().trim();
            String p = passField.getText();
            AuthResult auth = authenticate(u, p);
            if (auth.ok) {
                currentUser = u;
                currentRole = auth.role;
                logActivity("LOGIN", "Signed into " + auth.role + " portal.");
                reloadData();
                stage.setScene(dashboardScene(u, auth.role));
            } else {
                msg.setText("Invalid login or MySQL is off.");
                passField.clear();
            }
        };

        btn.setOnAction(e -> loginAction.run());
        passField.setOnAction(e -> loginAction.run());
        userField.setOnAction(e -> passField.requestFocus());

        card.getChildren().addAll(heading, hint, uLabel, userField, pLabel, passField, roleHint, msg, btn);
        centerBox.getChildren().addAll(brandBox, card);
        layout.setCenter(centerBox);

        VBox footer = new VBox(2);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(10, 12, 12, 12));
        footer.setStyle("-fx-background-color: rgba(15, 23, 28, 0.55);");
        Label credit = new Label("Created by Yitbarek Ybrah, Muluken Mekashaw & Yordanos G/her");
        credit.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 12px; -fx-font-weight: bold;");
        Label copy = new Label("© 2026 Grand Axum Hotel & Resort. All Rights Reserved.");
        copy.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 10.5px;");
        footer.getChildren().addAll(credit, copy);
        layout.setBottom(footer);

        root.getChildren().addAll(scrim, layout);
        return new Scene(root, 1060, 680);
    }

    private Scene dashboardScene(String user, String role) {
        BorderPane root = new BorderPane();

        HBox top = new HBox(14);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(14, 22, 14, 22));
        top.setStyle("-fx-background-color: #13252d; -fx-border-color: #d4af37; -fx-border-width: 0 0 2 0;");

        Label brand = new Label("✦ GRAND AXUM HOTEL & RESORT");
        brand.setStyle("-fx-font-family: 'Georgia'; -fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #e8c967;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label who = new Label("👤 " + user + " (" + role + ")");
        who.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        Button logout = new Button("Logout");
        logout.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-color: rgba(255,255,255,0.5); -fx-border-radius: 5; -fx-padding: 4 14 4 14;");
        logout.setOnAction(e -> {
            logActivity("LOGOUT", "Signed out of portal.");
            stage.setScene(loginScene());
        });
        top.getChildren().addAll(brand, spacer, who, logout);
        root.setTop(top);

        StackPane centerWrap = new StackPane();
        Background bedBg = imageBackground("/hoteldesk/images/bedroom.jpg");
        if (bedBg != null) {
            centerWrap.setBackground(bedBg);
        } else {
            centerWrap.setStyle("-fx-background-color: #f4f6f9;");
        }
        Region whiteOverlay = new Region();
        whiteOverlay.setStyle("-fx-background-color: rgba(248, 246, 242, 0.82);");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color: transparent;");

        if ("MANAGER".equalsIgnoreCase(role)) {
            tabs.getTabs().addAll(
                new Tab("Manager Overview", managerTab(user, role)),
                new Tab("Reservations", reservationsTab()),
                new Tab("Room Housekeeping", housekeepingTab()),
                new Tab("Activity Log", activityLogTab())
            );
        } else {
            tabs.getTabs().addAll(
                new Tab("Reservations", reservationsTab()),
                new Tab("Room Housekeeping", housekeepingTab())
            );
        }

        centerWrap.getChildren().addAll(whiteOverlay, tabs);
        root.setCenter(centerWrap);

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(8));
        footer.setStyle("-fx-background-color: rgba(245, 245, 245, 0.92); -fx-border-color: #e0e0e0; -fx-border-width: 1 0 0 0;");
        Label credit = new Label("Created by Yitbarek Ybrah, Muluken Mekashaw & Yordanos G/her");
        credit.setStyle("-fx-text-fill: #455a64; -fx-font-size: 11.5px;");
        footer.getChildren().add(credit);
        root.setBottom(footer);

        Scene scene = new Scene(root, 1080, 700);
        applyTableTheme(scene);
        return scene;
    }

    private void applyTableTheme(Scene scene) {
        String css =
            ".table-view { -fx-background-color: rgba(255,255,255,0.95); -fx-border-color: #cfd8dc; -fx-border-radius: 6; -fx-background-radius: 6; }" +
            ".table-view .column-header-background { -fx-background-color: #1c313a; }" +
            ".table-view .column-header { -fx-background-color: transparent; -fx-size: 36px; }" +
            ".table-view .column-header .label { -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12.5px; }" +
            ".table-row-cell { -fx-cell-size: 34px; }" +
            ".table-row-cell:odd { -fx-background-color: rgba(245, 247, 250, 0.92); }" +
            ".table-row-cell:selected { -fx-background-color: #cfe2f3; }";
        scene.getStylesheets().add("data:text/css," + css.replace(" ", "%20"));
    }

    private VBox reservationsTab() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18));

        VBox formCard = new VBox(12);
        formCard.setPadding(new Insets(16));
        formCard.setStyle("-fx-background-color: rgba(255,255,255,0.92); -fx-background-radius: 8; -fx-border-color: #d4af37; -fx-border-radius: 8;");
        formCard.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.08)));

        Label formTitle = new Label("New Guest Reservation");
        formTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1c313a;");

        TextField guest = new TextField();
        guest.setPromptText("Guest Name");
        guest.setPrefHeight(34);

        TextField phone = new TextField();
        phone.setPromptText("Phone Number");
        phone.setPrefHeight(34);

        roomCombo.setPromptText("Select Available & Clean Room");
        roomCombo.setMaxWidth(Double.MAX_VALUE);
        roomCombo.setPrefHeight(34);

        DatePicker date = new DatePicker();
        date.setMaxWidth(Double.MAX_VALUE);
        date.setPrefHeight(34);

        TextField nights = new TextField();
        nights.setPromptText("Number of Nights");
        nights.setPrefHeight(34);

        Label estTotal = new Label("Estimated Total: — ETB");
        estTotal.setStyle("-fx-background-color: #f8f5ec; -fx-text-fill: #1c313a; -fx-font-weight: bold; -fx-padding: 7 12 7 12; -fx-border-color: #e0d6b8; -fx-border-radius: 5; -fx-background-radius: 5;");

        Runnable updateEstimate = () -> {
            RoomItem r = roomCombo.getValue();
            try {
                int n = Integer.parseInt(nights.getText().trim());
                if (r != null && n > 0) {
                    estTotal.setText(String.format("Estimated Total: %,.0f ETB", n * r.getPricePerNight()));
                    return;
                }
            } catch (NumberFormatException ignored) {
            }
            estTotal.setText("Estimated Total: — ETB");
        };
        roomCombo.setOnAction(e -> updateEstimate.run());
        nights.textProperty().addListener((obs, o, n) -> updateEstimate.run());

        Button bookBtn = new Button("✓ Book Room");
        bookBtn.setPrefHeight(34);
        bookBtn.setStyle("-fx-background-color: #2e7d32; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5; -fx-padding: 0 14 0 14;");

        Button editBtn = new Button("Edit Selected");
        editBtn.setPrefHeight(34);
        editBtn.setStyle("-fx-background-color: #1c313a; -fx-text-fill: #e8c967; -fx-font-weight: bold; -fx-background-radius: 5; -fx-padding: 0 14 0 14;");

        Button cancelBtn = new Button("Cancel Booking");
        cancelBtn.setPrefHeight(34);
        cancelBtn.setStyle("-fx-background-color: #ef6c00; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5; -fx-padding: 0 14 0 14;");

        Button checkoutBtn = new Button("Check-Out Selected");
        checkoutBtn.setPrefHeight(34);
        checkoutBtn.setStyle("-fx-background-color: #c62828; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5; -fx-padding: 0 14 0 14;");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(33);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(33);
        ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(34);
        grid.getColumnConstraints().addAll(c1, c2, c3);

        grid.add(labeled("Guest Name", guest), 0, 0);
        grid.add(labeled("Phone", phone), 1, 0);
        grid.add(labeled("Room Selection", roomCombo), 2, 0);
        grid.add(labeled("Check-In Date", date), 0, 1);
        grid.add(labeled("Nights", nights), 1, 1);
        grid.add(labeled("Estimated Rate", estTotal), 2, 1);

        HBox actionRow = new HBox(10, bookBtn, editBtn, cancelBtn, checkoutBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        formCard.getChildren().addAll(formTitle, grid, actionRow);

        // Search + Room Type Filter + Clear + Refresh
        HBox tableBar = new HBox(10);
        tableBar.setAlignment(Pos.CENTER_LEFT);
        activeCountLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1c313a;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        ComboBox<String> typeFilter = new ComboBox<>();
        typeFilter.getItems().addAll("All Rooms", "Single", "Double", "Suite", "VIP Penthouse");
        typeFilter.setValue(roomTypeFilter);
        typeFilter.setPrefHeight(32);

        TextField search = new TextField(searchQuery);
        search.setPromptText("Search Guest, Phone, Room, or Date...");
        search.setPrefWidth(250);
        search.setPrefHeight(32);

        Button clearBtn = new Button("Clear");
        clearBtn.setPrefHeight(32);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setPrefHeight(32);
        refreshBtn.setOnAction(e -> reloadData());

        search.textProperty().addListener((obs, oldVal, q) -> {
            searchQuery = q;
            applyBookingFilter();
        });
        typeFilter.setOnAction(e -> {
            roomTypeFilter = typeFilter.getValue();
            applyBookingFilter();
        });
        clearBtn.setOnAction(e -> {
            search.clear();
            typeFilter.setValue("All Rooms");
            searchQuery = "";
            roomTypeFilter = "All Rooms";
            applyBookingFilter();
        });

        tableBar.getChildren().addAll(activeCountLabel, sp, typeFilter, search, clearBtn, refreshBtn);

        // Book Room
        bookBtn.setOnAction(e -> {
            RoomItem r = roomCombo.getValue();
            String gName = guest.getText().trim();
            String gPhone = phone.getText().trim();
            LocalDate dVal = date.getValue();
            if (gName.isEmpty() || gPhone.isEmpty() || r == null || dVal == null || nights.getText().trim().isEmpty()) {
                alert(Alert.AlertType.WARNING, "Missing Data", "Fill all fields before booking.");
                return;
            }
            try {
                int n = Integer.parseInt(nights.getText().trim());
                if (n <= 0) throw new NumberFormatException();
                double total = n * r.getPricePerNight();

                try (Connection c = connect()) {
                    c.setAutoCommit(false);
                    try (PreparedStatement ins = c.prepareStatement("INSERT INTO reservations (guest_name, phone, room_number, check_in_date, nights, total_amount) VALUES (?,?,?,?,?,?)");
                         PreparedStatement upd = c.prepareStatement("UPDATE rooms SET availability_status='Occupied' WHERE room_number=?")) {
                        ins.setString(1, gName);
                        ins.setString(2, gPhone);
                        ins.setInt(3, r.getRoomNumber());
                        ins.setString(4, dVal.toString());
                        ins.setInt(5, n);
                        ins.setDouble(6, total);
                        ins.executeUpdate();

                        upd.setInt(1, r.getRoomNumber());
                        upd.executeUpdate();
                        c.commit();
                    }
                }
                logActivity("BOOK_ROOM", "Booked Room " + r.getRoomNumber() + " for " + gName + " (" + n + " nights, " + String.format("%,.0f ETB", total) + ")");
                reloadData();
                guest.clear();
                phone.clear();
                nights.clear();
                date.setValue(null);
                estTotal.setText("Estimated Total: — ETB");
                alert(Alert.AlertType.INFORMATION, "Booked", "Reservation saved. Total: " + String.format("%,.0f ETB", total));
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, "Error", "Check nights number and MySQL connection.");
            }
        });

        // Edit Selected Reservation
        editBtn.setOnAction(e -> {
            BookingItem b = bookingTable.getSelectionModel().getSelectedItem();
            if (b == null) {
                alert(Alert.AlertType.WARNING, "Select Row", "Pick a reservation to edit.");
                return;
            }
            openEditReservationDialog(b);
        });

        // Cancel Selected Reservation
        cancelBtn.setOnAction(e -> {
            BookingItem b = bookingTable.getSelectionModel().getSelectedItem();
            if (b == null) {
                alert(Alert.AlertType.WARNING, "Select Row", "Pick a reservation to cancel.");
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Cancel Reservation");
            confirm.setHeaderText(null);
            confirm.setContentText("Cancel booking for " + b.getGuestName() + " in Room " + b.getRoomNumber() + "?");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

            try (Connection c = connect()) {
                c.setAutoCommit(false);
                try (PreparedStatement del = c.prepareStatement("DELETE FROM reservations WHERE id=?");
                     PreparedStatement upd = c.prepareStatement("UPDATE rooms SET availability_status='Available' WHERE room_number=?")) {
                    del.setInt(1, b.getId());
                    del.executeUpdate();
                    upd.setInt(1, b.getRoomNumber());
                    upd.executeUpdate();
                    c.commit();
                }
                logActivity("CANCEL_BOOKING", "Cancelled reservation #" + b.getId() + " for " + b.getGuestName() + " (Room " + b.getRoomNumber() + " released)");
                reloadData();
                alert(Alert.AlertType.INFORMATION, "Cancelled", "Reservation cancelled and room returned to Available.");
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        });

        // Check-Out Selected
        checkoutBtn.setOnAction(e -> {
            BookingItem b = bookingTable.getSelectionModel().getSelectedItem();
            if (b == null) {
                alert(Alert.AlertType.WARNING, "Select Row", "Pick a reservation first.");
                return;
            }
            try (Connection c = connect()) {
                c.setAutoCommit(false);
                try (PreparedStatement del = c.prepareStatement("DELETE FROM reservations WHERE id=?");
                     PreparedStatement upd = c.prepareStatement("UPDATE rooms SET availability_status='Available', housekeeping_status='Dirty' WHERE room_number=?")) {
                    del.setInt(1, b.getId());
                    del.executeUpdate();
                    upd.setInt(1, b.getRoomNumber());
                    upd.executeUpdate();
                    c.commit();
                }
                logActivity("CHECK_OUT", "Checked out " + b.getGuestName() + " from Room " + b.getRoomNumber() + " (set to Dirty)");
                reloadData();
                alert(Alert.AlertType.INFORMATION, "Checked Out", "Room set to Dirty for housekeeping.");
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        });

        VBox.setVgrow(bookingTable, Priority.ALWAYS);
        box.getChildren().addAll(formCard, tableBar, bookingTable);
        return box;
    }

    private void openEditReservationDialog(BookingItem b) {
        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle("Edit Reservation #" + b.getId());

        TextField nameField = new TextField(b.getGuestName());
        TextField phoneField = new TextField(b.getPhone());
        DatePicker datePicker = new DatePicker();
        try {
            datePicker.setValue(LocalDate.parse(b.getCheckIn()));
        } catch (Exception ignored) {
        }
        TextField nightsField = new TextField(String.valueOf(b.getNights()));

        double rate = priceForRoomNumber(b.getRoomNumber());
        Label totalLbl = new Label(String.format("Updated Total: %,.1f ETB", b.getTotal()));
        totalLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #1c313a;");

        nightsField.textProperty().addListener((obs, o, n) -> {
            try {
                int nightsVal = Integer.parseInt(n.trim());
                if (nightsVal > 0 && rate > 0) {
                    totalLbl.setText(String.format("Updated Total: %,.1f ETB", nightsVal * rate));
                }
            } catch (NumberFormatException ignored) {
            }
        });

        Button saveBtn = new Button("Save Changes");
        saveBtn.setStyle("-fx-background-color: #2e7d32; -fx-text-fill: white; -fx-font-weight: bold;");

        Button cancelDlgBtn = new Button("Close");
        cancelDlgBtn.setOnAction(e -> dialog.close());

        saveBtn.setOnAction(e -> {
            String newName = nameField.getText().trim();
            String newPhone = phoneField.getText().trim();
            LocalDate newDate = datePicker.getValue();
            if (newName.isEmpty() || newPhone.isEmpty() || newDate == null) {
                alert(Alert.AlertType.WARNING, "Missing Data", "Guest name, phone, and check-in date are required.");
                return;
            }
            try {
                int newNights = Integer.parseInt(nightsField.getText().trim());
                if (newNights <= 0) throw new NumberFormatException();
                double newTotal = rate > 0 ? newNights * rate : b.getTotal();

                String sql = "UPDATE reservations SET guest_name=?, phone=?, check_in_date=?, nights=?, total_amount=? WHERE id=?";
                try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, newName);
                    ps.setString(2, newPhone);
                    ps.setString(3, newDate.toString());
                    ps.setInt(4, newNights);
                    ps.setDouble(5, newTotal);
                    ps.setInt(6, b.getId());
                    ps.executeUpdate();
                }
                logActivity("EDIT_BOOKING", "Updated reservation #" + b.getId() + " (Room " + b.getRoomNumber() + ": " + newName + ", " + newNights + " nights)");
                reloadData();
                dialog.close();
                alert(Alert.AlertType.INFORMATION, "Updated", "Reservation updated.");
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, "Invalid Input", "Enter a valid positive number of nights.");
            }
        });

        VBox layout = new VBox(10,
            labeled("Guest Name", nameField),
            labeled("Phone", phoneField),
            labeled("Check-In Date", datePicker),
            labeled("Nights", nightsField),
            totalLbl,
            new HBox(10, saveBtn, cancelDlgBtn)
        );
        layout.setPadding(new Insets(18));
        layout.setPrefWidth(340);

        dialog.setScene(new Scene(layout));
        dialog.showAndWait();
    }

    private VBox housekeepingTab() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18));

        VBox card = new VBox(12);
        card.setPadding(new Insets(16));
        card.setStyle("-fx-background-color: rgba(255,255,255,0.92); -fx-background-radius: 8; -fx-border-color: #d4af37; -fx-border-radius: 8;");
        card.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.08)));

        Label title = new Label("Room Status & Housekeeping Management");
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1c313a;");

        Label selectedRoomLbl = new Label("Select a room from the table below");
        selectedRoomLbl.setStyle("-fx-background-color: #f4f6f9; -fx-padding: 7 12 7 12; -fx-background-radius: 5; -fx-border-color: #cfd8dc; -fx-border-radius: 5;");
        selectedRoomLbl.setPrefWidth(260);

        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll("Clean", "Dirty", "Cleaning");
        status.setValue("Clean");
        status.setPrefHeight(34);
        status.setPrefWidth(160);

        Button updBtn = new Button("Update Room Status");
        updBtn.setPrefHeight(34);
        updBtn.setStyle("-fx-background-color: #13252d; -fx-text-fill: #e8c967; -fx-font-weight: bold; -fx-border-color: #d4af37; -fx-border-radius: 5; -fx-background-radius: 5; -fx-padding: 0 16 0 16;");

        cleanCountBadge.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32; -fx-font-weight: bold; -fx-padding: 4 10 4 10; -fx-background-radius: 4;");
        dirtyCountBadge.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828; -fx-font-weight: bold; -fx-padding: 4 10 4 10; -fx-background-radius: 4;");
        cleaningCountBadge.setStyle("-fx-background-color: #fff3e0; -fx-text-fill: #ef6c00; -fx-font-weight: bold; -fx-padding: 4 10 4 10; -fx-background-radius: 4;");

        VBox overview = new VBox(5, new Label("Rooms Overview:"), new HBox(6, cleanCountBadge, dirtyCountBadge, cleaningCountBadge));
        overview.setPadding(new Insets(8, 12, 8, 12));
        overview.setStyle("-fx-background-color: #faf7f0; -fx-border-color: #e6ddc2; -fx-border-radius: 6; -fx-background-radius: 6;");

        roomTable.getSelectionModel().selectedItemProperty().addListener((obs, oldR, newR) -> {
            if (newR != null) {
                selectedRoomLbl.setText("Room " + newR.getRoomNumber() + " (" + newR.getRoomType() + ") - " + newR.getAvailability() + " / " + newR.getHousekeeping());
                status.setValue(newR.getHousekeeping());
            }
        });

        updBtn.setOnAction(e -> {
            RoomItem r = roomTable.getSelectionModel().getSelectedItem();
            String s = status.getValue();
            if (r == null || s == null) {
                alert(Alert.AlertType.WARNING, "Select Room", "Click a room row in the table first.");
                return;
            }
            try (Connection c = connect();
                 PreparedStatement ps = c.prepareStatement("UPDATE rooms SET housekeeping_status=? WHERE room_number=?")) {
                ps.setString(1, s);
                ps.setInt(2, r.getRoomNumber());
                ps.executeUpdate();
                logActivity("HOUSEKEEPING", "Marked Room " + r.getRoomNumber() + " as " + s);
                reloadData();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox controls = new HBox(12,
            labeled("Selected Room:", selectedRoomLbl),
            labeled("Update Housekeeping Status", status),
            new VBox(18, new Label(""), updBtn),
            sp,
            overview
        );
        controls.setAlignment(Pos.BOTTOM_LEFT);

        card.getChildren().addAll(title, controls);

        VBox.setVgrow(roomTable, Priority.ALWAYS);
        box.getChildren().addAll(card, roomTable);
        return box;
    }

    private VBox activityLogTab() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18));

        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Staff & Audit Activity Log");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1c313a;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button refreshBtn = new Button("Refresh Log");
        refreshBtn.setOnAction(e -> reloadData());
        bar.getChildren().addAll(title, sp, refreshBtn);

        VBox.setVgrow(logTable, Priority.ALWAYS);
        box.getChildren().addAll(bar, logTable);
        return box;
    }

    private VBox managerTab(String user, String role) {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18));

        int totalRooms = rooms.size();
        int occupied = 0, available = 0, clean = 0, needsCleaning = 0;
        for (RoomItem r : rooms) {
            if ("Occupied".equalsIgnoreCase(r.getAvailability())) occupied++;
            else available++;
            if ("Clean".equalsIgnoreCase(r.getHousekeeping())) clean++;
            else needsCleaning++;
        }

        double revenue = 0;
        for (BookingItem b : bookings) revenue += b.getTotal();
        double readiness = totalRooms == 0 ? 0 : (clean * 100.0) / totalRooms;

        HBox cards = new HBox(12,
            kpiCard("Total Revenue", String.format("%,.0f ETB", revenue), "#1c313a"),
            kpiCard("Occupied / Available", occupied + " / " + available, "#2c5364"),
            kpiCard("Needs Cleaning", needsCleaning + " rooms", "#c62828"),
            kpiCard("Clean Readiness", String.format("%.0f%%", readiness), "#2e7d32")
        );

        Button refreshBtn = new Button("Refresh Metrics");
        refreshBtn.setStyle("-fx-background-color: #13252d; -fx-text-fill: #e8c967; -fx-font-weight: bold; -fx-border-color: #d4af37; -fx-border-radius: 5; -fx-background-radius: 5;");
        refreshBtn.setOnAction(e -> {
            reloadData();
            stage.setScene(dashboardScene(user, role));
        });

        TextArea queueArea = new TextArea();
        queueArea.setEditable(false);
        queueArea.setPrefHeight(110);

        StringBuilder sb = new StringBuilder();
        try (Connection c = connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT room_number, housekeeping_status, updated_at FROM rooms " +
                 "WHERE housekeeping_status <> 'Clean' ORDER BY updated_at ASC"
             )) {
            while (rs.next()) {
                sb.append("Room ").append(rs.getInt("room_number"))
                  .append(" - ").append(rs.getString("housekeeping_status"))
                  .append(" (updated: ").append(rs.getTimestamp("updated_at")).append(")\n");
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        queueArea.setText(sb.length() == 0 ? "All rooms are Clean." : sb.toString());

        VBox.setVgrow(bookingTable, Priority.ALWAYS);
        box.getChildren().addAll(cards, refreshBtn, new Label("Housekeeping Queue (Oldest Pending First)"), queueArea, bookingTable);
        return box;
    }

    private VBox labeled(String text, javafx.scene.Node node) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1c313a;");
        return new VBox(4, l, node);
    }

    private VBox kpiCard(String label, String value, String accentHex) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(14));
        card.setPrefWidth(220);
        card.setStyle("-fx-background-color: rgba(255,255,255,0.95); -fx-background-radius: 8; -fx-border-color: " + accentHex + "; -fx-border-width: 0 0 0 4;");
        card.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.08)));

        Label l = new Label(label);
        l.setStyle("-fx-text-fill: #607d8b; -fx-font-size: 12px;");
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: #1c313a; -fx-font-size: 20px; -fx-font-weight: bold;");
        card.getChildren().addAll(l, v);
        return card;
    }

    private void alert(Alert.AlertType type, String title, String text) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(text);
        a.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}