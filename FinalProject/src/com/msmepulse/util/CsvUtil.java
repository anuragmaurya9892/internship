package com.msmepulse.util;

public final class CsvUtil {
    private CsvUtil() {
    }

    public static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String str = String.valueOf(value);
        // Neutralize spreadsheet formula injection
        if (!str.isEmpty()) {
            char first = str.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                str = "'" + str;
            }
        }
        boolean needsQuotes = str.contains(",") || str.contains("\"") || str.contains("\n") || str.contains("\r");
        if (needsQuotes) {
            return "\"" + str.replace("\"", "\"\"") + "\"";
        }
        return str;
    }

    public static String row(Object... cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(cols[i]));
        }
        sb.append("\r\n");
        return sb.toString();
    }
}
