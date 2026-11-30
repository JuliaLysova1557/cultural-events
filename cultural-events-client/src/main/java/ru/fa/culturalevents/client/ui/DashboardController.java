package ru.fa.culturalevents.client.ui;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javafx.fxml.FXML;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import ru.fa.culturalevents.client.AppContext;
import ru.fa.culturalevents.client.api.ApiException;
import ru.fa.culturalevents.client.auth.AuthResponse;
import ru.fa.culturalevents.client.auth.Role;
import ru.fa.culturalevents.client.catalog.Category;
import ru.fa.culturalevents.client.catalog.EventModels;
import ru.fa.culturalevents.client.navigation.ViewNavigator;
import ru.fa.culturalevents.client.registration.RegistrationInfo;
import ru.fa.culturalevents.client.settings.UserPreferences;

/** Контроллер кабинета: боковое меню по роли, каталог, регистрации и страница «Об авторе». */
public final class DashboardController {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    @FXML private Label userNameLabel;
    @FXML private Label roleLabel;
    @FXML private VBox navigationBox;
    @FXML private VBox contentBox;

    private TextField searchField;
    private ComboBox<Category> categoryBox;
    private DatePicker fromDate;
    private DatePicker toDate;
    private int catalogPage;
    private ComboBox<CatalogOrder> catalogOrder;
    private boolean showTable;
    private EventModels.Page displayedPage;
    private long catalogRequest;
    private Button activeMenuButton;
    private OrganizerSection organizerSection;
    private AdminSection adminSection;
    private Role currentRole;

    @FXML
    private void initialize() {
        AuthResponse session = AppContext.session().current()
                .orElseThrow(() -> new IllegalStateException("Отсутствует активная сессия"));
        userNameLabel.setText(session.user().fullName());
        roleLabel.setText(session.user().role().getDisplayName());
        currentRole = session.user().role();
        organizerSection = new OrganizerSection(contentBox);
        adminSection = new AdminSection(contentBox);
        menuFor(session.user().role()).forEach(this::addMenuButton);
        addMenuButton("Об авторе");
        if (session.user().role() == Role.USER) showCatalog();
        else if (session.user().role() == Role.ORGANIZER) organizerSection.showEvents();
        else adminSection.showModeration();
    }

    @FXML
    private void logout() {
        AppContext.session().clear();
        ViewNavigator.showLogin();
    }

    private List<String> menuFor(Role role) {
        return switch (role) {
            case USER -> List.of("Каталог мероприятий", "Мои регистрации");
            case ORGANIZER -> List.of("Мои мероприятия", "Статистика");
            case ADMIN -> List.of("Модерация", "Пользователи", "Площадки", "Категории", "Статистика", "Журнал действий");
        };
    }

    private void addMenuButton(String title) {
        Button button = new Button(title);
        button.getStyleClass().add("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> {
            selectMenu(button);
            if ("Каталог мероприятий".equals(title)) showCatalog();
            else if ("Мои регистрации".equals(title)) showRegistrations();
            else if ("Мои мероприятия".equals(title)) organizerSection.showEvents();
            else if ("Модерация".equals(title)) adminSection.showModeration();
            else if ("Пользователи".equals(title)) adminSection.showUsers();
            else if ("Площадки".equals(title)) adminSection.showVenues();
            else if ("Категории".equals(title)) adminSection.showCategories();
            else if ("Журнал действий".equals(title)) adminSection.showAudit();
            else if ("Об авторе".equals(title)) showAuthor();
            else if ("Статистика".equals(title) && currentRole == Role.ORGANIZER) organizerSection.showStatistics();
            else if ("Статистика".equals(title) && currentRole == Role.ADMIN) adminSection.showStatistics();
            else showAlert(Alert.AlertType.ERROR, "Раздел недоступен",
                    "Не удалось открыть раздел «" + title + "».");
        });
        navigationBox.getChildren().add(button);
        if (activeMenuButton == null) selectMenu(button);
    }

    private void selectMenu(Button button) {
        if (activeMenuButton != null) activeMenuButton.getStyleClass().remove("nav-button-active");
        activeMenuButton = button;
        if (!button.getStyleClass().contains("nav-button-active")) button.getStyleClass().add("nav-button-active");
    }

    private void showCatalog() {
        contentBox.getChildren().clear();
        contentBox.setAlignment(Pos.TOP_LEFT);
        catalogPage = 0;
        displayedPage = null;
        Label description = label("Найдите событие по названию, категории или подходящей дате.", "dashboard-description");

        searchField = new TextField();
        searchField.setPromptText("Название или описание");
        searchField.getStyleClass().add("catalog-search");
        searchField.setOnAction(event -> applyFilters());
        // Фильтры восстанавливаются из файла настроек, сохранённого при прошлом запуске.
        searchField.setText(UserPreferences.catalogQuery());
        categoryBox = new ComboBox<>();
        categoryBox.setPromptText("Все категории");
        categoryBox.setPrefWidth(180);
        fromDate = new DatePicker();
        DatePickerSupport.apply(fromDate);
        fromDate.setPrefWidth(174);
        fromDate.setMinWidth(174);
        fromDate.setValue(UserPreferences.catalogFrom().orElse(null));
        toDate = new DatePicker();
        DatePickerSupport.apply(toDate);
        toDate.setPrefWidth(174);
        toDate.setMinWidth(174);
        toDate.setValue(UserPreferences.catalogTo().orElse(null));

        Button findButton = new Button("Найти");
        findButton.getStyleClass().add("primary-button");
        findButton.setOnAction(event -> applyFilters());
        Button clearButton = new Button("Сбросить");
        clearButton.getStyleClass().add("secondary-button");
        clearButton.setOnAction(event -> {
            searchField.clear(); categoryBox.setValue(null); fromDate.setValue(null); toDate.setValue(null);
            catalogOrder.setValue(CatalogOrder.TITLE);
            applyFilters();
        });

        searchField.setPrefWidth(390);
        HBox searchRow = new HBox(10, searchField, categoryBox);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        HBox dates = new HBox(10, label("Период проведения:", "filter-label"), fromDate, toDate);
        dates.setAlignment(Pos.CENTER_LEFT);
        HBox filterActions = new HBox(10, findButton, clearButton);
        filterActions.setAlignment(Pos.CENTER_LEFT);
        FlowPane period = new FlowPane(10, 8, dates, filterActions);
        period.setRowValignment(javafx.geometry.VPos.CENTER);
        VBox filters = new VBox(10, searchRow, period);
        filters.getStyleClass().add("filter-bar");
        VBox results = new VBox(16);
        results.setId("catalogResults");
        catalogOrder = new ComboBox<>();
        catalogOrder.getItems().setAll(CatalogOrder.values());
        catalogOrder.setValue(CatalogOrder.saved());
        catalogOrder.setAccessibleText("Сортировка каталога");
        catalogOrder.setOnAction(event -> applyFilters());
        showTable = UserPreferences.catalogTableView();
        Button layout = new Button(showTable ? "Карточки" : "Таблица");
        layout.getStyleClass().add("secondary-button");
        layout.setOnAction(event -> {
            showTable = !showTable;
            layout.setText(showTable ? "Карточки" : "Таблица");
            saveFilters();
            if (displayedPage != null) renderEventPage(results, displayedPage);
        });
        filters.getChildren().add(new HBox(10, label("Сортировка", "filter-label"), catalogOrder, layout));
        contentBox.getChildren().addAll(label("КАТАЛОГ", "eyebrow"), label("Культурные мероприятия", "dashboard-title"),
                description, filters, results);

        FxTask.run(AppContext.catalogApi()::categories,
                categories -> {
                    categoryBox.getItems().setAll(categories);
                    // Категория выбирается после загрузки справочника: до этого списка ещё нет.
                    UserPreferences.catalogCategoryId().ifPresent(saved -> categoryBox.getItems().stream()
                            .filter(category -> category.id().equals(saved))
                            .findFirst().ifPresent(categoryBox::setValue));
                },
                error -> showInlineError(results, error));
        loadEvents(results, 0);
    }

    private void applyFilters() {
        if (fromDate.getValue() != null && toDate.getValue() != null && fromDate.getValue().isAfter(toDate.getValue())) {
            showAlert(Alert.AlertType.WARNING, "Некорректный период", "Дата начала позже даты окончания.");
            return;
        }
        saveFilters();
        VBox results = (VBox) contentBox.lookup("#catalogResults");
        if (results != null) loadEvents(results, 0);
    }

    /** Запоминает текущие значения фильтров каталога для следующего запуска. */
    private void saveFilters() {
        Category category = categoryBox == null ? null : categoryBox.getValue();
        CatalogOrder order = catalogOrder == null ? CatalogOrder.TITLE : catalogOrder.getValue();
        UserPreferences.saveCatalogFilters(
                searchField == null ? null : searchField.getText(),
                category == null ? null : category.id(),
                fromDate == null ? null : fromDate.getValue(),
                toDate == null ? null : toDate.getValue(),
                order == null ? CatalogOrder.TITLE.name() : order.name(),
                showTable);
    }

    private void loadEvents(VBox results, int page) {
        long request = ++catalogRequest;
        displayedPage = null;
        showLoading(results);
        String query = searchField == null ? null : searchField.getText();
        Category category = categoryBox == null ? null : categoryBox.getValue();
        var from = fromDate == null ? null : fromDate.getValue();
        var to = toDate == null ? null : toDate.getValue();
        CatalogOrder order = catalogOrder.getValue();
        FxTask.run(() -> AppContext.catalogApi().events(query, category, from, to, page, order.field, order.direction),
                response -> {
                    if (request == catalogRequest && results.getParent() == contentBox) renderEventPage(results, response);
                }, error -> {
                    if (request == catalogRequest && results.getParent() == contentBox) showInlineError(results, error);
                });
    }

    private void renderEventPage(VBox results, EventModels.Page page) {
        displayedPage = page;
        catalogPage = page.page();
        results.getChildren().clear();
        results.getChildren().add(label(pluralEvents(page.totalElements()), "result-count"));
        if (page.content().isEmpty()) {
            results.getChildren().add(emptyState("Мероприятия не найдены",
                    "Попробуйте изменить поисковый запрос или параметры фильтра."));
            return;
        }
        FlowPane cards = new FlowPane(16, 16);
        cards.setPrefWrapLength(760);
        page.content().forEach(event -> cards.getChildren().add(eventCard(event)));
        results.getChildren().add(showTable ? eventTable(page.content()) : cards);
        Label pageLabel = label("Страница " + (page.page() + 1) + " из " + page.totalPages(), "page-label");
        Button previous = new Button("← Назад");
        previous.getStyleClass().add("secondary-button");
        previous.setDisable(page.first());
        previous.setOnAction(event -> loadEvents(results, catalogPage - 1));
        Button next = new Button("Вперёд →");
        next.getStyleClass().add("secondary-button");
        next.setDisable(page.last());
        next.setOnAction(event -> loadEvents(results, catalogPage + 1));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox pagination = new HBox(10, previous, spacer, pageLabel, next);
        pagination.setAlignment(Pos.CENTER);
        pagination.getStyleClass().add("pagination");
        results.getChildren().add(pagination);
    }

    private TableView<EventModels.Summary> eventTable(List<EventModels.Summary> events) {
        TableView<EventModels.Summary> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        int rowHeight = 54;
        table.setFixedCellSize(rowHeight);
        table.setPrefHeight(38 + events.size() * rowHeight);
        table.getColumns().add(column("Мероприятие", EventModels.Summary::title));
        table.getColumns().add(column("Категория", event -> event.category().name()));
        table.getColumns().add(column("Возраст", event -> event.ageLimit() + "+"));
        table.getColumns().add(column("Ближайший сеанс",
                event -> event.nextSession() == null ? "—" : format(event.nextSession().startsAt())));
        TableColumn<EventModels.Summary, Void> actions = new TableColumn<>("Просмотр");
        actions.setSortable(false);
        actions.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final Button details = new Button("Подробнее");
            {
                setAlignment(Pos.CENTER);
                details.getStyleClass().add("secondary-button");
                details.setStyle("-fx-padding: 5 12 5 12;");
                details.setOnAction(event -> {
                    var item = getTableRow().getItem();
                    if (item != null) showEventDetail(item.id());
                });
            }
            @Override protected void updateItem(Void unused, boolean empty) {
                super.updateItem(unused, empty);
                setGraphic(empty ? null : details);
            }
        });
        table.getColumns().add(actions);
        table.getItems().setAll(events);
        return table;
    }

    private static TableColumn<EventModels.Summary, String> column(
            String title, java.util.function.Function<EventModels.Summary, String> value
    ) {
        var column = new TableColumn<EventModels.Summary, String>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setSortable(false);
        return column;
    }

    private void showAuthor() {
        Label description = label("Финансовый университет · Институт открытого образования · ДПИ23-1",
                "dashboard-description");
        description.setWrapText(true);
        Label experience = label("В ходе проекта разработаны настольный интерфейс на JavaFX, серверное API "
                + "на Spring Boot и схема PostgreSQL. Для работы с данными использованы JPA и Hibernate.",
                "card-description");
        experience.setWrapText(true);
        contentBox.getChildren().setAll(label("Об авторе", "dashboard-title"),
                label("Лысова Юлия Николаевна", "card-title"), description, experience,
                label("Работа над проектом: 20.10.2026–19.11.2026", "dashboard-description"),
                label("Электронная почта: ljn1557@mail.ru", "dashboard-description"));
    }

    private enum CatalogOrder {
        TITLE("По названию", "title", "asc"),
        NEWEST("Сначала добавленные позже", "createdAt", "desc"),
        AGE("По возрастному ограничению", "ageLimit", "asc");

        private final String label;
        private final String field;
        private final String direction;

        CatalogOrder(String label, String field, String direction) {
            this.label = label;
            this.field = field;
            this.direction = direction;
        }

        @Override public String toString() {
            return label;
        }

        /** @return сортировка из файла настроек либо сортировка по названию */
        static CatalogOrder saved() {
            return UserPreferences.catalogOrder().map(name -> {
                try {
                    return CatalogOrder.valueOf(name);
                } catch (IllegalArgumentException exception) {
                    return TITLE;
                }
            }).orElse(TITLE);
        }
    }

    private VBox eventCard(EventModels.Summary event) {
        Label title = label(event.title(), "card-title");
        title.setWrapText(true);
        Label description = label(shorten(event.description(), 150), "card-description");
        description.setWrapText(true);
        VBox sessionInfo = new VBox(4);
        if (event.nextSession() == null) {
            sessionInfo.getChildren().add(label("Ближайшие сеансы пока не назначены", "muted-label"));
        } else {
            EventModels.SessionInfo session = event.nextSession();
            sessionInfo.getChildren().addAll(label(format(session.startsAt()) + " • " + session.venue().name(), "session-date"),
                    label(seats(session.availableSeats()), "seats-label"));
        }
        Button details = new Button("Подробнее");
        details.getStyleClass().add("primary-button");
        details.setMaxWidth(Double.MAX_VALUE);
        details.setOnAction(action -> showEventDetail(event.id()));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(8, label(event.category().name().toUpperCase(), "card-category"), spacer,
                label(event.ageLimit() + "+", "age-badge"));
        VBox card = new VBox(13, header, title, description, sessionInfo, details);
        card.getStyleClass().add("event-card");
        card.setPrefWidth(340);
        return card;
    }

    private void showEventDetail(Long eventId) {
        VBox loading = showLoading(contentBox);
        FxTask.runFor(loading, () -> {
            EventModels.Detail event = AppContext.catalogApi().event(eventId);
            Set<Long> activeSessions = Arrays.stream(AppContext.registrationApi().mine())
                    .filter(registration -> registration.status() == RegistrationInfo.Status.ACTIVE)
                    .map(RegistrationInfo::sessionId)
                    .collect(Collectors.toSet());
            return new EventDetailView(event, activeSessions);
        }, this::renderEventDetail,
                error -> showInlineError(contentBox, error));
    }

    private void renderEventDetail(EventDetailView view) {
        EventModels.Detail event = view.event();
        contentBox.getChildren().clear();
        Button back = new Button("← Вернуться в каталог");
        back.getStyleClass().add("back-button");
        back.setOnAction(action -> showCatalog());
        Label title = label(event.title(), "dashboard-title");
        title.setWrapText(true);
        Label description = label(event.description(), "detail-description");
        description.setWrapText(true);
        VBox sessions = new VBox(12);
        if (event.sessions().isEmpty()) sessions.getChildren().add(emptyState("Сеансов пока нет", "Организатор ещё не добавил расписание."));
        else event.sessions().forEach(session -> sessions.getChildren().add(
                sessionCard(event.id(), session, view.activeSessionIds().contains(session.id()))));
        contentBox.getChildren().addAll(back, label(event.category().name().toUpperCase(), "eyebrow"), title,
                label(event.ageLimit() + "+  •  Организатор: " + event.organizer().fullName(), "detail-meta"),
                description, label("Доступные сеансы", "section-title"), sessions);
    }

    private HBox sessionCard(Long eventId, EventModels.SessionInfo session, boolean registered) {
        VBox info = new VBox(5, label(format(session.startsAt()) + " — " + time(session.endsAt()), "session-title"),
                label(session.venue().name() + " • " + session.venue().address(), "muted-label"));
        HBox.setHgrow(info, Priority.ALWAYS);
        Label available = label(seats(session.availableSeats()), session.availableSeats() > 0 ? "seats-label" : "seats-empty");
        Button register = new Button(registered ? "Вы зарегистрированы" : "Зарегистрироваться");
        register.getStyleClass().add(registered ? "secondary-button" : "primary-button");
        register.setDisable(registered || session.availableSeats() == 0
                || !session.startsAt().isAfter(OffsetDateTime.now()));
        register.setOnAction(action -> registerForSession(eventId, session));
        HBox card = new HBox(18, info, available, register);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("session-card");
        return card;
    }

    private record EventDetailView(EventModels.Detail event, Set<Long> activeSessionIds) {
    }

    private void registerForSession(Long eventId, EventModels.SessionInfo session) {
        if (!Dialogs.confirm("Подтверждение регистрации", "Подтвердите выбор сеанса",
                "Зарегистрироваться на сеанс " + format(session.startsAt()) + "?")) return;
        VBox loading = showLoading(contentBox);
        FxTask.runFor(loading, () -> AppContext.registrationApi().register(session.id()), registration -> {
            showAlert(Alert.AlertType.INFORMATION, "Регистрация выполнена",
                    "Мероприятие добавлено в раздел «Мои регистрации».");
            showEventDetail(eventId);
        }, error -> {
            showAlert(Alert.AlertType.ERROR, "Не удалось зарегистрироваться", message(error));
            showEventDetail(eventId);
        });
    }

    private void showRegistrations() {
        contentBox.getChildren().clear();
        contentBox.getChildren().addAll(label("ЛИЧНЫЙ КАБИНЕТ", "eyebrow"), label("Мои регистрации", "dashboard-title"),
                label("Здесь собраны выбранные сеансы и история отмен.", "dashboard-description"));
        VBox list = new VBox(12);
        contentBox.getChildren().add(list);
        showLoading(list);
        FxTask.run(AppContext.registrationApi()::mine,
                registrations -> renderRegistrations(list, Arrays.asList(registrations)),
                error -> showInlineError(list, error));
    }

    private void renderRegistrations(VBox container, List<RegistrationInfo> registrations) {
        container.getChildren().clear();
        if (registrations.isEmpty()) {
            Button catalog = new Button("Перейти в каталог");
            catalog.getStyleClass().add("primary-button");
            catalog.setOnAction(event -> { selectMenu((Button) navigationBox.getChildren().getFirst()); showCatalog(); });
            VBox empty = emptyState("Регистраций пока нет",
                    "Выберите интересное мероприятие и зарегистрируйтесь на удобный сеанс.");
            empty.getChildren().add(catalog);
            container.getChildren().add(empty);
            return;
        }
        registrations.forEach(registration -> container.getChildren().add(registrationCard(registration)));
    }

    private HBox registrationCard(RegistrationInfo registration) {
        Label status = label(registration.status() == RegistrationInfo.Status.ACTIVE ? "АКТИВНА" : "ОТМЕНЕНА",
                registration.status() == RegistrationInfo.Status.ACTIVE ? "status-active" : "status-cancelled");
        VBox info = new VBox(6, status, label(registration.eventTitle(), "registration-title"),
                label(format(registration.startsAt()) + " — " + time(registration.endsAt()), "session-date"),
                label(registration.venue() + " • " + registration.address(), "muted-label"));
        HBox.setHgrow(info, Priority.ALWAYS);
        Button details = new Button("О мероприятии");
        details.getStyleClass().add("secondary-button");
        details.setOnAction(event -> showEventDetail(registration.eventId()));
        Button cancel = new Button("Отменить регистрацию");
        cancel.getStyleClass().add("danger-button");
        cancel.setVisible(registration.status() == RegistrationInfo.Status.ACTIVE);
        cancel.setManaged(cancel.isVisible());
        cancel.setDisable(!registration.startsAt().isAfter(OffsetDateTime.now()));
        cancel.setOnAction(event -> cancelRegistration(registration));
        VBox actions = new VBox(8, details, cancel);
        actions.setAlignment(Pos.CENTER_RIGHT);
        HBox card = new HBox(22, info, actions);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("registration-card");
        return card;
    }

    private void cancelRegistration(RegistrationInfo registration) {
        if (!Dialogs.confirm("Отмена регистрации", "Подтвердите отмену",
                "Отменить регистрацию на «" + registration.eventTitle() + "»?")) return;
        FxTask.runFor(contentBox.getChildren().getFirst(),
                () -> AppContext.registrationApi().cancel(registration.id()), ignored -> showRegistrations(),
                error -> showAlert(Alert.AlertType.ERROR, "Не удалось отменить регистрацию", message(error)));
    }

    private void showWelcome(AuthResponse session) {
        contentBox.getChildren().clear();
        contentBox.getChildren().addAll(label("РАБОЧЕЕ ПРОСТРАНСТВО", "eyebrow"),
                label("Здравствуйте, " + firstName(session.user().fullName()) + "!", "dashboard-title"),
                label(descriptionFor(session.user().role()), "dashboard-description"));
        VBox card = new VBox(12, label("Система подключена", "success-title"),
                new Label("Авторизация выполнена успешно. Доступные разделы показаны в меню слева."));
        card.getStyleClass().add("status-card");
        contentBox.getChildren().add(card);
    }

    private static VBox showLoading(VBox container) {
        container.getChildren().clear();
        ProgressIndicator indicator = new ProgressIndicator();
        indicator.setPrefSize(42, 42);
        VBox loading = new VBox(12, indicator, label("Загрузка данных…", "muted-label"));
        loading.setAlignment(Pos.CENTER);
        loading.setMinHeight(180);
        container.getChildren().add(loading);
        return loading;
    }

    private static void showInlineError(VBox container, Throwable error) {
        container.getChildren().clear();
        VBox box = emptyState("Не удалось загрузить данные", message(error));
        box.getStyleClass().add("error-state");
        container.getChildren().add(box);
    }

    private static VBox emptyState(String title, String text) {
        Label description = label(text, "muted-label");
        description.setWrapText(true);
        VBox box = new VBox(9, label(title, "empty-title"), description);
        box.getStyleClass().add("empty-state");
        return box;
    }

    private static Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    private static String format(OffsetDateTime value) {
        return value.atZoneSameInstant(ZoneId.systemDefault()).format(DATE_TIME);
    }

    private static String time(OffsetDateTime value) {
        return value.atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    private static String seats(int count) {
        if (count == 0) return "Мест нет";
        int lastTwo = count % 100, last = count % 10;
        String word = lastTwo >= 11 && lastTwo <= 14 ? "мест"
                : last == 1 ? "место" : last >= 2 && last <= 4 ? "места" : "мест";
        return count + " " + word;
    }

    private static String pluralEvents(long count) {
        int lastTwo = (int) (count % 100), last = (int) (count % 10);
        String word = lastTwo >= 11 && lastTwo <= 14 ? "мероприятий"
                : last == 1 ? "мероприятие" : last >= 2 && last <= 4 ? "мероприятия" : "мероприятий";
        return "Найдено: " + count + " " + word;
    }

    private static String shorten(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value == null ? "" : value;
        return value.substring(0, maxLength - 1).stripTrailing() + "…";
    }

    private static String message(Throwable error) {
        return error instanceof ApiException apiException ? apiException.getMessage()
                : "Произошла непредвиденная ошибка. Попробуйте ещё раз.";
    }

    private static void showAlert(Alert.AlertType type, String title, String text) {
        Dialogs.notice(type, title, text);
    }

    private static String firstName(String fullName) {
        int separator = fullName.indexOf(' ');
        return separator > 0 ? fullName.substring(0, separator) : fullName;
    }

    private static String descriptionFor(Role role) {
        return switch (role) {
            case USER -> "Выбирайте культурные мероприятия и управляйте своими регистрациями.";
            case ORGANIZER -> "Создавайте мероприятия, управляйте сеансами и отслеживайте статистику.";
            case ADMIN -> "Проверяйте мероприятия, управляйте пользователями и контролируйте работу системы.";
        };
    }
}
