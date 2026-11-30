package ru.fa.culturalevents.client.ui;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import ru.fa.culturalevents.client.AppContext;
import ru.fa.culturalevents.client.admin.AdminModels;
import ru.fa.culturalevents.client.api.ApiException;
import ru.fa.culturalevents.client.auth.Role;

/** Экраны администратора: модерация, пользователи, площадки, категории, статистика и журнал. */
public final class AdminSection {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");
    private final VBox content;
    private int userPage;
    private int auditPage;
    private TextField userSearch;
    private TextField auditAction;
    private TextField auditEntity;

    /** @param content область содержимого кабинета */
    public AdminSection(VBox content) {
        this.content = content;
    }

    /** Показывает очередь модерации. */
    public void showModeration() {
        content.getChildren().clear();
        content.getChildren().add(titleBox("АДМИНИСТРИРОВАНИЕ", "Очередь модерации",
                "Проверьте описание, расписание и площадки перед публикацией мероприятия."));
        VBox list = new VBox(12);
        content.getChildren().add(list);
        showLoading(list);
        FxTask.run(AppContext.adminApi()::moderationQueue,
                queue -> renderQueue(list, queue), error -> showError(list, error));
    }

    private void renderQueue(VBox list, AdminModels.ModerationSummary[] queue) {
        list.getChildren().clear();
        list.getChildren().add(label("Ожидают проверки: " + queue.length, "result-count"));
        if (queue.length == 0) {
            list.getChildren().add(emptyState("Очередь пуста", "Новых мероприятий для проверки пока нет."));
            return;
        }
        Arrays.stream(queue).forEach(item -> {
            VBox info = new VBox(5, label(item.title(), "organizer-event-title"),
                    label(item.category() + " • организатор: " + item.organizer(), "muted-label"),
                    label("Отправлено " + format(item.submittedAt()), "session-date"));
            HBox.setHgrow(info, Priority.ALWAYS);
            Button open = secondary("Проверить");
            open.setOnAction(event -> showModerationEvent(item.id()));
            HBox row = new HBox(18, info, open);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("organizer-event-card");
            list.getChildren().add(row);
        });
    }

    private void showModerationEvent(Long eventId) {
        VBox loading = showLoading(content);
        FxTask.runFor(loading, () -> AppContext.adminApi().moderationEvent(eventId), this::renderModerationEvent,
                error -> showError(content, error));
    }

    private void renderModerationEvent(AdminModels.ModerationDetail event) {
        content.getChildren().clear();
        Button back = new Button("← К очереди модерации");
        back.getStyleClass().add("back-button");
        back.setOnAction(action -> showModeration());
        Button reject = danger("Вернуть на доработку");
        reject.setOnAction(action -> rejectEvent(event));
        Button approve = new Button("Одобрить и опубликовать");
        approve.getStyleClass().add("primary-button");
        approve.setOnAction(action -> approveEvent(event));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(10, spacer, reject, approve);

        Label title = label(event.title(), "dashboard-title");
        title.setWrapText(true);
        Label description = label(event.description(), "detail-description");
        description.setWrapText(true);
        VBox sessions = new VBox(10);
        event.sessions().forEach(session -> {
            VBox info = new VBox(5,
                    label(format(session.startsAt()) + " — " + localTime(session.endsAt()), "session-title"),
                    label(session.venue() + " • " + session.address(), "muted-label"),
                    label("Вместимость: " + session.capacity() + " чел.", "seats-label"));
            HBox row = new HBox(info);
            row.getStyleClass().add("session-card");
            sessions.getChildren().add(row);
        });
        content.getChildren().addAll(back, actions, label("НА МОДЕРАЦИИ", "status-submitted"), title,
                label(event.category() + " • " + event.ageLimit() + "+ • организатор: " + event.organizer(),
                        "detail-meta"),
                description, label("Расписание", "section-title"), sessions);
    }

    private void approveEvent(AdminModels.ModerationDetail event) {
        if (!confirmed("Опубликовать мероприятие?",
                "После одобрения оно станет доступно пользователям в каталоге.")) return;
        VBox loading = showLoading(content);
        FxTask.runFor(loading, () -> AppContext.adminApi().approve(event.id()), ignored -> {
            alert(Alert.AlertType.INFORMATION, "Мероприятие опубликовано", "Решение сохранено в журнале действий.");
            showModeration();
        }, error -> {
            alert(Alert.AlertType.ERROR, "Не удалось одобрить мероприятие", message(error));
            showModerationEvent(event.id());
        });
    }

    private void rejectEvent(AdminModels.ModerationDetail event) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Возврат на доработку");
        dialog.setHeaderText("Укажите замечания организатору");
        ButtonType send = new ButtonType("Вернуть", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(send, cancel);
        dialog.getDialogPane().getStylesheets().add(
                AdminSection.class.getResource("/styles/app.css").toExternalForm());
        Dialogs.markSecondary(dialog, cancel);
        TextArea reason = new TextArea();
        reason.setPromptText("Что необходимо исправить?");
        reason.setWrapText(true);
        reason.setPrefRowCount(6);
        dialog.getDialogPane().setContent(reason);
        dialog.getDialogPane().setPrefWidth(570);
        dialog.getDialogPane().lookupButton(send).addEventFilter(javafx.event.ActionEvent.ACTION, action -> {
            if (reason.getText().isBlank() || reason.getText().strip().length() > 1000) {
                action.consume();
                alert(Alert.AlertType.WARNING, "Проверьте комментарий",
                        "Причина обязательна и не должна превышать 1000 символов.");
            }
        });
        dialog.setResultConverter(button -> button == send ? reason.getText().strip() : null);
        dialog.showAndWait().ifPresent(value -> {
            VBox loading = showLoading(content);
            FxTask.runFor(loading, () -> AppContext.adminApi().reject(event.id(), value), ignored -> showModeration(),
                    error -> {
                        alert(Alert.AlertType.ERROR, "Не удалось вернуть мероприятие", message(error));
                        showModerationEvent(event.id());
                    });
        });
    }

    /** Показывает список пользователей с автопоиском. */
    public void showUsers() {
        content.getChildren().clear();
        userPage = 0;
        userSearch = new TextField();
        userSearch.setPromptText("Поиск по имени или электронной почте");
        userSearch.getStyleClass().add("user-search");
        userSearch.setOnAction(event -> loadUsers(0));
        PauseTransition searchDelay = new PauseTransition(Duration.seconds(1));
        searchDelay.setOnFinished(event -> loadUsers(0));
        userSearch.textProperty().addListener((observable, oldValue, newValue) -> searchDelay.playFromStart());
        Button requests = secondary("Запросы на сброс пароля");
        requests.setOnAction(event -> showPasswordResetRequests());
        HBox search = new HBox(12, userSearch, requests);
        search.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(userSearch, Priority.ALWAYS);
        search.getStyleClass().add("user-search-bar");
        VBox list = new VBox(8);
        list.setId("adminUsersList");
        content.getChildren().addAll(titleBox("ДОСТУП", "Пользователи",
                "Назначайте роли и временно ограничивайте доступ к системе."), search, list);
        loadUsers(0);
    }

    private void showPasswordResetRequests() {
        Button back = new Button("← К пользователям");
        back.getStyleClass().add("back-button");
        back.setOnAction(event -> showUsers());
        Button refresh = secondary("Обновить");
        VBox list = new VBox(10);
        refresh.setOnAction(event -> loadPasswordResetRequests(list));
        HBox actions = new HBox(12, back, refresh);
        actions.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().setAll(actions, titleBox("ДОСТУП", "Запросы на сброс пароля",
                "Перед сбросом убедитесь, что заявку подал владелец аккаунта."), list);
        loadPasswordResetRequests(list);
    }

    private void loadPasswordResetRequests(VBox list) {
        showLoading(list);
        FxTask.run(AppContext.adminApi()::passwordResetRequests, requests -> {
            list.getChildren().clear();
            if (requests.length == 0) {
                list.getChildren().add(emptyState("Заявок пока нет", "Новые запросы появятся здесь."));
                return;
            }
            for (var request : requests) {
                Label email = label(request.email(), "muted-label");
                email.setWrapText(true);
                VBox info = new VBox(5, label(request.fullName(), "registration-title"), email,
                        label(format(request.requestedAt()), "session-date"));
                HBox.setHgrow(info, Priority.ALWAYS);
                Button reset = secondary("Сбросить пароль");
                reset.setOnAction(event -> resetPassword(list, request, reset));
                HBox row = new HBox(18, info, reset);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("organizer-event-card");
                list.getChildren().add(row);
            }
        }, error -> showError(list, error));
    }

    private void resetPassword(VBox list, AdminModels.PasswordResetRequest request, Button reset) {
        if (!confirmed("Сбросить пароль для " + request.email() + "?",
                "Подтвердите, что вы проверили владельца аккаунта. Текущий пароль и активные сеансы перестанут действовать.")) {
            return;
        }
        reset.setDisable(true);
        FxTask.runFor(content, () -> AppContext.adminApi().resetPassword(request.id()), result -> {
            showNewPassword(request.email(), result.password());
            if (list.getParent() == content) loadPasswordResetRequests(list);
        }, error -> {
            alert(Alert.AlertType.ERROR, "Не удалось сбросить пароль", message(error));
            if (list.getParent() == content) loadPasswordResetRequests(list);
        });
    }

    private void showNewPassword(String email, String password) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(content.getScene().getWindow());
        dialog.setTitle("Новый пароль");
        dialog.setHeaderText("Пароль обновлён");
        var pane = dialog.getDialogPane();
        pane.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
        pane.getButtonTypes().add(new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE));
        pane.setPrefWidth(490);
        TextField value = new TextField(password);
        value.setEditable(false);
        HBox.setHgrow(value, Priority.ALWAYS);
        Button copy = secondary("Скопировать");
        Label status = label("Пароль доступен до закрытия окна.", "muted-label");
        copy.setOnAction(event -> {
            ClipboardContent data = new ClipboardContent();
            data.putString(password);
            status.setText(Clipboard.getSystemClipboard().setContent(data)
                    ? "Скопировано в буфер обмена" : "Не удалось скопировать пароль");
        });
        HBox controls = new HBox(10, value, copy);
        controls.setAlignment(Pos.CENTER_LEFT);
        pane.setContent(new VBox(12, label(email, "field-label"), controls, status));
        dialog.showAndWait();
    }

    private void loadUsers(int page) {
        VBox list = (VBox) content.lookup("#adminUsersList");
        if (list == null) return;
        showLoading(list);
        String query = userSearch.getText();
        FxTask.run(() -> AppContext.adminApi().users(query, page), response -> renderUsers(list, response),
                error -> showError(list, error));
    }

    private void renderUsers(VBox list, AdminModels.UserPage page) {
        userPage = page.page();
        list.getChildren().clear();
        list.getChildren().add(label("Найдено пользователей: " + page.totalElements(), "result-count"));
        page.content().forEach(user -> list.getChildren().add(userRow(user)));
        list.getChildren().add(pagination(page.page(), page.totalPages(),
                () -> loadUsers(userPage - 1), () -> loadUsers(userPage + 1)));
    }

    private VBox userRow(AdminModels.UserInfo user) {
        Label name = label(user.fullName(), "registration-title");
        Label email = label(user.email(), "muted-label");
        name.setWrapText(true);
        email.setWrapText(true);
        Label registered = label("Дата регистрации: " + format(user.createdAt()), "user-registration-date");
        registered.setWrapText(true);
        VBox identity = new VBox(4, name, email, registered);
        identity.setMaxWidth(Double.MAX_VALUE);

        ToggleGroup roleGroup = new ToggleGroup();
        HBox roleOptions = new HBox(2);
        for (Role role : Role.values()) {
            ToggleButton option = new ToggleButton(role.getDisplayName());
            option.setUserData(role);
            option.setToggleGroup(roleGroup);
            option.getStyleClass().add("role-option");
            option.setSelected(role == user.role());
            roleOptions.getChildren().add(option);
        }
        roleOptions.getStyleClass().add("role-selector");
        VBox roleBlock = new VBox(6, label("Роль", "control-caption"), roleOptions);

        boolean[] accessEnabled = {user.enabled()};
        Button access = new Button();
        updateAccessButton(access, accessEnabled[0]);
        VBox accessBlock = new VBox(6, label("Доступ", "control-caption"), access);

        Button save = new Button("Сохранить");
        save.getStyleClass().add("user-save-button");
        save.setDisable(true);
        Runnable updateDirtyState = () -> {
            Role selectedRole = (Role) roleGroup.getSelectedToggle().getUserData();
            save.setDisable(selectedRole == user.role() && accessEnabled[0] == user.enabled());
        };
        roleGroup.selectedToggleProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null) oldValue.setSelected(true);
            updateDirtyState.run();
        });
        access.setOnAction(event -> {
            accessEnabled[0] = !accessEnabled[0];
            updateAccessButton(access, accessEnabled[0]);
            updateDirtyState.run();
        });
        save.setOnAction(event -> updateUser(user,
                (Role) roleGroup.getSelectedToggle().getUserData(), accessEnabled[0], save));

        Region controlsSpacer = new Region();
        HBox.setHgrow(controlsSpacer, Priority.ALWAYS);
        HBox controls = new HBox(18, roleBlock, accessBlock, controlsSpacer, save);
        controls.setAlignment(Pos.BOTTOM_LEFT);
        VBox card = new VBox(15, identity, controls);
        card.getStyleClass().add("user-card");
        return card;
    }

    private static void updateAccessButton(Button button, boolean enabled) {
        button.setText(enabled ? "Открыт" : "Закрыт");
        button.getStyleClass().removeAll("access-open", "access-closed");
        button.getStyleClass().add(enabled ? "access-open" : "access-closed");
    }

    private void updateUser(AdminModels.UserInfo user, Role role, boolean enabled, Button button) {
        button.setDisable(true);
        FxTask.runFor(button, () -> AppContext.adminApi().updateUser(user.id(),
                        new AdminModels.UpdateUserRequest(role, enabled)),
                ignored -> loadUsers(userPage), error -> {
                    button.setDisable(false);
                    alert(Alert.AlertType.ERROR, "Не удалось изменить пользователя", message(error));
                });
    }

    /** Показывает справочник площадок. */
    public void showVenues() {
        content.getChildren().clear();
        Button add = new Button("Добавить площадку");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> openVenueDialog(null));
        HBox heading = headingWithAction(titleBox("СПРАВОЧНИК", "Площадки",
                "Места проведения, доступные организаторам при составлении расписания."), add);
        VBox list = new VBox(10);
        list.setId("adminVenuesList");
        content.getChildren().addAll(heading, list);
        loadVenues();
    }

    private void loadVenues() {
        VBox list = (VBox) content.lookup("#adminVenuesList");
        if (list == null) return;
        showLoading(list);
        FxTask.run(AppContext.adminApi()::venues, venues -> renderVenues(list, venues),
                error -> showError(list, error));
    }

    private void renderVenues(VBox list, AdminModels.VenueInfo[] venues) {
        list.getChildren().clear();
        list.getChildren().add(label(venueCount(venues.length), "result-count"));
        if (venues.length == 0) {
            list.getChildren().add(emptyState("Площадок пока нет",
                    "Добавьте первую площадку, чтобы организаторы могли назначать сеансы."));
            return;
        }
        Arrays.stream(venues).forEach(venue -> {
            VBox info = new VBox(5, label(venue.name(), "venue-title"),
                    label(venue.address(), "venue-address"));
            HBox.setHgrow(info, Priority.ALWAYS);
            Label capacity = label("до " + venue.capacity() + " чел.", "venue-capacity");
            Button edit = secondary("Изменить");
            edit.setOnAction(event -> openVenueDialog(venue));
            Button delete = danger("Удалить");
            delete.setOnAction(event -> deleteVenue(venue));
            HBox actions = new HBox(8, edit, delete);
            HBox card = new HBox(18, info, capacity, actions);
            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().add("venue-card");
            list.getChildren().add(card);
        });
    }

    private void openVenueDialog(AdminModels.VenueInfo venue) {
        boolean editing = venue != null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Редактирование площадки" : "Новая площадка");
        dialog.setHeaderText(editing ? "Изменение площадки" : "Добавление площадки");
        ButtonType save = new ButtonType(editing ? "Сохранить" : "Добавить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(save, cancel);
        dialog.getDialogPane().getStylesheets().add(
                AdminSection.class.getResource("/styles/app.css").toExternalForm());
        Dialogs.markSecondary(dialog, cancel);

        TextField name = limitedField("Например, Большой концертный зал", 200);
        TextField address = limitedField("Город, улица, дом", 300);
        TextField capacity = limitedField("Количество зрителей", 6);
        capacity.getStyleClass().add("numeric-field");
        capacity.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,6}") ? change : null));
        if (editing) {
            name.setText(venue.name());
            address.setText(venue.address());
            capacity.setText(Integer.toString(venue.capacity()));
        }

        GridPane form = new GridPane();
        form.setHgap(18);
        form.setVgap(14);
        form.setPadding(new Insets(4, 0, 2, 0));
        form.add(label("Название", "form-label"), 0, 0);
        form.add(name, 1, 0);
        form.add(label("Адрес", "form-label"), 0, 1);
        form.add(address, 1, 1);
        form.add(label("Вместимость", "form-label"), 0, 2);
        form.add(capacity, 1, 2);
        GridPane.setHgrow(name, Priority.ALWAYS);
        GridPane.setHgrow(address, Priority.ALWAYS);
        GridPane.setHgrow(capacity, Priority.ALWAYS);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(650);

        dialog.getDialogPane().lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            int value = parseCapacity(capacity.getText());
            if (name.getText().isBlank() || address.getText().isBlank() || value < 1 || value > 100000) {
                event.consume();
                alert(Alert.AlertType.WARNING, "Проверьте данные",
                        "Заполните название и адрес. Вместимость должна быть от 1 до 100 000 человек.");
            }
        });
        dialog.showAndWait().filter(save::equals).ifPresent(button -> {
            var request = new AdminModels.CreateVenueRequest(name.getText().strip(), address.getText().strip(),
                    Integer.parseInt(capacity.getText()));
            FxTask.run(() -> editing ? AppContext.adminApi().updateVenue(venue.id(), request)
                            : AppContext.adminApi().createVenue(request),
                    ignored -> loadVenues(), error -> alert(Alert.AlertType.ERROR,
                            editing ? "Не удалось изменить площадку" : "Не удалось добавить площадку",
                            message(error)));
        });
    }

    private void deleteVenue(AdminModels.VenueInfo venue) {
        if (!confirmed("Удалить площадку?",
                "Площадка «" + venue.name() + "» будет удалена. Если она используется в сеансах, удаление будет запрещено.")) {
            return;
        }
        FxTask.run(() -> {
            AppContext.adminApi().deleteVenue(venue.id());
            return null;
        }, ignored -> loadVenues(), error ->
                alert(Alert.AlertType.ERROR, "Не удалось удалить площадку", message(error)));
    }

    private static TextField limitedField(String prompt, int maxLength) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setMaxWidth(Double.MAX_VALUE);
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().length() <= maxLength ? change : null));
        return field;
    }

    private static int parseCapacity(String value) {
        if (value == null || value.isBlank()) return -1;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private static String venueCount(int count) {
        int lastTwo = count % 100;
        String word = lastTwo >= 11 && lastTwo <= 14 ? "площадок"
                : count % 10 == 1 ? "площадка" : count % 10 >= 2 && count % 10 <= 4 ? "площадки" : "площадок";
        return "Доступно: " + count + " " + word;
    }

    /** Показывает справочник категорий. */
    public void showCategories() {
        content.getChildren().clear();
        Button add = new Button("Добавить категорию");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> openCategoryDialog(null));
        HBox heading = headingWithAction(titleBox("СПРАВОЧНИК", "Категории",
                "Тематики, по которым пользователи находят мероприятия в каталоге."), add);
        VBox list = new VBox(10);
        list.setId("adminCategoriesList");
        content.getChildren().addAll(heading, list);
        loadCategories();
    }

    private void loadCategories() {
        VBox list = (VBox) content.lookup("#adminCategoriesList");
        if (list == null) return;
        showLoading(list);
        FxTask.run(AppContext.adminApi()::categories, categories -> renderCategories(list, categories),
                error -> showError(list, error));
    }

    private void renderCategories(VBox list, AdminModels.CategoryInfo[] categories) {
        list.getChildren().clear();
        list.getChildren().add(label(categoryCount(categories.length), "result-count"));
        if (categories.length == 0) {
            list.getChildren().add(emptyState("Категорий пока нет",
                    "Добавьте первую категорию для классификации мероприятий."));
            return;
        }
        Arrays.stream(categories).forEach(category -> {
            String description = category.description() == null || category.description().isBlank()
                    ? "Описание не указано" : category.description();
            Label descriptionLabel = label(description, "venue-address");
            descriptionLabel.setWrapText(true);
            VBox info = new VBox(5, label(category.name(), "venue-title"), descriptionLabel);
            HBox.setHgrow(info, Priority.ALWAYS);
            Button edit = secondary("Изменить");
            edit.setOnAction(event -> openCategoryDialog(category));
            Button delete = danger("Удалить");
            delete.setOnAction(event -> deleteCategory(category));
            HBox actions = new HBox(8, edit, delete);
            HBox card = new HBox(18, info, actions);
            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().add("category-card");
            list.getChildren().add(card);
        });
    }

    private void openCategoryDialog(AdminModels.CategoryInfo category) {
        boolean editing = category != null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Редактирование категории" : "Новая категория");
        dialog.setHeaderText(editing ? "Изменение категории" : "Добавление категории");
        ButtonType save = new ButtonType(editing ? "Сохранить" : "Добавить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(save, cancel);
        dialog.getDialogPane().getStylesheets().add(
                AdminSection.class.getResource("/styles/app.css").toExternalForm());
        Dialogs.markSecondary(dialog, cancel);

        TextField name = limitedField("Например, Театр", 120);
        TextArea description = new TextArea();
        description.setPromptText("Краткое описание категории");
        description.setWrapText(true);
        description.setPrefRowCount(4);
        description.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().length() <= 500 ? change : null));
        if (editing) {
            name.setText(category.name());
            description.setText(category.description() == null ? "" : category.description());
        }

        GridPane form = new GridPane();
        form.setHgap(18);
        form.setVgap(14);
        form.setPadding(new Insets(4, 0, 2, 0));
        Label nameLabel = label("Название", "form-label");
        nameLabel.setMinWidth(90);
        Label descriptionTitle = label("Описание", "form-label");
        descriptionTitle.setMinWidth(90);
        form.add(nameLabel, 0, 0);
        form.add(name, 1, 0);
        form.add(descriptionTitle, 0, 1);
        form.add(description, 1, 1);
        GridPane.setHgrow(name, Priority.ALWAYS);
        GridPane.setHgrow(description, Priority.ALWAYS);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(650);

        dialog.getDialogPane().lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (name.getText().isBlank()) {
                event.consume();
                alert(Alert.AlertType.WARNING, "Проверьте данные", "Укажите название категории.");
            }
        });
        dialog.showAndWait().filter(save::equals).ifPresent(button -> {
            var request = new AdminModels.CreateCategoryRequest(name.getText().strip(), description.getText().strip());
            FxTask.run(() -> editing ? AppContext.adminApi().updateCategory(category.id(), request)
                            : AppContext.adminApi().createCategory(request),
                    ignored -> loadCategories(), error -> alert(Alert.AlertType.ERROR,
                            editing ? "Не удалось изменить категорию" : "Не удалось добавить категорию",
                            message(error)));
        });
    }

    private void deleteCategory(AdminModels.CategoryInfo category) {
        if (!confirmed("Удалить категорию?",
                "Категория «" + category.name() + "» будет удалена. Если она используется в мероприятиях, удаление будет запрещено.")) {
            return;
        }
        FxTask.run(() -> {
            AppContext.adminApi().deleteCategory(category.id());
            return null;
        }, ignored -> loadCategories(), error ->
                alert(Alert.AlertType.ERROR, "Не удалось удалить категорию", message(error)));
    }

    private static String categoryCount(int count) {
        int lastTwo = count % 100;
        String word = lastTwo >= 11 && lastTwo <= 14 ? "категорий"
                : count % 10 == 1 ? "категория" : count % 10 >= 2 && count % 10 <= 4 ? "категории" : "категорий";
        return "Доступно: " + count + " " + word;
    }

    /** Показывает сводную статистику. */
    public void showStatistics() {
        content.getChildren().clear();
        content.getChildren().add(titleBox("АНАЛИТИКА", "Статистика системы",
                "Сводные показатели пользователей, мероприятий и регистраций."));
        VBox body = new VBox(18);
        content.getChildren().add(body);
        showLoading(body);
        FxTask.run(AppContext.adminApi()::statistics, stats -> renderStatistics(body, stats),
                error -> showError(body, error));
    }

    private void renderStatistics(VBox body, AdminModels.AdminStatistics stats) {
        body.getChildren().clear();
        FlowPane metrics = new FlowPane(14, 14);
        metrics.getChildren().addAll(metric("Пользователи", stats.users()),
                metric("Активные пользователи", stats.enabledUsers()), metric("Мероприятия", stats.events()),
                metric("Активные регистрации", stats.activeRegistrations()));
        FlowPane groups = new FlowPane(16, 16,
                breakdown("Пользователи по ролям", stats.usersByRole(), AdminSection::roleText,
                        "Пользователей"),
                breakdown("Мероприятия по статусам", stats.eventsByStatus(), AdminSection::statusText,
                        "Мероприятий"));
        groups.setPrefWrapLength(900);
        VBox popular = new VBox(9, label("Популярные мероприятия", "section-title"));
        if (stats.popularEvents().isEmpty()) popular.getChildren().add(label("Данных пока нет", "muted-label"));
        else {
            popular.getChildren().add(StatisticsChart.of("", "Активных регистраций",
                    stats.popularEvents().stream().map(AdminModels.PopularEvent::title).toList(),
                    stats.popularEvents().stream().map(AdminModels.PopularEvent::activeRegistrations).toList()));
            stats.popularEvents().forEach(item -> popular.getChildren().add(statRow(
                    item.title(), item.activeRegistrations() + " " + registrationWord(item.activeRegistrations()))));
        }
        popular.getStyleClass().add("stat-list-card");
        Long average = stats.averageMinutesUntilSession();
        Label leadTime = label("Среднее время от записи до сеанса: "
                + (average == null ? "нет данных" : DurationText.ofMinutes(average)), "dashboard-description");
        body.getChildren().addAll(metrics, leadTime, groups, popular);
    }

    /** Показывает журнал действий. */
    public void showAudit() {
        content.getChildren().clear();
        auditPage = 0;
        auditAction = new TextField();
        auditAction.setPromptText("Код действия");
        auditAction.setTooltip(new javafx.scene.control.Tooltip("Например, EVENT_PUBLISHED"));
        auditEntity = new TextField();
        auditEntity.setPromptText("Тип записи");
        auditEntity.setTooltip(new javafx.scene.control.Tooltip("Например, EVENTS"));
        Button apply = new Button("Применить");
        apply.getStyleClass().add("primary-button");
        apply.setOnAction(event -> loadAudit(0));
        HBox filters = new HBox(10, auditAction, auditEntity, apply);
        HBox.setHgrow(auditAction, Priority.ALWAYS);
        HBox.setHgrow(auditEntity, Priority.ALWAYS);
        filters.getStyleClass().add("filter-bar");
        VBox list = new VBox(8);
        list.setId("auditList");
        content.getChildren().addAll(titleBox("КОНТРОЛЬ", "Журнал действий",
                "История важных операций с пользователями, мероприятиями и регистрациями."), filters, list);
        loadAudit(0);
    }

    private void loadAudit(int page) {
        VBox list = (VBox) content.lookup("#auditList");
        if (list == null) return;
        showLoading(list);
        String action = auditAction.getText(), entity = auditEntity.getText();
        FxTask.run(() -> AppContext.adminApi().audit(action, entity, page),
                response -> renderAudit(list, response), error -> showError(list, error));
    }

    private void renderAudit(VBox list, AdminModels.AuditPage page) {
        auditPage = page.page();
        list.getChildren().clear();
        list.getChildren().add(label("Записей: " + page.totalElements(), "result-count"));
        if (page.content().isEmpty()) list.getChildren().add(emptyState("Записи не найдены", "Измените параметры фильтра."));
        page.content().forEach(entry -> {
            Label action = label(entry.action(), "audit-action");
            Label meta = label(entry.entityType() + " #" + entry.entityId() + " • " + format(entry.createdAt()),
                    "muted-label");
            Label user = label(entry.relatedUserEmail() == null ? "Системное действие" : entry.relatedUserEmail(),
                    "session-date");
            Label details = label(entry.details() == null ? "" : entry.details(), "audit-details");
            details.setWrapText(true);
            VBox row = new VBox(5, action, meta, user, details);
            row.getStyleClass().add("audit-card");
            list.getChildren().add(row);
        });
        list.getChildren().add(pagination(page.page(), page.totalPages(),
                () -> loadAudit(auditPage - 1), () -> loadAudit(auditPage + 1)));
    }

    private static VBox metric(String title, long value) {
        Label titleLabel = label(title, "metric-label");
        titleLabel.setWrapText(true);
        titleLabel.setPrefWidth(155);
        VBox card = new VBox(6, label(Long.toString(value), "metric-value"), titleLabel);
        card.getStyleClass().add("metric-card");
        card.setPrefWidth(190);
        return card;
    }

    /** Карточка распределения: заголовок, гистограмма и точные значения под ней. */
    private static VBox breakdown(
            String title, Map<String, Long> values, Function<String, String> nameMapper, String valueAxisTitle
    ) {
        VBox card = new VBox(9, label(title, "registration-title"));
        if (values.isEmpty()) {
            card.getChildren().add(label("Данных пока нет", "muted-label"));
        } else {
            card.getChildren().add(StatisticsChart.of("", valueAxisTitle, values, nameMapper));
            values.forEach((name, count) -> card.getChildren().add(
                    statRow(nameMapper.apply(name), Long.toString(count))));
        }
        card.getStyleClass().add("stat-list-card");
        card.setPrefWidth(430);
        return card;
    }

    private static HBox statRow(String name, String value) {
        Label nameLabel = label(name, "stat-row-name");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(12, nameLabel, spacer, label(value, "stat-row-value"));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("stat-list-row");
        return row;
    }

    private static String roleText(String role) {
        try {
            return Role.valueOf(role).getDisplayName();
        } catch (IllegalArgumentException exception) {
            return role;
        }
    }

    private static String statusText(String status) {
        return switch (status) {
            case "DRAFT" -> "Черновики";
            case "SUBMITTED" -> "На модерации";
            case "REJECTED" -> "Возвращены";
            case "PUBLISHED" -> "Опубликованы";
            case "CANCELLED" -> "Отменены";
            case "COMPLETED" -> "Завершены";
            default -> status;
        };
    }

    private static String registrationWord(long count) {
        long lastTwo = count % 100;
        if (lastTwo >= 11 && lastTwo <= 14) return "регистраций";
        return switch ((int) (count % 10)) {
            case 1 -> "регистрация";
            case 2, 3, 4 -> "регистрации";
            default -> "регистраций";
        };
    }

    private static HBox pagination(int page, int totalPages, Runnable previousAction, Runnable nextAction) {
        Button previous = secondary("← Назад");
        previous.setDisable(page <= 0);
        previous.setOnAction(event -> previousAction.run());
        Button next = secondary("Вперёд →");
        next.setDisable(page + 1 >= totalPages);
        next.setOnAction(event -> nextAction.run());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox box = new HBox(10, previous, spacer,
                label(totalPages == 0 ? "Страница 0 из 0" : "Страница " + (page + 1) + " из " + totalPages,
                        "page-label"), next);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private static VBox titleBox(String eyebrow, String title, String description) {
        Label text = label(description, "dashboard-description");
        text.setWrapText(true);
        return new VBox(8, label(eyebrow, "eyebrow"), label(title, "dashboard-title"), text);
    }

    private static HBox headingWithAction(VBox title, Button action) {
        title.setMinWidth(0);
        HBox.setHgrow(title, Priority.ALWAYS);
        action.setMinWidth(Region.USE_PREF_SIZE);
        HBox heading = new HBox(16, title, action);
        heading.setAlignment(Pos.BOTTOM_LEFT);
        return heading;
    }

    private static Button secondary(String text) {
        Button button = new Button(text); button.getStyleClass().add("secondary-button"); return button;
    }

    private static Button danger(String text) {
        Button button = new Button(text); button.getStyleClass().add("danger-button"); return button;
    }

    private static VBox showLoading(VBox box) {
        box.getChildren().clear();
        ProgressIndicator progress = new ProgressIndicator(); progress.setPrefSize(42, 42);
        VBox loading = new VBox(12, progress, label("Загрузка данных…", "muted-label"));
        loading.setAlignment(Pos.CENTER); loading.setMinHeight(170); box.getChildren().add(loading);
        return loading;
    }

    private static void showError(VBox box, Throwable error) {
        box.getChildren().clear();
        VBox state = emptyState("Не удалось загрузить данные", message(error));
        state.getStyleClass().add("error-state"); box.getChildren().add(state);
    }

    private static VBox emptyState(String title, String text) {
        VBox state = new VBox(9, label(title, "empty-title"), label(text, "muted-label"));
        state.getStyleClass().add("empty-state"); return state;
    }

    private static Label label(String text, String style) {
        Label label = new Label(text == null ? "" : text); label.getStyleClass().add(style); return label;
    }

    private static String message(Throwable error) {
        return error instanceof ApiException api ? api.getMessage() : "Произошла непредвиденная ошибка.";
    }

    private static void alert(Alert.AlertType type, String title, String text) {
        Dialogs.notice(type, title, text);
    }

    private static boolean confirmed(String header, String text) {
        return Dialogs.confirm("Подтверждение", header, text);
    }

    private static String format(OffsetDateTime value) {
        return value == null ? "—" : value.atZoneSameInstant(ZoneId.systemDefault()).format(DATE_TIME);
    }

    private static String localTime(OffsetDateTime value) {
        return value.atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"));
    }
}
