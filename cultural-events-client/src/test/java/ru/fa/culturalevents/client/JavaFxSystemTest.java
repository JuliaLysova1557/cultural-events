package ru.fa.culturalevents.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.DatePicker;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import ru.fa.culturalevents.client.auth.AuthResponse;
import ru.fa.culturalevents.client.navigation.ViewNavigator;
import ru.fa.culturalevents.client.organizer.OrganizerModels;
import ru.fa.culturalevents.client.settings.UserPreferences;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** On-demand UI test against the separate QA backend and its generated accounts. */
class JavaFxSystemTest {

    private static final String PASSWORD = "CourseQa2026";
    private final String snapshotDirectory = System.getProperty("qa.visual.dir");
    private final List<String> findings = new ArrayList<>();
    private Stage stage;
    private int checks;
    private int captures;

    /** Каждый прогон начинается с настроек по умолчанию, иначе фильтры переносятся между запусками. */
    @BeforeEach
    void resetSavedSettings() {
        UserPreferences.clear();
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "CULTURAL_EVENTS_API_URL", matches = "http://127[.]0[.]0[.]1:18081")
    void opensRealViewsAndDialogsAndChecksLayout() throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> {
                stage = new Stage();
                ViewNavigator.initialize(stage);
                ViewNavigator.showLogin();
                return null;
            });
            screen("Вход", () -> visibleText("С возвращением"));
            passwordField("#passwordField");
            openDialog("Забыли пароль?", "Восстановление пароля", "Отправить заявку", true);
            click("Создать");
            screen("Регистрация", () -> visibleText("Новый аккаунт"));
            passwordField("#passwordField");
            passwordField("#repeatPasswordField");
            click("Создать аккаунт");
            check(await(() -> visibleText("Заполните все поля")), "Валидация пустой регистрации");
            fx(() -> { snapshot(stage.getScene().getRoot(), "Регистрация — ошибка ввода"); return null; });
            click("Уже есть аккаунт — войти");
            check(await(() -> visibleText("С возвращением")), "Регистрация → вход");

            role("second");
            screen("Каталог", () -> visibleText("QA Culture Published"));
            checkDates();
            click("Подробнее");
            screen("Карточка мероприятия", () -> visibleText("← Вернуться в каталог"));
            check(await(() -> visibleText("Вы зарегистрированы")), "Карточка показывает действующую регистрацию");
            click("Мои регистрации");
            screen("Мои регистрации", () -> visibleText("QA Culture Published"));
            openDialog("Отменить регистрацию", "Отмена регистрации", "Подтвердить", false);
            click("Каталог мероприятий");
            check(await(() -> visibleText("QA Culture Published")), "Возврат в каталог после регистраций");
            checkFastNavigation("Подробнее", "Мои регистрации", "Мои регистрации");
            logout();
            if (snapshotDirectory != null) captureVisitorVariants();

            role("organizer");
            screen("Мои мероприятия", () -> visibleText("QA Culture Published"));
            openDialog("+ Создать мероприятие", "Новое мероприятие", "Сохранить", false);
            if (snapshotDirectory != null) captureValidation("+ Создать мероприятие", "Сохранить", "Проверьте форму");
            check(await(() -> visibleText("QA Culture Published")), "Отмена создания возвращает список");
            clickInCard("QA Culture Published", "Открыть");
            screen("Карточка организатора", () -> visibleText("← К списку мероприятий"));
            check(fx(() -> button(stage.getScene().getRoot(), "Редактировать").isDisabled()),
                    "Опубликованное мероприятие нельзя редактировать");
            click("Статистика");
            screen("Статистика организатора", () -> visibleText("Мероприятия по статусам"));
            click("Мои мероприятия");
            check(await(() -> visibleText("QA Culture Published")), "Возврат к мероприятиям из статистики");
            checkFastNavigation("Открыть", "Статистика", "Статистика организатора");
            String draftTitle = "QA UI Draft " + System.nanoTime();
            prepareEditableEvent(draftTitle);
            click("Мои мероприятия");
            check(await(() -> visibleText(draftTitle)), "Новый черновик показан в списке");
            clickInCard(draftTitle, "Открыть");
            screen("Черновик организатора", () -> visibleText("← К списку мероприятий"));
            openDialog("Редактировать", "Редактирование мероприятия", "Сохранить", false);
            openDialog("+ Добавить сеанс", "Новый сеанс", "Сохранить", false);
            if (snapshotDirectory != null) captureValidation("+ Добавить сеанс", "Сохранить", "Проверьте сеанс");
            openDialog("Изменить", "Редактирование сеанса", "Сохранить", false);
            openDialog("Отправить на модерацию", "Подтверждение", "Подтвердить", false);
            if (snapshotDirectory != null) {
                openDialog("Удалить", "Подтверждение", "Подтвердить", false);
                openDialogAt("Удалить", 1, "Подтверждение", "Подтвердить", false);
            }
            logout();

            role("admin");
            if (snapshotDirectory != null) {
                AppContext.authApi().register("municipal.events.coordinator." + System.nanoTime() + "@qa.example.test",
                        PASSWORD, "Александра Александровна Воронцова");
            }
            screen("Очередь модерации", () -> visibleText("Очередь пуста"));
            click("Пользователи");
            screen("Пользователи", () -> visibleText("QA second"));
            fx(() -> {
                find(stage.getScene().getRoot(), TextField.class).getFirst().setText("second");
                return null;
            });
            check(await(() -> visibleText("Найдено пользователей: 1") && visibleText("QA second")),
                    "Автопоиск пользователей после паузы");
            click("Запросы на сброс пароля");
            screen("Запросы на сброс пароля", () -> visibleText("Заявок пока нет"));
            click("← К пользователям");
            check(await(() -> visibleText("QA admin")), "Возврат из очереди в список пользователей");
            click("Площадки");
            screen("Площадки", () -> visibleText("QA Hall"));
            openDialog("Добавить площадку", "Новая площадка", "Добавить", false);
            if (snapshotDirectory != null) captureValidation("Добавить площадку", "Добавить", "Проверьте данные");
            openDialog("Изменить", "Редактирование площадки", "Сохранить", false);
            openDialog("Удалить", "Подтверждение", "Подтвердить", false);
            click("Категории");
            screen("Категории", () -> visibleText("QA Category"));
            openDialog("Добавить категорию", "Новая категория", "Добавить", false);
            if (snapshotDirectory != null) captureValidation("Добавить категорию", "Добавить", "Проверьте данные");
            openDialog("Изменить", "Редактирование категории", "Сохранить", false);
            openDialog("Удалить", "Подтверждение", "Подтвердить", false);
            click("Статистика");
            screen("Статистика администратора", () -> visibleText("Пользователи по ролям"));
            click("Журнал действий");
            screen("Журнал действий", () -> visibleText("USER_PASSWORD_RESET"));
            exerciseModerationAndReset();
            logout();
        } finally {
            System.out.println("JavaFX checks: " + checks + ", findings: " + findings.size());
            findings.forEach(item -> System.out.println("UI FINDING: " + item));
            System.out.println("Visual snapshots: " + captures);
            Platform.exit();
        }
        assertTrue(findings.isEmpty(), () -> String.join(System.lineSeparator(), findings));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "CULTURAL_EVENTS_API_URL", matches = "http://127[.]0[.]0[.]1:8081")
    void capturesCourseworkScreens() throws Exception {
        if (snapshotDirectory == null) return;
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> {
                stage = new Stage();
                ViewNavigator.initialize(stage);
                ViewNavigator.showLogin();
                return null;
            });
            courseworkShot("login", "С возвращением");
            openDialog("Забыли пароль?", "Восстановление пароля", "Отправить заявку", false);
            demoRole("user");
            courseworkShot("catalog", "Фестиваль городских историй");
            click("Таблица");
            courseworkShot("table", "Карточки");
            click("Подробнее");
            courseworkShot("event", "Доступные сеансы");
            click("Мои регистрации");
            courseworkShot("registrations", "Фестиваль городских историй");
            click("Об авторе");
            courseworkShot("author", "Электронная почта: ljn1557@mail.ru");
            logout();
            demoRole("organizer");
            courseworkShot("organizer", "Фестиваль городских историй");
            clickInCard("Мастер-класс по сценической речи", "Открыть");
            courseworkShot("draft", "Мастер-класс по сценической речи");
            openDialog("+ Добавить сеанс", "Новый сеанс", "Сохранить", false);
            logout();
            demoRole("admin");
            courseworkShot("moderation", "Очередь модерации");
            click("Пользователи");
            fx(() -> {
                find(stage.getScene().getRoot(), TextField.class).getFirst().setText("demo.");
                return null;
            });
            courseworkShot("users", "Найдено пользователей: 3");
            click("Запросы на сброс пароля");
            courseworkShot("reset-queue", "Заявок пока нет");
            click("Площадки");
            courseworkShot("venues", "Большой зал");
            click("Категории");
            courseworkShot("categories", "Лекция");
            click("Статистика");
            courseworkShot("statistics", "Пользователи по ролям");
            click("Журнал действий");
            org.junit.jupiter.api.Assertions.assertTrue(await(() -> !find(stage.getScene().getRoot(),
                    javafx.scene.control.ProgressIndicator.class).stream().anyMatch(Node::isVisible)));
            courseworkShot("audit", "Журнал действий");
        } finally {
            Platform.exit();
        }
    }

    private void demoRole(String role) throws Exception {
        var response = AppContext.authApi().login("demo." + role + "@cultural.local", "Demo2026");
        fx(() -> {
            AppContext.session().open(response);
            ViewNavigator.showDashboard();
            return null;
        });
    }

    private void courseworkShot(String name, String readyText) throws Exception {
        org.junit.jupiter.api.Assertions.assertTrue(await(() -> visibleText(readyText)), readyText);
        fx(() -> {
            var root = stage.getScene().getRoot();
            root.applyCss();
            root.layout();
            snapshot(root, name);
            return null;
        });
    }

    private void passwordField(String selector) throws Exception {
        fx(() -> {
            Parent field = (Parent) stage.getScene().getRoot().lookup(selector);
            PasswordField masked = find(field, PasswordField.class).getFirst();
            TextField plain = find(field, TextField.class).stream()
                    .filter(input -> input != masked).findFirst().orElseThrow();
            ToggleButton eye = find(field, ToggleButton.class).getFirst();
            check(masked.isVisible() && !plain.isVisible(), selector + " скрыт по умолчанию");
            masked.setText("UiCheck2026");
            masked.requestFocus();
            masked.selectRange(2, 5);
            eye.fire();
            check(plain.isVisible() && !masked.isVisible() && plain.getText().equals("UiCheck2026"),
                    selector + " показывает введённый пароль");
            check(plain.getAnchor() == 2 && plain.getCaretPosition() == 5,
                    selector + " после раскрытия выделение " + plain.getAnchor() + "–" + plain.getCaretPosition()
                            + " вместо 2–5");
            snapshot(stage.getScene().getRoot(), "Пароль показан — " + stage.getTitle() + " " + selector);
            plain.appendText("x");
            plain.selectRange(7, 4);
            eye.fireEvent(new MouseEvent(MouseEvent.MOUSE_PRESSED, 0, 0, 0, 0,
                    MouseButton.PRIMARY, 1, false, false, false, false,
                    true, false, false, false, false, true, null));
            eye.requestFocus();
            eye.fire();
            check(masked.isVisible() && !plain.isVisible() && masked.getText().equals("UiCheck2026x"),
                    selector + " повторно скрывается и сохраняет редактирование");
            check(masked.getAnchor() == 7 && masked.getCaretPosition() == 4,
                    selector + " сохраняет обратное выделение при щелчке по кнопке");
            masked.clear();
            return null;
        });
    }

    private void checkDates() throws Exception {
        fx(() -> {
            List<DatePicker> dates = find(stage.getScene().getRoot(), DatePicker.class);
            check(dates.size() == 2, "В каталоге два поля периода");
            DatePicker from = dates.getFirst();
            from.getEditor().replaceText(0, 0, "17112026");
            check(from.getEditor().getText().equals("17.11.2026"), "Восемь цифр превращаются в дату с точками");
            from.getEditor().appendText("99");
            check(from.getEditor().getText().equals("17.11.2026"), "Маска отклоняет символы сверх лимита");
            from.setValue(LocalDate.of(2026, 11, 17));
            check(from.getEditor().getText().equals("17.11.2026"), "Дата из календаря помещается в формат");
            if (snapshotDirectory != null) {
                snapshot(stage.getScene().getRoot(), "Каталог — заполненная дата");
                from.show();
                Window.getWindows().stream().filter(window -> window != stage && window.isShowing())
                        .filter(window -> !(window.getScene().getRoot() instanceof DialogPane))
                        .findFirst().ifPresent(window -> snapshot(window.getScene().getRoot(), "Календарь"));
                from.hide();
            }
            from.setValue(null);
            return null;
        });
    }

    private void role(String account) throws Exception {
        AuthResponse signedIn = AppContext.authApi().login(account + "@qa.example.test", PASSWORD);
        fx(() -> {
            AppContext.session().open(signedIn);
            ViewNavigator.showDashboard();
            return null;
        });
    }

    private long prepareEditableEvent(String title) {
        long category = Arrays.stream(AppContext.catalogApi().categories())
                .filter(item -> item.name().equals("QA Category")).findFirst().orElseThrow().id();
        long venue = Arrays.stream(AppContext.organizerApi().venues())
                .filter(item -> item.name().equals("QA Hall")).findFirst().orElseThrow().id();
        var draft = AppContext.organizerApi().create(new OrganizerModels.EventRequest(
                title, "Тест форм редактирования", category, 0));
        OffsetDateTime start = OffsetDateTime.now().plusWeeks(1);
        AppContext.organizerApi().createSession(draft.id(),
                new OrganizerModels.SessionRequest(venue, start, start.plusHours(1), 1));
        return draft.id();
    }

    private void exerciseModerationAndReset() throws Exception {
        var adminSession = AppContext.session().current().orElseThrow();
        AppContext.session().open(AppContext.authApi().login("organizer@qa.example.test", PASSWORD));
        String title = "QA UI Moderation " + System.nanoTime();
        long event = prepareEditableEvent(title);
        AppContext.organizerApi().submit(event);
        AppContext.session().open(adminSession);

        click("Модерация");
        screen("Заполненная очередь модерации", () -> visibleText(title));
        checkFastNavigation("Проверить", "Статистика", "Статистика системы");
        click("Модерация");
        check(await(() -> visibleText(title)), "Возврат в очередь модерации");
        clickInCard(title, "Проверить");
        screen("Карточка модерации", () -> visibleText("Одобрить и опубликовать"));
        openDialog("Вернуть на доработку", "Возврат на доработку", "Вернуть", false);
        if (snapshotDirectory != null) captureValidation("Вернуть на доработку", "Вернуть", "Проверьте комментарий");
        openDialog("Одобрить и опубликовать", "Подтверждение", "Подтвердить", false);
        AppContext.adminApi().reject(event, "Завершение теста");

        String email = "ui-reset-" + System.nanoTime() + "@qa.example.test";
        AppContext.authApi().register(email, PASSWORD, "QA Reset Account");
        AppContext.authApi().requestPasswordReset(email);
        click("Пользователи");
        click("Запросы на сброс пароля");
        check(await(() -> visibleText(email)), "Новая заявка видна администратору");
        if (snapshotDirectory != null) screen("Список заявок на сброс пароля", () -> visibleText(email));
        Platform.runLater(() -> button(stage.getScene().getRoot(), "Сбросить пароль").fire());
        check(await(() -> dialog() != null && hasButton(dialog(), "Подтвердить")), "Сброс требует подтверждения");
        fx(() -> {
            if (dialog() != null) {
                snapshot(dialog(), "Подтверждение сброса пароля");
                button(dialog(), "Подтвердить").fire();
            }
            return null;
        });
        if (await(() -> dialog() != null && hasButton(dialog(), "Скопировать"))) {
            fx(() -> {
                DialogPane pane = dialog();
                checkDialogButtons(pane, "Диалог нового пароля");
                TextField field = find(pane, TextField.class).getFirst();
                check(!field.isEditable() && field.getText().length() >= 20,
                        "Новый пароль показан в поле только для чтения");
                if (Boolean.getBoolean("qa.clipboard")) checkPasswordClipboard(pane, field.getText());
                button(pane, "Закрыть").fire();
                return null;
            });
        } else {
            check(false, "Диалог нового пароля с кнопкой копирования открывается");
        }
        check(await(() -> visibleText("Заявок пока нет")), "Обработанная заявка исчезает из очереди");
    }

    private void checkPasswordClipboard(DialogPane pane, String password) {
        Clipboard clipboard = Clipboard.getSystemClipboard();
        ClipboardContent previous = new ClipboardContent();
        clipboard.getContentTypes().forEach(type -> {
            Object value = clipboard.getContent(type);
            if (value != null) previous.put(type, value);
        });
        try {
            button(pane, "Скопировать").fire();
            TextField destination = new TextField();
            destination.paste();
            check(password.equals(clipboard.getString()) && password.equals(destination.getText()),
                    "Новый пароль целиком копируется и вставляется из системного буфера");
            check(find(pane, Label.class).stream()
                            .anyMatch(label -> "Скопировано в буфер обмена".equals(label.getText())),
                    "Диалог подтверждает копирование");
            System.out.println("System clipboard: copy and paste checked");
        } finally {
            if (password.equals(clipboard.getString())) {
                if (previous.isEmpty()) clipboard.clear();
                else check(clipboard.setContent(previous), "Прежнее содержимое буфера обмена восстановлено");
            }
        }
    }

    private void clickInCard(String cardText, String action) throws Exception {
        fx(() -> {
            Parent root = stage.getScene().getRoot();
            Label title = find(root, Label.class).stream().filter(label -> cardText.equals(label.getText()))
                    .findFirst().orElseThrow();
            for (Parent candidate = title.getParent(); candidate != null; candidate = candidate.getParent()) {
                if (hasButton(candidate, action)) {
                    button(candidate, action).fire();
                    return null;
                }
            }
            throw new AssertionError("Нет кнопки " + action + " в карточке " + cardText);
        });
    }

    private void checkFastNavigation(String detail, String destination, String header) throws Exception {
        fx(() -> {
            Parent root = stage.getScene().getRoot();
            button(root, detail).fire();
            button(root, destination).fire();
            return null;
        });
        // Let the detail request and the second tab request both complete.
        Thread.sleep(650);
        check(fx(() -> find(stage.getScene().getRoot(), Label.class).stream()
                        .anyMatch(label -> header.equals(label.getText()))),
                header + " остаётся открыт после быстрого перехода с карточки");
    }

    private void logout() throws Exception {
        click("Выйти");
        check(await(() -> visibleText("С возвращением") && AppContext.session().current().isEmpty()),
                "Выход очищает сессию и возвращает на вход");
    }

    private void captureVisitorVariants() throws Exception {
        AuthResponse visitor = AppContext.authApi().register(
                "ui-visit-" + System.nanoTime() + "@qa.example.test", PASSWORD, "QA Visitor");
        AppContext.session().open(AppContext.authApi().login("second@qa.example.test", PASSWORD));
        AppContext.registrationApi().cancel(AppContext.registrationApi().mine()[0].id());
        fx(() -> {
            AppContext.session().open(visitor);
            ViewNavigator.showDashboard();
            return null;
        });
        click("Мои регистрации");
        screen("Пустой список регистраций", () -> visibleText("Регистраций пока нет"));
        click("Каталог мероприятий");
        check(await(() -> visibleText("QA Culture Published")), "Каталог готов к визуальной проверке");
        fx(() -> {
            find(stage.getScene().getRoot(), TextField.class).getFirst().setText("Без совпадений QA");
            return null;
        });
        click("Найти");
        screen("Нет результатов поиска", () -> visibleText("Мероприятия не найдены"));
        click("Сбросить");
        check(await(() -> visibleText("QA Culture Published")), "Результаты восстановлены");
        fx(() -> {
            List<DatePicker> dates = find(stage.getScene().getRoot(), DatePicker.class);
            dates.getFirst().setValue(LocalDate.of(2026, 11, 18));
            dates.getLast().setValue(LocalDate.of(2026, 11, 17));
            return null;
        });
        openDialog("Найти", "Некорректный период", "Понятно", false);
        click("Сбросить");
        click("Подробнее");
        check(await(() -> hasButton(stage.getScene().getRoot(), "Зарегистрироваться")),
                "Карточка с доступным сеансом");
        openDialog("Зарегистрироваться", "Подтверждение регистрации", "Подтвердить", false);
        Platform.runLater(() -> button(stage.getScene().getRoot(), "Зарегистрироваться").fire());
        if (await(() -> dialog() != null && hasButton(dialog(), "Подтвердить"))) {
            fx(() -> { button(dialog(), "Подтвердить").fire(); return null; });
            if (await(() -> dialog() != null && ((Stage) dialog().getScene().getWindow())
                    .getTitle().equals("Регистрация выполнена"))) {
                fx(() -> {
                    DialogPane notice = dialog();
                    snapshot(notice, "Регистрация выполнена");
                    ((Stage) notice.getScene().getWindow()).close();
                    return null;
                });
            }
        }
        logout();
    }

    private void screen(String title, Callable<Boolean> rendered) throws Exception {
        if (!await(rendered)) {
            check(false, title + " загружен");
            return;
        }
        check(true, title + " загружен");
        fx(() -> { snapshot(stage.getScene().getRoot(), title + " — обычное окно"); return null; });
        double[] standard = fx(() -> new double[] {stage.getWidth(), stage.getHeight(),
                stage.getScene().getWidth(), stage.getScene().getHeight()});
        fx(() -> { stage.setWidth(stage.getMinWidth()); stage.setHeight(stage.getMinHeight()); return null; });
        check(await(() -> stage.getScene().getWidth() <= stage.getMinWidth() + 2
                        && stage.getScene().getHeight() <= stage.getMinHeight() + 2),
                title + " допускает минимальный размер сцены");
        fx(() -> {
            Parent root = stage.getScene().getRoot();
            root.applyCss();
            root.layout();
            snapshot(root, title + " — минимальное окно");
            List<String> clipped = find(root, Labeled.class).stream()
                    .filter(label -> label.isVisible() && isImportantCaption(label))
                    .filter(label -> label.lookup(".text") instanceof Text caption
                            && !caption.getText().equals(label.getText()))
                    .map(Labeled::getText).toList();
            check(clipped.isEmpty(), title + " — обрезанные подписи: " + clipped);
            List<ScrollPane> scrolling = find(root, ScrollPane.class);
            if (!scrolling.isEmpty()) {
                ScrollPane scroll = scrolling.getFirst();
                check(scroll.getContent().getBoundsInLocal().getWidth() <= scroll.getViewportBounds().getWidth() + 2,
                        title + " помещается по ширине без скрытой горизонтальной прокрутки");
            }
            double sceneWidth = stage.getScene().getWidth();
            double sceneHeight = stage.getScene().getHeight();
            List<String> outside = new ArrayList<>();
            for (ButtonBase button : find(root, ButtonBase.class)) {
                if (button.getText() == null || button.getText().isBlank() || !button.isVisible()) continue;
                Bounds bounds = button.localToScene(button.getLayoutBounds());
                if (bounds.getMaxX() > sceneWidth + 2 || bounds.getMinX() < -2
                        || (scrolling.isEmpty() && bounds.getMaxY() > sceneHeight + 2)) {
                    outside.add(button.getText());
                }
            }
            check(outside.isEmpty(), title + " — кнопки за границей окна: " + outside);
            stage.setWidth(standard[0]);
            stage.setHeight(standard[1]);
            return null;
        });
        check(await(() -> Math.abs(stage.getScene().getWidth() - standard[2]) <= 2
                        && Math.abs(stage.getScene().getHeight() - standard[3]) <= 2),
                title + " восстанавливает обычный размер");
    }

    private void openDialog(String trigger, String title, String action, boolean sendInvalid) throws Exception {
        openDialogAt(trigger, 0, title, action, sendInvalid);
    }

    private void captureValidation(String trigger, String action, String title) throws Exception {
        Platform.runLater(() -> button(stage.getScene().getRoot(), trigger).fire());
        if (!await(() -> dialog() != null && hasButton(dialog(), action))) return;
        Platform.runLater(() -> button(dialog(), action).fire());
        if (await(() -> dialog() != null && ((Stage) dialog().getScene().getWindow()).getTitle().equals(title))) {
            fx(() -> {
                DialogPane warning = dialog();
                snapshot(warning, title + " — " + trigger);
                ((Stage) warning.getScene().getWindow()).close();
                return null;
            });
        }
        fx(() -> {
            if (dialog() != null) ((Stage) dialog().getScene().getWindow()).close();
            return null;
        });
    }

    private void openDialogAt(String trigger, int index, String title, String action, boolean sendInvalid) throws Exception {
        if (!await(() -> hasButton(stage.getScene().getRoot(), trigger))) {
            check(false, title + " — не найдена кнопка " + trigger);
            return;
        }
        Platform.runLater(() -> find(stage.getScene().getRoot(), Button.class).stream()
                .filter(item -> trigger.equals(item.getText())).skip(index).findFirst().orElseThrow().fire());
        if (!await(() -> dialog() != null)) {
            check(false, title + " открывается");
            return;
        }
        fx(() -> {
            DialogPane pane = dialog();
            check(title.equals(((Stage) pane.getScene().getWindow()).getTitle()),
                    title + " открывается (заголовок: " + ((Stage) pane.getScene().getWindow()).getTitle() + ")");
            checkDialogButtons(pane, title + " — " + trigger + " " + index);
            check(hasButton(pane, action), title + " — доступна кнопка " + action);
            if (sendInvalid) find(pane, TextField.class).getFirst().setText("не адрес");
            return null;
        });
        if (sendInvalid) {
            Platform.runLater(() -> button(dialog(), action).fire());
            check(await(() -> dialog() != null && find(dialog(), Label.class).stream()
                    .anyMatch(label -> label.getText().contains("запрос отправлен администратору"))),
                    "Восстановление с неверным форматом показывает нейтральный ответ");
            fx(() -> { if (dialog() != null) checkDialogButtons(dialog(), "Подтверждение восстановления"); return null; });
        }
        fx(() -> {
            DialogPane pane = dialog();
            if (pane != null) {
                ((Stage) pane.getScene().getWindow()).close();
            }
            return null;
        });
    }

    private void checkDialogButtons(DialogPane pane, String title) {
        pane.applyCss();
        pane.layout();
        snapshot(pane, title);
        List<Button> buttons = find(pane, Button.class).stream().filter(button -> button.getText() != null
                && !button.getText().isBlank()).toList();
        check(!buttons.isEmpty() && buttons.stream().allMatch(button -> {
            Bounds bounds = button.localToScene(button.getLayoutBounds());
            return bounds.getMaxY() <= pane.getScene().getHeight() + 1
                    && bounds.getMaxX() <= pane.getScene().getWidth() + 1;
        }), title + " — кнопки полностью видимы");
    }

    private static boolean isImportantCaption(Labeled label) {
        return label.getText() != null && !label.getText().isBlank() && (label instanceof ButtonBase
                || label.getStyleClass().contains("form-title")
                || label.getStyleClass().contains("field-hint")
                || label.getStyleClass().contains("user-registration-date"));
    }

    private void snapshot(Node node, String title) {
        if (snapshotDirectory == null) return;
        WritableImage image = node == node.getScene().getRoot()
                ? node.getScene().snapshot(null) : node.snapshot(new SnapshotParameters(), null);
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        // BMP preserves all rendered pixels without adding Java desktop modules to the test.
        int imageBytes = pixels.length * Integer.BYTES;
        ByteBuffer file = ByteBuffer.allocate(54 + imageBytes).order(ByteOrder.LITTLE_ENDIAN);
        file.put((byte) 'B').put((byte) 'M').putInt(file.capacity()).putInt(0).putInt(54);
        file.putInt(40).putInt(width).putInt(-height).putShort((short) 1).putShort((short) 32);
        file.putInt(0).putInt(imageBytes).putInt(0).putInt(0).putInt(0).putInt(0);
        for (int pixel : pixels) file.putInt(pixel);
        try {
            Path directory = Files.createDirectories(Path.of(snapshotDirectory));
            String name = "%02d — %s.bmp".formatted(++captures, title.replaceAll("[^\\p{L}\\p{N} —-]", "_"));
            Files.write(directory.resolve(name), file.array());
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сохранить снимок " + title, exception);
        }
    }

    private DialogPane dialog() {
        return Window.getWindows().stream().filter(window -> window != stage && window.isShowing())
                .filter(window -> window.getScene().getRoot() instanceof DialogPane)
                .map(window -> (DialogPane) window.getScene().getRoot()).reduce((first, last) -> last).orElse(null);
    }

    private void click(String text) throws Exception {
        if (!await(() -> hasButton(stage.getScene().getRoot(), text))) {
            throw new AssertionError("Кнопка не найдена: " + text);
        }
        fx(() -> { button(stage.getScene().getRoot(), text).fire(); return null; });
    }

    private boolean visibleText(String text) {
        Parent root = stage.getScene().getRoot();
        return find(root, Label.class).stream().anyMatch(label -> label.getText().equals(text))
                || hasButton(root, text);
    }

    private static Button button(Parent root, String text) {
        return find(root, Button.class).stream().filter(candidate -> text.equals(candidate.getText()))
                .findFirst().orElseThrow(() -> new AssertionError("Кнопка не найдена: " + text));
    }

    private static boolean hasButton(Parent root, String text) {
        return find(root, Button.class).stream().anyMatch(button -> text.equals(button.getText()));
    }

    private static <T> List<T> find(Node node, Class<T> type) {
        List<T> matches = new ArrayList<>();
        walk(node, type, matches);
        return matches;
    }

    private static <T> void walk(Node node, Class<T> type, List<T> matches) {
        if (type.isInstance(node)) matches.add(type.cast(node));
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) walk(child, type, matches);
        }
    }

    private void check(boolean condition, String description) {
        checks++;
        if (!condition) findings.add(description);
    }

    private static boolean await(Callable<Boolean> predicate) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        do {
            if (fx(predicate)) return true;
            Thread.sleep(50);
        } while (System.nanoTime() < deadline);
        return false;
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(8, TimeUnit.SECONDS);
    }
}
