// AI-ASSISTED: ChatGPT, 2026-12-12
package my.edu.taylors.ap.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.config.HouseRules;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.ui.ConversationModel.Entry;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ChatView {

    private static final String CREAM = "#FFF7E6";
    private static final String BLUSH = "#F7C8D3";
    private static final String ROSE = "#B46A72";
    private static final String SAGE = "#A8B58A";
    private static final String SKY = "#A9B7C6";
    private static final String INK = "#2D3A47";
    private static final String PAPER = "#FFFEFA";
    private static final String MUTED = "#77818A";
    private static final String LINE = "#E7DED2";

    private final ConversationModel model;
    private final ChatController controller;
    private final GroupProfile profile;
    private final String structuredLabel;
    private final List<Path> dataFiles;

    private Task<?> dataTask;

    private final ExecutorService dataWorker =
            Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "pawcare-data-loader");
                thread.setDaemon(true);
                return thread;
            });

    public void shutdown() {
        if (dataTask != null) {
            dataTask.cancel(true);
        }
        dataWorker.shutdownNow();
    }

    public ChatView(
            ConversationModel model,
            ChatController controller,
            GroupProfile profile,
            String structuredLabel,
            List<Path> dataFiles) {

        this.model = model;
        this.controller = controller;
        this.profile = profile;
        this.structuredLabel = structuredLabel;
        this.dataFiles = dataFiles;
    }

    public Parent build() {
        controller.setConfirmer(this::confirm);

        BorderPane root = new BorderPane();
        root.setTop(buildHeader());
        root.setCenter(buildMainContent());
        root.setBottom(buildComposer());
        root.setStyle(
                "-fx-background-color: " + CREAM +
                        "; -fx-font-family: 'Arial';"
        );

        StackPane layered =
                new StackPane(root, Watermark.overlay(profile));

        layered.setStyle("-fx-background-color: " + CREAM + ";");

        return layered;
    }

    private Parent buildHeader() {

        Label topLine = new Label(
                "✦  THOUGHTFUL GROOMING  ·  HAPPY PETS  ·  LITTLE MOMENTS OF JOY"
        );

        topLine.setStyle(
                "-fx-text-fill: #F8F3EC;" +
                        "-fx-font-size: 9px;" +
                        "-fx-font-weight: bold;"
        );

        HBox utility = new HBox(topLine);
        utility.setAlignment(Pos.CENTER_LEFT);
        utility.setPadding(new Insets(7, 24, 7, 24));
        utility.setStyle("-fx-background-color: " + INK + ";");

        Label logoMark = new Label("p");
        logoMark.setAlignment(Pos.CENTER);
        logoMark.setMinSize(42, 42);
        logoMark.setStyle(
                "-fx-background-color: " + SAGE + ";" +
                        "-fx-background-radius: 50;" +
                        "-fx-text-fill: " + INK + ";" +
                        "-fx-font-size: 27px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-family: 'Georgia';"
        );

        Label logo = new Label("PAW & CO.");
        logo.setStyle(
                "-fx-text-fill: " + INK + ";" +
                        "-fx-font-size: 17px;" +
                        "-fx-font-weight: bold;"
        );

        Label tagline = new Label("PET GROOMING STUDIO");
        tagline.setStyle(
                "-fx-text-fill: " + ROSE + ";" +
                        "-fx-font-size: 8px;" +
                        "-fx-font-weight: bold;"
        );

        VBox logoWords = new VBox(2, logo, tagline);

        HBox brand = new HBox(10, logoMark, logoWords);
        brand.setAlignment(Pos.CENTER_LEFT);

        HBox nav = new HBox(
                24,
                navText("SERVICES"),
                navText("OUR CARE"),
                navText("AI ASSISTANT")
        );
        nav.setAlignment(Pos.CENTER);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label group = new Label(profile.groupCode());
        group.setStyle(pill(BLUSH, INK));

        Label ownerLabel = new Label("OWNER");
        ownerLabel.setStyle(
                "-fx-text-fill: " + MUTED +
                        "; -fx-font-size: 9px; -fx-font-weight: bold;"
        );

        TextField owner = new TextField();
        owner.textProperty().bindBidirectional(model.userIdProperty());
        owner.disableProperty().bind(model.busyProperty());
        owner.setPrefWidth(105);
        owner.setPromptText("Owner ID");
        owner.setStyle(fieldStyle());

        Button rules = button("House rules", "soft");
        rules.setOnAction(e -> showRules());

        Button clear = button("Clear memory", "outline");
        clear.setOnAction(e -> controller.onClearMemory());
        clear.disableProperty().bind(model.busyProperty());

        HBox mainNav = new HBox(
                13,
                brand,
                nav,
                spacer,
                group,
                ownerLabel,
                owner,
                rules,
                clear
        );

        mainNav.setAlignment(Pos.CENTER_LEFT);
        mainNav.setPadding(new Insets(13, 22, 13, 22));
        mainNav.setStyle(
                "-fx-background-color: " + PAPER +
                        "; -fx-border-color: transparent transparent " +
                        LINE + " transparent;"
        );

        return new VBox(0, utility, mainNav);
    }

    private Parent buildMainContent() {

        VBox services = buildServicesSidebar();
        VBox centre = buildCentre();
        VBox workspace = buildWorkspace();

        HBox columns = new HBox(15, services, centre, workspace);
        columns.setAlignment(Pos.TOP_LEFT);
        columns.setPadding(new Insets(17, 20, 14, 20));

        HBox.setHgrow(centre, Priority.ALWAYS);
        centre.setMaxWidth(Double.MAX_VALUE);

        workspace.setPrefWidth(265);
        workspace.setMinWidth(230);

        services.setPrefWidth(225);
        services.setMinWidth(205);

        return columns;
    }

    private VBox buildServicesSidebar() {

        Label overline = new Label("THE GROOMING MENU");
        overline.setStyle(overlineStyle(ROSE));

        Label heading = new Label("A little care\nfor every coat.");
        heading.setWrapText(true);
        heading.setStyle(
                "-fx-text-fill: " + INK +
                        "; -fx-font-size: 22px;" +
                        " -fx-font-weight: bold;" +
                        " -fx-font-family: 'Georgia';"
        );

        Label intro = new Label(
                "Gentle essentials, thoughtful details and lots of tail wags."
        );
        intro.setWrapText(true);
        intro.setStyle(
                "-fx-text-fill: " + MUTED +
                        "; -fx-font-size: 10px;"
        );

        VBox list = new VBox(
                9,
                serviceCard(
                        "01", "Bath & Blow-dry",
                        "A fresh, fluffy finish",
                        "45 MIN", "RM 45", "bath-puppy.jpg"
                ),
                serviceCard(
                        "02", "Full Groom",
                        "The full head-to-paw reset",
                        "90 MIN", "RM 85", "full-groom-poodle.jpg"
                ),
                serviceCard(
                        "03", "Nail Trim",
                        "Neat paws, happy walks",
                        "15 MIN", "RM 15", "nail-care-corgi.jpg"
                ),
                serviceCard(
                        "04", "De-shedding",
                        "A lighter, softer coat",
                        "60 MIN", "RM 65", "deshed-sleepy-puppy.jpg"
                )
        );

        Label note = new Label(
                "♡  Every visit is handled with patience and care."
        );
        note.setWrapText(true);
        note.setStyle(
                "-fx-text-fill: " + ROSE +
                        "; -fx-font-size: 9px;" +
                        " -fx-font-style: italic;"
        );

        VBox panel = new VBox(
                11,
                overline,
                heading,
                intro,
                divider(),
                list,
                note
        );

        panel.setPadding(new Insets(16));
        panel.setStyle(panelStyle(CREAM));

        return panel;
    }

    private Parent serviceCard(
            String number,
            String name,
            String description,
            String duration,
            String price,
            String imageName) {

        ImageView photo = image(imageName, 70, 67);

        StackPane imageFrame = new StackPane(photo);
        imageFrame.setMinSize(70, 67);
        imageFrame.setMaxSize(70, 67);
        imageFrame.setStyle(
                "-fx-background-color: #F1E9DC;" +
                        "-fx-background-radius: 10;"
        );

        Label index = new Label(number + "  /  PAW CARE");
        index.setStyle(overlineStyle(ROSE));

        Label title = new Label(name);
        title.setStyle(
                "-fx-text-fill: " + INK +
                        "; -fx-font-size: 12px;" +
                        " -fx-font-weight: bold;"
        );

        Label desc = new Label(description);
        desc.setWrapText(true);
        desc.setStyle(
                "-fx-text-fill: " + MUTED +
                        "; -fx-font-size: 9px;"
        );

        Label time = new Label(duration);
        time.setStyle(
                "-fx-text-fill: " + MUTED +
                        "; -fx-font-size: 8px;" +
                        " -fx-font-weight: bold;"
        );

        Label cost = new Label(price);
        cost.setStyle(
                "-fx-text-fill: " + ROSE +
                        "; -fx-font-size: 12px;" +
                        " -fx-font-weight: bold;"
        );

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        HBox meta = new HBox(time, gap, cost);
        meta.setAlignment(Pos.CENTER_LEFT);

        VBox details = new VBox(4, index, title, desc, meta);

        HBox content = new HBox(10, imageFrame, details);
        content.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(details, Priority.ALWAYS);

        VBox card = new VBox(content);
        card.setPadding(new Insets(9));
        card.setStyle(
                "-fx-background-color: " + PAPER +
                        "; -fx-background-radius: 11;" +
                        " -fx-border-color: " + LINE +
                        "; -fx-border-radius: 11;"
        );

        return card;
    }

    private VBox buildCentre() {

        StackPane hero = buildHero();

        ListView<Entry> chat = new ListView<>(model.entries());
        chat.setCellFactory(list -> new EntryCell());
        chat.setPlaceholder(welcomeState());

        chat.setStyle(
                "-fx-background-color: " + PAPER +
                        "; -fx-background-insets: 0;" +
                        " -fx-background-radius: 12;" +
                        " -fx-border-color: " + LINE +
                        "; -fx-border-radius: 12;"
        );

        model.entries().addListener(
                (ListChangeListener<Entry>) change -> {
                    if (!model.entries().isEmpty()) {
                        chat.scrollTo(model.entries().size() - 1);
                    }
                }
        );

        VBox assistantPane = new VBox(
                10,
                sectionHeading(
                        "YOUR PERSONAL GROOMING ASSISTANT",
                        "Let's make their next visit lovely."
                ),
                chat
        );

        assistantPane.setPadding(new Insets(14));
        assistantPane.setStyle(panelStyle(PAPER));
        VBox.setVgrow(chat, Priority.ALWAYS);

        Tab assistantTab = new Tab("Assistant", assistantPane);
        assistantTab.setClosable(false);

        Tab appointmentsTab =
                new Tab("Appointments", buildAppointmentsPane());
        appointmentsTab.setClosable(false);

        TabPane tabs = new TabPane(assistantTab, appointmentsTab);
        tabs.setTabClosingPolicy(
                TabPane.TabClosingPolicy.UNAVAILABLE
        );

        VBox centre = new VBox(13, hero, tabs);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        return centre;
    }

    private StackPane buildHero() {

        ImageView photo = image("hero-grooming.jpg", 920, 215);
        photo.setPreserveRatio(false);
        photo.setSmooth(true);

        Region shade = new Region();
        shade.setStyle(
                "-fx-background-color: linear-gradient(to right," +
                        " rgba(25,31,36,0.92)," +
                        " rgba(25,31,36,0.62)," +
                        " rgba(25,31,36,0.05));" +
                        " -fx-background-radius: 13;"
        );

        Label location = new Label(
                "✦  YOUR NEIGHBOURHOOD PET GROOMING STUDIO"
        );
        location.setStyle(
                "-fx-text-fill: #F5D7D8;" +
                        " -fx-font-size: 9px;" +
                        " -fx-font-weight: bold;"
        );

        Label title = new Label(
                "A happier coat.\nA happier companion."
        );
        title.setWrapText(true);
        title.setStyle(
                "-fx-text-fill: white;" +
                        " -fx-font-size: 26px;" +
                        " -fx-font-weight: bold;" +
                        " -fx-font-family: 'Georgia';"
        );

        Label copy = new Label(
                "Gentle grooming, made personal — from the first hello to the final fluff."
        );
        copy.setWrapText(true);
        copy.setMaxWidth(340);
        copy.setStyle(
                "-fx-text-fill: #F7F1EA;" +
                        " -fx-font-size: 10px;"
        );

        Button cta = button("Explore our services  →", "pink");
        cta.setOnAction(e ->
                model.add(
                        ConversationModel.Role.SYSTEM,
                        "Choose a service from the grooming menu, then tell the assistant what your pet needs."
                )
        );

        VBox copyBlock = new VBox(9, location, title, copy, cta);
        copyBlock.setAlignment(Pos.CENTER_LEFT);
        copyBlock.setPadding(new Insets(20, 25, 20, 25));

        StackPane hero = new StackPane(photo, shade, copyBlock);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setMinHeight(215);
        hero.setPrefHeight(215);
        hero.setMaxHeight(215);
        hero.setStyle(
                "-fx-background-radius: 13;" +
                        " -fx-border-radius: 13;" +
                        " -fx-border-color: #D7C9B9;"
        );

        return hero;
    }

    private VBox buildWorkspace() {

        Label kicker = new Label("BEHIND THE SCENES");
        kicker.setStyle(overlineStyle(ROSE));

        Label title = new Label("Studio workspace");
        title.setStyle(
                "-fx-text-fill: " + INK +
                        "; -fx-font-size: 18px;" +
                        " -fx-font-weight: bold;" +
                        " -fx-font-family: 'Georgia';"
        );

        Label sub = new Label(
                "Live assistant activity and saved data."
        );
        sub.setWrapText(true);
        sub.setStyle(
                "-fx-text-fill: " + MUTED +
                        "; -fx-font-size: 10px;"
        );

        ListView<String> trace = new ListView<>(model.traceLines());
        trace.setStyle(
                "-fx-font-family: monospace;" +
                        " -fx-font-size: 9px;" +
                        " -fx-background-color: " + PAPER +
                        "; -fx-background-radius: 9;" +
                        " -fx-border-color: " + LINE +
                        "; -fx-border-radius: 9;"
        );

        model.traceLines().addListener(
                (ListChangeListener<String>) change -> {
                    if (!model.traceLines().isEmpty()) {
                        trace.scrollTo(model.traceLines().size() - 1);
                    }
                }
        );

        ComboBox<Path> files =
                new ComboBox<>(FXCollections.observableArrayList(dataFiles));

        files.setMaxWidth(Double.MAX_VALUE);
        files.setPromptText("Select a data file");

        files.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Path path, boolean empty) {
                super.updateItem(path, empty);
                setText(empty || path == null
                        ? null
                        : path.getFileName().toString());
            }
        });

        files.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Path path, boolean empty) {
                super.updateItem(path, empty);
                setText(empty || path == null
                        ? "Select a data file"
                        : path.getFileName().toString());
            }
        });

        files.setStyle(fieldStyle());

        TextArea dataText = new TextArea();
        dataText.setEditable(false);
        dataText.setWrapText(false);
        dataText.setPromptText(
                "Select a file to inspect its contents."
        );
        dataText.setStyle(
                "-fx-font-family: monospace;" +
                        " -fx-font-size: 9px;" +
                        " -fx-control-inner-background: " + PAPER + ";"
        );

        Runnable refresh = () ->
                dataText.setText(readQuietly(
                        files.getValue(),
                        model.userIdProperty().get()));

        files.setOnAction(e -> refresh.run());
        model.userIdProperty().addListener(
                (obs, previous, current) -> refresh.run());

        Button reload = button("Refresh data", "dark");
        reload.setMaxWidth(Double.MAX_VALUE);
        reload.setOnAction(e -> refresh.run());

        if (!dataFiles.isEmpty()) {
            files.setValue(dataFiles.get(0));
            refresh.run();
        }

        controller.setAfterEachCall(refresh);

        VBox tracePane = new VBox(
                8,
                infoLabel("Live tool and model events"),
                trace
        );
        VBox.setVgrow(trace, Priority.ALWAYS);

        VBox dataPane = new VBox(
                8,
                infoLabel("JSON files used by the tools"),
                files,
                reload,
                dataText
        );
        dataPane.setPadding(new Insets(10));
        VBox.setVgrow(dataText, Priority.ALWAYS);

        Tab traceTab = new Tab("Trace", tracePane);
        Tab dataTab = new Tab("Data", dataPane);

        TabPane tabs = new TabPane(traceTab, dataTab);
        tabs.setTabClosingPolicy(
                TabPane.TabClosingPolicy.UNAVAILABLE
        );

        VBox panel = new VBox(10, kicker, title, sub, tabs);
        panel.setPadding(new Insets(15));
        panel.setStyle(panelStyle(PAPER));
        VBox.setVgrow(tabs, Priority.ALWAYS);

        return panel;
    }

    private Parent buildAppointmentsPane() {

        TableView<AppointmentRow> table = new TableView<>();

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        addColumn(table, "Booking", AppointmentRow::bookingId);
        addColumn(table, "Pet", AppointmentRow::petName);
        addColumn(table, "Service", AppointmentRow::service);
        addColumn(table, "Groomer", AppointmentRow::groomer);
        addColumn(table, "Date", AppointmentRow::date);
        addColumn(table, "Start", AppointmentRow::start);
        addColumn(table, "End", AppointmentRow::end);
        addColumn(table, "Price", AppointmentRow::price);

        TextField search = new TextField();
        search.setPromptText("Search pet, service or booking");

        DatePicker date = new DatePicker();
        date.setPromptText("Filter date");

        ComboBox<String> groomer = new ComboBox<>();
        groomer.getItems().add("All groomers");
        groomer.setValue("All groomers");

        Label status = new Label(
                "Appointments are loaded for the current owner."
        );
        status.setStyle(
                "-fx-text-fill: " + MUTED +
                        "; -fx-font-size: 10px;"
        );

        Button refresh = button("Refresh", "dark");

        javafx.collections.ObservableList<AppointmentRow> rows =
                FXCollections.observableArrayList();

        FilteredList<AppointmentRow> filtered =
                new FilteredList<>(rows, row -> true);

        table.setItems(filtered);

        Runnable apply = () -> {

            String query = search.getText() == null
                    ? ""
                    : search.getText().trim().toLowerCase(Locale.ROOT);

            String selectedGroomer = groomer.getValue();

            String selectedDate = date.getValue() == null
                    ? ""
                    : date.getValue().toString();

            String owner = model.userIdProperty().get() == null
                    ? ""
                    : model.userIdProperty().get().trim();

            filtered.setPredicate(row ->
                    row.ownerId().equalsIgnoreCase(owner)
                            && (query.isEmpty()
                            || row.searchText().contains(query))
                            && (selectedGroomer == null
                            || selectedGroomer.equals("All groomers")
                            || row.groomer().equalsIgnoreCase(selectedGroomer))
                            && (selectedDate.isEmpty()
                            || row.date().equals(selectedDate))
            );

            long total = filtered.stream()
                    .mapToLong(AppointmentRow::priceSen)
                    .sum();

            status.setText(
                    filtered.size() + " booking(s)  ·  Total RM " +
                            String.format(Locale.ROOT, "%.2f", total / 100.0)
            );
        };

        search.textProperty().addListener(
                (obs, oldValue, newValue) -> apply.run()
        );

        date.valueProperty().addListener(
                (obs, oldValue, newValue) -> apply.run()
        );

        groomer.valueProperty().addListener(
                (obs, oldValue, newValue) -> apply.run()
        );

        model.userIdProperty().addListener(
                (obs, oldValue, newValue) -> apply.run()
        );

        Runnable load = () -> {
            if (dataWorker.isShutdown() || dataTask != null) {
                return;
            }

            status.setText("Loading appointments…");
            refresh.setDisable(true);

            Task<List<AppointmentRow>> task = new Task<>() {

                @Override
                protected List<AppointmentRow> call() throws Exception {

                    Path appointmentFile =
                            findDataFile("appointments.json");

                    Path petFile = findDataFile("pets.json");

                    if (appointmentFile == null) {
                        throw new IOException(
                                "appointments.json was not found in the scenario data files."
                        );
                    }

                    List<Appointment> appointments =
                            JsonStore.of(
                                    appointmentFile,
                                    Appointment.class
                            ).findAll();

                    Map<String, String> pets = petFile == null
                            ? Map.of()
                            : JsonStore.of(petFile, Pet.class)
                              .findAll()
                              .stream()
                              .collect(Collectors.toMap(
                                      p -> p.petId().toLowerCase(Locale.ROOT),
                                      Pet::name,
                                      (a, b) -> a
                              ));

                    List<AppointmentRow> result = new ArrayList<>();

                    for (Appointment a : appointments) {
                        result.add(new AppointmentRow(
                                a.appointmentId(),
                                pets.getOrDefault(
                                        a.petId().toLowerCase(Locale.ROOT),
                                        a.petId()
                                ),
                                a.serviceCode(),
                                a.groomer(),
                                a.date(),
                                a.start(),
                                a.end(),
                                a.priceSen(),
                                a.ownerId()
                        ));
                    }

                    return result;
                }
            };

            task.setOnSucceeded(e -> {
                dataTask = null;

                rows.setAll(task.getValue());

                List<String> groomers = rows.stream()
                        .map(AppointmentRow::groomer)
                        .distinct()
                        .sorted()
                        .toList();

                String old = groomer.getValue();

                groomer.getItems().setAll("All groomers");
                groomer.getItems().addAll(groomers);

                groomer.setValue(
                        groomers.contains(old)
                                ? old
                                : "All groomers"
                );

                apply.run();
                refresh.setDisable(false);
            });

            task.setOnFailed(e -> {
                dataTask = null;
                status.setText(
                        ChatController.explain(task.getException())
                );
                refresh.setDisable(false);
            });

            task.setOnCancelled(e -> {
                dataTask = null;
                status.setText("Appointment loading cancelled.");
                refresh.setDisable(false);
            });

            dataTask = task;
            dataWorker.submit(task);
        };

        refresh.setOnAction(e -> load.run());

        HBox filters = new HBox(
                8,
                search,
                date,
                groomer,
                refresh
        );
        filters.setAlignment(Pos.CENTER_LEFT);

        VBox pane = new VBox(
                11,
                sectionHeading(
                        "YOUR BOOKINGS",
                        "A clear view of your pet's grooming visits."
                ),
                filters,
                table,
                status
        );

        pane.setPadding(new Insets(14));
        pane.setStyle(panelStyle(PAPER));
        VBox.setVgrow(table, Priority.ALWAYS);

        load.run();

        return pane;
    }

    private void addColumn(
            TableView<AppointmentRow> table,
            String heading,
            Function<AppointmentRow, String> value) {

        TableColumn<AppointmentRow, String> column =
                new TableColumn<>(heading);

        column.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        value.apply(cell.getValue())
                )
        );

        table.getColumns().add(column);
    }

    private Parent buildComposer() {

        Label label = new Label("CHAT WITH PAW & CO.");
        label.setStyle(overlineStyle(ROSE));

        TextField input = new TextField();
        input.setPromptText(
                "Tell us about your pet or ask about a grooming service..."
        );
        input.setStyle(fieldStyle());

        HBox.setHgrow(input, Priority.ALWAYS);

        Button send = button("Send  →", "dark");
        Button structured = button(structuredLabel, "sage");
        Button cancel = button("Cancel", "outline");

        cancel.setOnAction(e -> controller.onCancel());
        cancel.disableProperty().bind(model.cancellableProperty().not());
        cancel.visibleProperty().bind(model.busyProperty());
        cancel.managedProperty().bind(model.busyProperty());

        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(19, 19);
        spinner.visibleProperty().bind(model.busyProperty());
        spinner.managedProperty().bind(model.busyProperty());

        send.disableProperty().bind(model.busyProperty());
        structured.disableProperty().bind(model.busyProperty());

        send.setOnAction(e -> sendMessage(input));

        input.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                sendMessage(input);
            }
        });

        structured.setOnAction(e -> {
            String text = input.getText();

            if (text != null && !text.isBlank()) {
                controller.onStructured(text);
                input.clear();
            }
        });

        HBox row = new HBox(
                9,
                input,
                spinner,
                cancel,
                send,
                structured
        );

        row.setAlignment(Pos.CENTER_LEFT);

        VBox composer = new VBox(7, label, row);
        composer.setPadding(new Insets(11, 20, 13, 20));
        composer.setStyle(
                "-fx-background-color: " + PAPER +
                        "; -fx-border-color: " + LINE +
                        " transparent transparent transparent;"
        );

        return composer;
    }

    private void sendMessage(TextField input) {

        String text = input.getText();

        if (text != null && !text.isBlank()) {
            controller.onSend(text);
            input.clear();
        }
    }

    private Parent welcomeState() {

        ImageView puppy = image("bath-puppy.jpg", 105, 100);

        Label title = new Label("Hello, lovely pet parent.");
        title.setStyle(
                "-fx-text-fill: " + INK +
                        "; -fx-font-size: 18px;" +
                        " -fx-font-weight: bold;" +
                        " -fx-font-family: 'Georgia';"
        );

        Label copy = new Label(
                "Tell us who we're pampering today. Ask about services, prices or your next appointment."
        );
        copy.setWrapText(true);
        copy.setMaxWidth(350);
        copy.setAlignment(Pos.CENTER);
        copy.setStyle(
                "-fx-text-fill: " + MUTED +
                        "; -fx-font-size: 10px;"
        );

        Label example = new Label(
                "“I'd like to book a bath for my dog.”"
        );
        example.setStyle(
                "-fx-text-fill: " + ROSE +
                        "; -fx-background-color: " + CREAM +
                        "; -fx-padding: 9 14;" +
                        " -fx-background-radius: 18;" +
                        " -fx-font-size: 10px;" +
                        " -fx-font-style: italic;"
        );

        VBox box = new VBox(9, puppy, title, copy, example);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(12));

        return box;
    }

    private ImageView image(
            String fileName,
            double width,
            double height) {

        ImageView view = new ImageView();

        URL url = getClass().getResource("/images/" + fileName);

        if (url != null) {
            view.setImage(new Image(url.toExternalForm(), true));
        } else {
            System.err.println(
                    "PawCare image not found: /images/" + fileName
            );
        }

        view.setFitWidth(width);
        view.setFitHeight(height);
        view.setPreserveRatio(true);
        view.setSmooth(true);

        return view;
    }

    private Parent sectionHeading(
            String eyebrow,
            String heading) {

        VBox box = new VBox(
                4,
                infoLabel(eyebrow),
                headingLabel(heading)
        );

        return box;
    }

    private static Label infoLabel(String text) {

        Label label = new Label(text);
        label.setStyle(overlineStyle(ROSE));

        return label;
    }

    private static Label headingLabel(String text) {

        Label label = new Label(text);
        label.setStyle(
                "-fx-text-fill: " + INK +
                        "; -fx-font-size: 16px;" +
                        " -fx-font-weight: bold;" +
                        " -fx-font-family: 'Georgia';"
        );

        return label;
    }

    private static Label navText(String text) {

        Label label = new Label(text);
        label.setStyle(
                "-fx-text-fill: " + INK +
                        "; -fx-font-size: 9px;" +
                        " -fx-font-weight: bold;"
        );

        return label;
    }

    private static Region divider() {

        Region line = new Region();
        line.setPrefHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color: " + LINE + ";");

        return line;
    }

    private static String overlineStyle(String color) {

        return "-fx-text-fill: " + color +
                "; -fx-font-size: 8px;" +
                " -fx-font-weight: bold;";
    }

    private static String pill(String bg, String fg) {

        return "-fx-background-color: " + bg +
                "; -fx-text-fill: " + fg +
                "; -fx-font-size: 9px;" +
                " -fx-font-weight: bold;" +
                " -fx-padding: 7 11;" +
                " -fx-background-radius: 18;";
    }

    private static String panelStyle(String background) {

        return "-fx-background-color: " + background +
                "; -fx-background-radius: 13;" +
                " -fx-border-color: " + LINE +
                "; -fx-border-radius: 13;";
    }

    private static String fieldStyle() {

        return "-fx-background-color: white;" +
                " -fx-text-fill: " + INK +
                "; -fx-prompt-text-fill: #9AA1A5;" +
                " -fx-font-size: 10px;" +
                " -fx-padding: 10 12;" +
                " -fx-background-radius: 8;" +
                " -fx-border-color: " + LINE +
                "; -fx-border-radius: 8;";
    }

    private static Button button(String text, String kind) {

        Button button = new Button(text);

        String style = switch (kind) {
            case "dark" ->
                    "-fx-background-color: " + INK +
                            "; -fx-text-fill: white;";

            case "pink" ->
                    "-fx-background-color: " + ROSE +
                            "; -fx-text-fill: white;";

            case "sage" ->
                    "-fx-background-color: " + SAGE +
                            "; -fx-text-fill: " + INK + ";";

            case "soft" ->
                    "-fx-background-color: " + SKY +
                            "; -fx-text-fill: " + INK + ";";

            default ->
                    "-fx-background-color: transparent;" +
                            " -fx-text-fill: " + ROSE +
                            "; -fx-border-color: " + ROSE +
                            "; -fx-border-width: 1;";
        };

        button.setStyle(
                style +
                        " -fx-font-size: 9px;" +
                        " -fx-font-weight: bold;" +
                        " -fx-padding: 9 12;" +
                        " -fx-background-radius: 8;" +
                        " -fx-border-radius: 8;" +
                        " -fx-cursor: hand;"
        );

        return button;
    }

    private Path findDataFile(String name) {

        return dataFiles.stream()
                .filter(path ->
                        path.getFileName().toString()
                                .equalsIgnoreCase(name)
                )
                .findFirst()
                .orElse(null);
    }

    static String readQuietly(Path file, String ownerId) {
        if (file == null) {
            return "";
        }

        String name = file.getFileName().toString()
                .toLowerCase(Locale.ROOT);

        String owner = ownerId == null ? "" : ownerId.trim();

        try {
            if ("appointments.json".equals(name)) {
                return JsonStore.gson().toJson(
                        JsonStore.of(file, Appointment.class)
                                .findWhere(a -> !owner.isBlank()
                                        && owner.equalsIgnoreCase(a.ownerId())));
            }

            if ("pets.json".equals(name)) {
                return JsonStore.gson().toJson(
                        JsonStore.of(file, Pet.class)
                                .findWhere(p -> !owner.isBlank()
                                        && owner.equalsIgnoreCase(p.ownerId())));
            }

            if (List.of("services.json", "breeds.json",
                    "groomers.json").contains(name)) {
                return Files.exists(file)
                        ? Files.readString(file)
                        : "(file not created yet)";
            }

            return "Raw preview unavailable for this file.";

        } catch (IOException |
                 my.edu.taylors.ap.data.DataAccessException |
                 RuntimeException e) {
            return "Unable to read " + name + ".";
        }
    }

    private boolean confirm(String summary) {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Confirm request");
        alert.setHeaderText(
                "Review your request before saving"
        );

        TextArea text = new TextArea(summary);
        text.setWrapText(true);
        text.setEditable(false);
        text.setPrefSize(520, 240);

        alert.getDialogPane().setContent(text);

        return alert.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .isPresent();
    }

    private void showRules() {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle(
                "House rules - " + profile.groupCode()
        );

        alert.setHeaderText(
                profile.scenario().title() +
                        "  (" + profile.watermarkId() + ")"
        );

        TextArea text = new TextArea(
                String.join(
                        "\n\n",
                        HouseRules.forProfile(profile)
                )
        );

        text.setWrapText(true);
        text.setEditable(false);
        text.setPrefSize(560, 320);

        alert.getDialogPane().setContent(text);
        alert.showAndWait();
    }

    private record AppointmentRow(
            String bookingId,
            String petName,
            String service,
            String groomer,
            String date,
            String start,
            String end,
            long priceSen,
            String ownerId) {

        String price() {
            return "RM " + String.format(
                    Locale.ROOT,
                    "%.2f",
                    priceSen / 100.0
            );
        }

        String searchText() {
            return (
                    bookingId + " " +
                            petName + " " +
                            service + " " +
                            groomer + " " +
                            ownerId
            ).toLowerCase(Locale.ROOT);
        }
    }

    private static final class EntryCell
            extends ListCell<Entry> {

        @Override
        protected void updateItem(Entry entry, boolean empty) {

            super.updateItem(entry, empty);

            if (empty || entry == null) {
                setText(null);
                setGraphic(null);
                setStyle(
                        "-fx-background-color: transparent;"
                );
                return;
            }

            Label role = new Label(
                    entry.role().toString()
            );

            role.setStyle(
                    overlineStyle(
                            entry.role() ==
                                    ConversationModel.Role.USER
                                    ? ROSE
                                    : INK
                    )
            );

            javafx.scene.text.Text message =
                    new javafx.scene.text.Text(entry.text());

            message.setFill(javafx.scene.paint.Color.web(INK));
            message.setFont(javafx.scene.text.Font.font(10));

            message.wrappingWidthProperty().bind(
                    javafx.beans.binding.Bindings.max(80,
                            javafx.beans.binding.Bindings.min(
                                    470, widthProperty().subtract(60))));

            Label time = new Label(
                    String.valueOf(entry.time())
            );

            time.setStyle(
                    "-fx-text-fill: " + MUTED +
                            "; -fx-font-size: 8px;"
            );

            VBox bubble = new VBox(
                    5,
                    role,
                    message,
                    time
            );

            bubble.setPadding(
                    new Insets(10, 13, 9, 13)
            );
            bubble.setMaxWidth(500);

            HBox row = new HBox(bubble);
            row.setPadding(new Insets(4, 8, 4, 8));

            switch (entry.role()) {

                case USER -> {
                    bubble.setStyle(
                            "-fx-background-color: " + BLUSH +
                                    "; -fx-background-radius: 12 12 3 12;"
                    );
                    row.setAlignment(Pos.CENTER_RIGHT);
                }

                case AGENT -> {
                    bubble.setStyle(
                            "-fx-background-color: " + CREAM +
                                    "; -fx-border-color: " + LINE +
                                    "; -fx-border-radius: 12 12 12 3;" +
                                    " -fx-background-radius: 12 12 12 3;"
                    );
                    row.setAlignment(Pos.CENTER_LEFT);
                }

                case SYSTEM -> {
                    bubble.setStyle(
                            "-fx-background-color: " + SKY +
                                    "; -fx-background-radius: 9;"
                    );
                    row.setAlignment(Pos.CENTER);
                }

                case ERROR -> {
                    bubble.setStyle(
                            "-fx-background-color: #F6E2DF;" +
                                    " -fx-background-radius: 9;"
                    );
                    row.setAlignment(Pos.CENTER_LEFT);
                }
            }

            setText(null);
            setGraphic(row);
            setStyle(
                    "-fx-background-color: transparent;"
            );
        }
    }
}