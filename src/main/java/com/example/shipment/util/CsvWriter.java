package com.example.shipment.util;

import java.util.List;
import java.util.stream.Collectors;

/** Writes CSV safely: quotes fields that need it and defuses spreadsheet formulas (CSV injection). */
public final class CsvWriter {

    private CsvWriter() {
    }

    public static String line(List<?> values) {
        return values.stream().map(CsvWriter::escape).collect(Collectors.joining(",")) + "\r\n";
    }

    public static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0 && !(value instanceof Number)) {
            text = "'" + text; // stop Excel/Sheets from running it as a formula
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
