package ru.fa.culturalevents.client.settings;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.Properties;

/**
 * Параметры приложения, которые сохраняются между запусками: размеры и положение
 * главного окна, а также последние значения фильтров каталога.
 *
 * <p>Значения хранятся в текстовом файле {@code client.properties} в каталоге
 * {@code .cultural-events} домашней папки пользователя; путь можно переопределить
 * системным свойством {@value #FILE_PROPERTY}. Файл читается один раз при первом
 * обращении и перезаписывается после каждого изменения, поэтому при следующем
 * запуске приложение восстанавливает прежнее состояние автоматически.
 *
 * <p>Ошибки чтения и записи не прерывают работу программы: при недоступном файле
 * используются значения по умолчанию.
 */
public final class UserPreferences {

    /** Системное свойство для подмены файла настроек в тестах и при демонстрации. */
    public static final String FILE_PROPERTY = "cultural.events.settings";

    private static final Path FILE = resolveFile();
    private static final String COMMENT = "Параметры клиента информационно-справочной системы культурных мероприятий";

    private static final String WINDOW_WIDTH = "window.width";
    private static final String WINDOW_HEIGHT = "window.height";
    private static final String WINDOW_X = "window.x";
    private static final String WINDOW_Y = "window.y";
    private static final String WINDOW_MAXIMIZED = "window.maximized";
    private static final String CATALOG_QUERY = "catalog.query";
    private static final String CATALOG_CATEGORY = "catalog.categoryId";
    private static final String CATALOG_FROM = "catalog.from";
    private static final String CATALOG_TO = "catalog.to";
    private static final String CATALOG_ORDER = "catalog.order";
    private static final String CATALOG_TABLE = "catalog.tableView";

    private static final Properties VALUES = load();

    private UserPreferences() {
    }

    private static Path resolveFile() {
        String override = System.getProperty(FILE_PROPERTY);
        if (override != null && !override.isBlank()) return Path.of(override);
        return Path.of(System.getProperty("user.home"), ".cultural-events", "client.properties");
    }

    private static Properties load() {
        Properties properties = new Properties();
        if (Files.isReadable(FILE)) {
            try (InputStream input = Files.newInputStream(FILE)) {
                properties.load(input);
            } catch (IOException exception) {
                return properties;  // повреждённый файл заменяется значениями по умолчанию
            }
        }
        return properties;
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                VALUES.store(output, COMMENT);
            }
        } catch (IOException exception) {
            // Настройки — вспомогательные данные: при ошибке записи работа продолжается.
        }
    }

    private static void put(String key, String value) {
        if (value == null || value.isBlank()) {
            VALUES.remove(key);
        } else {
            VALUES.setProperty(key, value);
        }
    }

    private static Optional<Double> readDouble(String key) {
        try {
            return Optional.ofNullable(VALUES.getProperty(key)).map(Double::valueOf);
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    /**
     * Сохраняет размеры, положение и признак развёрнутого окна.
     * @param width ширина окна
     * @param height высота окна
     * @param x координата левого края
     * @param y координата верхнего края
     * @param maximized признак развёрнутого окна
     */
    public static void saveWindow(double width, double height, double x, double y, boolean maximized) {
        put(WINDOW_WIDTH, Double.toString(width));
        put(WINDOW_HEIGHT, Double.toString(height));
        put(WINDOW_X, Double.toString(x));
        put(WINDOW_Y, Double.toString(y));
        put(WINDOW_MAXIMIZED, Boolean.toString(maximized));
        save();
    }

    /** @return сохранённая ширина окна */
    public static Optional<Double> windowWidth() {
        return readDouble(WINDOW_WIDTH);
    }

    /** @return сохранённая высота окна */
    public static Optional<Double> windowHeight() {
        return readDouble(WINDOW_HEIGHT);
    }

    /** @return сохранённая координата левого края окна */
    public static Optional<Double> windowX() {
        return readDouble(WINDOW_X);
    }

    /** @return сохранённая координата верхнего края окна */
    public static Optional<Double> windowY() {
        return readDouble(WINDOW_Y);
    }

    /** @return true, если при прошлом запуске окно было развёрнуто */
    public static boolean windowMaximized() {
        return Boolean.parseBoolean(VALUES.getProperty(WINDOW_MAXIMIZED, "false"));
    }

    /**
     * Сохраняет последние значения фильтров каталога.
     * @param query строка поиска
     * @param categoryId идентификатор выбранной категории или null
     * @param from начало периода или null
     * @param to конец периода или null
     * @param order код сортировки
     * @param tableView true, если выбран табличный режим
     */
    public static void saveCatalogFilters(
            String query, Long categoryId, LocalDate from, LocalDate to, String order, boolean tableView
    ) {
        put(CATALOG_QUERY, query);
        put(CATALOG_CATEGORY, categoryId == null ? null : categoryId.toString());
        put(CATALOG_FROM, from == null ? null : from.toString());
        put(CATALOG_TO, to == null ? null : to.toString());
        put(CATALOG_ORDER, order);
        put(CATALOG_TABLE, Boolean.toString(tableView));
        save();
    }

    /** @return сохранённая строка поиска, пустая строка при отсутствии */
    public static String catalogQuery() {
        return VALUES.getProperty(CATALOG_QUERY, "");
    }

    /** @return идентификатор сохранённой категории фильтра */
    public static Optional<Long> catalogCategoryId() {
        try {
            return Optional.ofNullable(VALUES.getProperty(CATALOG_CATEGORY)).map(Long::valueOf);
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    /** @return сохранённое начало периода */
    public static Optional<LocalDate> catalogFrom() {
        return readDate(CATALOG_FROM);
    }

    /** @return сохранённый конец периода */
    public static Optional<LocalDate> catalogTo() {
        return readDate(CATALOG_TO);
    }

    private static Optional<LocalDate> readDate(String key) {
        try {
            return Optional.ofNullable(VALUES.getProperty(key)).map(LocalDate::parse);
        } catch (DateTimeParseException exception) {
            return Optional.empty();
        }
    }

    /** @return сохранённый код сортировки каталога */
    public static Optional<String> catalogOrder() {
        return Optional.ofNullable(VALUES.getProperty(CATALOG_ORDER));
    }

    /** @return true, если при прошлом запуске каталог отображался таблицей */
    public static boolean catalogTableView() {
        return Boolean.parseBoolean(VALUES.getProperty(CATALOG_TABLE, "false"));
    }

    /** @return путь к файлу настроек; используется в документации и тестах */
    public static Path file() {
        return FILE;
    }

    /**
     * Сбрасывает все сохранённые параметры: следующий запуск использует значения
     * по умолчанию. Применяется при повторных прогонах автоматических проверок.
     */
    public static void clear() {
        VALUES.clear();
        try {
            Files.deleteIfExists(FILE);
        } catch (IOException exception) {
            save();  // удалить файл не удалось — записывается пустой набор параметров
        }
    }
}
