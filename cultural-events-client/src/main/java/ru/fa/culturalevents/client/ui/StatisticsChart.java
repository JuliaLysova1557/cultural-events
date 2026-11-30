package ru.fa.culturalevents.client.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tooltip;
import javafx.util.StringConverter;

/** Столбчатые диаграммы (гистограммы) для экранов статистики. */
final class StatisticsChart {

    private static final int MAX_LABEL_LENGTH = 24;

    private StatisticsChart() {
    }

    /**
     * Строит гистограмму по именованным значениям.
     * @param title заголовок диаграммы
     * @param valueAxisTitle подпись вертикальной оси
     * @param values пары «категория — количество» в порядке отображения
     * @param nameMapper преобразование системного кода в читаемую подпись
     * @return готовая диаграмма
     */
    static BarChart<String, Number> of(
            String title, String valueAxisTitle, Map<String, Long> values, Function<String, String> nameMapper
    ) {
        Map<String, Long> labelled = new LinkedHashMap<>();
        values.forEach((key, count) -> labelled.put(nameMapper.apply(key), count));
        return build(title, valueAxisTitle, labelled);
    }

    /**
     * Строит гистограмму по списку значений с готовыми подписями.
     * @param title заголовок диаграммы
     * @param valueAxisTitle подпись вертикальной оси
     * @param labels подписи столбцов
     * @param amounts значения столбцов в том же порядке
     * @return готовая диаграмма
     */
    static BarChart<String, Number> of(
            String title, String valueAxisTitle, List<String> labels, List<Long> amounts
    ) {
        Map<String, Long> values = new LinkedHashMap<>();
        for (int i = 0; i < labels.size(); i++) {
            values.put(labels.get(i), amounts.get(i));
        }
        return build(title, valueAxisTitle, values);
    }

    private static BarChart<String, Number> build(String title, String valueAxisTitle, Map<String, Long> values) {
        CategoryAxis categories = new CategoryAxis();
        NumberAxis amounts = new NumberAxis();
        amounts.setLabel(valueAxisTitle);
        amounts.setMinorTickVisible(false);
        amounts.setTickLabelFormatter(new WholeNumbers());
        // Дробные деления не имеют смысла для счётчиков: шаг оси делается целым.
        amounts.setAutoRanging(false);
        amounts.setLowerBound(0);
        long maximum = values.values().stream().mapToLong(Long::longValue).max().orElse(0);
        amounts.setUpperBound(Math.max(1, maximum));
        amounts.setTickUnit(Math.max(1, Math.ceil(Math.max(1, maximum) / 5.0)));

        BarChart<String, Number> chart = new BarChart<>(categories, amounts);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setBarGap(4);
        chart.setCategoryGap(26);
        chart.setPrefHeight(260);
        chart.setMinHeight(260);
        chart.getStyleClass().add("statistics-chart");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        values.forEach((name, count) -> {
            XYChart.Data<String, Number> bar = new XYChart.Data<>(shorten(name), count);
            series.getData().add(bar);
            // Полная подпись и значение показываются подсказкой: столбцы бывают узкими.
            bar.nodeProperty().addListener((observable, previous, node) -> {
                if (node != null) Tooltip.install(node, new Tooltip(name + ": " + count));
            });
        });
        chart.getData().add(series);
        return chart;
    }

    private static String shorten(String name) {
        if (name.length() <= MAX_LABEL_LENGTH) return name;
        return name.substring(0, MAX_LABEL_LENGTH - 1) + "…";
    }

    /** Формат делений вертикальной оси: только целые значения. */
    private static final class WholeNumbers extends StringConverter<Number> {

        @Override
        public String toString(Number value) {
            return value == null ? "" : Long.toString(Math.round(value.doubleValue()));
        }

        @Override
        public Number fromString(String text) {
            return text == null || text.isBlank() ? 0 : Long.valueOf(text.trim());
        }
    }
}
