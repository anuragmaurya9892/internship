package com.msmepulse.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class DateUtil {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private DateUtil() {
    }

    public static LocalDate today() {
        return LocalDate.now(BUSINESS_ZONE);
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(BUSINESS_ZONE);
    }

    public static LocalDate[] resolveDateRange(String fromParam, String toParam, int defaultDaysBack) {
        LocalDate today = today();
        LocalDate to = ValidationUtil.parseDate(toParam);
        LocalDate from = ValidationUtil.parseDate(fromParam);
        if (to == null) {
            to = today;
        }
        if (from == null) {
            from = to.minusDays(Math.max(0, defaultDaysBack - 1L));
        }
        if (from.isAfter(to)) {
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        return new LocalDate[]{from, to};
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "" : date.format(DISPLAY_DATE);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DISPLAY_DATE_TIME);
    }
}
