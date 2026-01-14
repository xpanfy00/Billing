package com.phonecompany.billing;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

final class PhoneLogParser {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    List<Call> parse(String phoneLog) {
        if (phoneLog == null || phoneLog.isBlank()) return List.of();

        String[] lines = phoneLog.split("\\R");
        List<Call> result = new ArrayList<>(lines.length);

        for (String line : lines) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            String[] parts = trimmed.split(",");
            String number = parts[0].trim();
            LocalDateTime start = LocalDateTime.parse(parts[1].trim(), TS);
            LocalDateTime end = LocalDateTime.parse(parts[2].trim(), TS);

            result.add(new Call(number, start, end));
        }


        return result;
    }
}
