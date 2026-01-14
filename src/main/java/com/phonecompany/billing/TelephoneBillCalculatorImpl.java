package com.phonecompany.billing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TelephoneBillCalculatorImpl implements TelephoneBillCalculator {

    private static final LocalTime DAY_FROM = LocalTime.of(8, 0, 0);
    private static final LocalTime DAY_TO = LocalTime.of(16, 0, 0); // exclusive

    private static final BigDecimal DAY_RATE = new BigDecimal("1.00");
    private static final BigDecimal NIGHT_RATE = new BigDecimal("0.50");

    private static final int DISCOUNT_AFTER_MINUTES = 5;
    private static final BigDecimal DISCOUNT_RATE = new BigDecimal("0.20");

    private final PhoneLogParser parser = new PhoneLogParser();

    @Override
    public BigDecimal calculate(String phoneLog) {

        List<Call> calls = parser.parse(phoneLog);

        String freeNumber = selectPromoNumber(calls);

        return totalCost(calls, freeNumber);
    }
    private String selectPromoNumber(List<Call> calls) {
        if (calls == null || calls.isEmpty()) return null;

        Map<String, Integer> frequencies = new HashMap<>();
        for (Call call : calls) {
            frequencies.merge(call.number(), 1, Integer::sum);
        }

        return frequencies.entrySet().stream()
                .max(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
                        .thenComparing(Map.Entry::getKey, this::compareNumbersAsArithmetic))
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private int compareNumbersAsArithmetic(String number1, String number2) {
        if (number1 == null && number2 == null) return 0;
        if (number1 == null) return -1;
        if (number2 == null) return 1;

        String n1 = trimLeadingZeros(number1);
        String n2 = trimLeadingZeros(number2);

        if (n1.length() != n2.length()) {
            return Integer.compare(n1.length(), n2.length());
        }
        return n1.compareTo(n2);
    }

    private String trimLeadingZeros(String s) {
        int i = 0;
        while (i < s.length() - 1 && s.charAt(i) == '0') i++;
        return s.substring(i);
    }

    private BigDecimal totalCost(List<Call> calls, String freeNumber) {
        if (calls == null || calls.isEmpty()) return BigDecimal.ZERO;

        BigDecimal total = BigDecimal.ZERO;

        for (Call call : calls) {
            if (freeNumber != null && freeNumber.equals(call.number())) {
                continue;
            }
            total = total.add(callCost(call));
        }
        return total;
    }

    private BigDecimal callCost(Call call) {
        long totalMinutes = totalStartedMinutes(call);
        if (totalMinutes <= 0) return BigDecimal.ZERO;

        long discountedMinutes = discountedMinutes(call);
        long fullPriceMinutes = Math.min(totalMinutes, DISCOUNT_AFTER_MINUTES);
        long dayMinutesWithinFirstFive = minutesWithDayRateWithinFirstFive(call);
        long nightMinutesWithinFirstFive = fullPriceMinutes - dayMinutesWithinFirstFive;

        BigDecimal dayPart = DAY_RATE.multiply(BigDecimal.valueOf(dayMinutesWithinFirstFive));
        BigDecimal nightPart = NIGHT_RATE.multiply(BigDecimal.valueOf(nightMinutesWithinFirstFive));
        BigDecimal discountPart = DISCOUNT_RATE.multiply(BigDecimal.valueOf(discountedMinutes));

        return dayPart.add(nightPart).add(discountPart);
    }

    private long startedMinutes(LocalDateTime start, LocalDateTime end) {
        long seconds = ChronoUnit.SECONDS.between(start, end);
        if (seconds <= 0) return 0;

        return (seconds + 59) / 60;
    }

    private long totalStartedMinutes(Call call) {
        return startedMinutes(call.start(), call.end());
    }

    private long discountedMinutes(Call call) {
        long total = totalStartedMinutes(call);
        return total > DISCOUNT_AFTER_MINUTES ? total - DISCOUNT_AFTER_MINUTES : 0;
    }

    private long minutesWithDayRateWithinFirstFive(Call call) {
        long total = totalStartedMinutes(call);
        long limit = Math.min(total, DISCOUNT_AFTER_MINUTES);
        long dayMinutes = 0;

        for (long i = 1; i <= limit; i++) {
            LocalDateTime minuteStart = call.start().plusMinutes(i - 1);
            LocalTime t = minuteStart.toLocalTime();
            if (isDayRate(t)) {
                dayMinutes++;
            }
        }

        return dayMinutes;
    }

    private boolean isDayRate(LocalTime t) {
        return !t.isBefore(DAY_FROM) && t.isBefore(DAY_TO);
    }
}
