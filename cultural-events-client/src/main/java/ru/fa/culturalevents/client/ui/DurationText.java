package ru.fa.culturalevents.client.ui;

/** Форматирует длительность в минутах как короткий текст для карточек статистики. */
final class DurationText {

    private static final long MINUTES_PER_HOUR = 60;
    private static final long MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR;

    private DurationText() {
    }

    /**
     * Returns "45 мин", "2 ч 5 мин" or "11 дн. 11 ч": the two largest units are enough
     * for a statistic, so minutes are dropped once the value reaches a full day.
     */
    static String ofMinutes(long minutes) {
        long value = Math.max(0, minutes);
        if (value < MINUTES_PER_HOUR) return value + " мин";
        if (value < MINUTES_PER_DAY) {
            long hours = value / MINUTES_PER_HOUR;
            long rest = value % MINUTES_PER_HOUR;
            return rest == 0 ? hours + " ч" : hours + " ч " + rest + " мин";
        }
        long days = value / MINUTES_PER_DAY;
        long hours = (value % MINUTES_PER_DAY) / MINUTES_PER_HOUR;
        return hours == 0 ? days + " дн." : days + " дн. " + hours + " ч";
    }
}
