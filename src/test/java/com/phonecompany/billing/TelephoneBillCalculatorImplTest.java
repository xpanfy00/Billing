package com.phonecompany.billing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class TelephoneBillCalculatorImplTest {

    private final TelephoneBillCalculator calc = new TelephoneBillCalculatorImpl();

    private static BigDecimal bd(String v) { return new BigDecimal(v); }

    private static void assertMoneyEquals(String expected, BigDecimal actual) {
        assertEquals(0, bd(expected).compareTo(actual),
                () -> "Expected " + expected + " but got " + actual);
    }

    @Test
    void emptyLog_returnsZero() {
        assertMoneyEquals("0", calc.calculate(""));
        assertMoneyEquals("0", calc.calculate("   "));
    }


    // Promo number logic
    @Test
    void promoNumber_mostFrequentIsFree() {
        // 420774577453 appears 3 times => all calls to it are free
        // only 420776562353 call is billed
        String log = String.join("\n",
                "420774577453,01-01-2020 10:00:00,01-01-2020 10:00:01",
                "420774577453,01-01-2020 10:10:00,01-01-2020 10:10:01",
                "420776562353,01-01-2020 10:20:00,01-01-2020 10:20:01",
                "420774577453,01-01-2020 10:30:00,01-01-2020 10:30:01"
        );

        // billed call: 1 second => 1 started minute at day rate => 1.00
        assertMoneyEquals("1.00", calc.calculate(log));
    }

    @Test
    void promoNumber_tieBreak_chooseArithmeticLargest() {
        // both appear twice => promo should be arithmetic largest: 420776562353
        String log = String.join("\n",
                "420774577453,01-01-2020 10:00:00,01-01-2020 10:00:01",
                "420776562353,01-01-2020 10:05:00,01-01-2020 10:05:01",
                "420774577453,01-01-2020 10:10:00,01-01-2020 10:10:01",
                "420776562353,01-01-2020 10:15:00,01-01-2020 10:15:01"
        );

        // promo = 420776562353 => its calls are free
        // billed: 2 calls to 420774577453, each 1 started minute day-rate => 2.00
        assertMoneyEquals("2.00", calc.calculate(log));
    }


    // "Started minute" rounding
    @Test
    void rounding_1secondCostsOneMinute() {
        // tie 1 vs 1 => promo picks larger number => 420776562353 free
        // billed: 420774577453 1 sec => 1 started minute day rate => 1.00
        String log = String.join("\n",
                "420774577453,01-01-2020 10:00:00,01-01-2020 10:00:01",
                "420776562353,01-01-2020 10:10:00,01-01-2020 10:10:01"
        );

        assertMoneyEquals("1.00", calc.calculate(log));
    }

    @Test
    void rounding_60secondsIsOneMinute() {
        // promo: larger => 420776562353 free
        // billed: 60 sec => 1 started minute => 1.00
        String log = String.join("\n",
                "420774577453,01-01-2020 10:00:00,01-01-2020 10:01:00",
                "420776562353,01-01-2020 10:10:00,01-01-2020 10:10:01"
        );


        assertMoneyEquals("1.00", calc.calculate(log));
    }

    @Test
    void rounding_61secondsIsTwoMinutes() {
        // promo: larger => 420776562353 free
        // billed: 61 sec => 2 started minutes => 2.00
        String log = String.join("\n",
                "420774577453,01-01-2020 10:00:00,01-01-2020 10:01:01",
                "420776562353,01-01-2020 10:10:00,01-01-2020 10:10:01"
        );

        assertMoneyEquals("2.00", calc.calculate(log));
    }


    // Discount after 5 minutes
    @Test
    void discount_appliesFrom6thStartedMinute() {
        // promo: larger => 420776562353 free
        // billed call 6 minutes exactly:
        // minutes 1..5 => 1.00 each, minute 6 => 0.20
        // total = 5.20
        String log = String.join("\n",
                "420774577453,01-01-2020 10:00:00,01-01-2020 10:06:00",
                "420776562353,01-01-2020 10:10:00,01-01-2020 10:10:01"
        );

        assertMoneyEquals("5.20", calc.calculate(log));
    }


    // Da-Night: [08:00, 16:00)
    @Test
    void boundary_0759Night_0800Day() {
        // promo: larger => 420776562353 free
        // billed call: start 07:59:30, duration 61 sec => 2 started minutes:
        // minute#1 starts 07:59 => night 0.50
        // minute#2 starts 08:00 => day 1.00
        // total = 1.50
        String log = String.join("\n",
                "420774577453,01-01-2020 07:59:30,01-01-2020 08:00:31",
                "420776562353,01-01-2020 12:00:00,01-01-2020 12:00:01"
        );

        assertMoneyEquals("1.50", calc.calculate(log));
    }

    @Test
    void boundary_1559Day_1600Night() {
        // promo: larger => 420776562353 free
        // billed call: start 15:59:30, duration 61 sec => 2 started minutes:
        // minute#1 starts 15:59 => day 1.00
        // minute#2 starts 16:00 => night 0.50
        // total = 1.50
        String log = String.join("\n",
                "420774577453,01-01-2020 15:59:30,01-01-2020 16:00:31",
                "420776562353,01-01-2020 12:00:00,01-01-2020 12:00:01"
        );

        assertMoneyEquals("1.50", calc.calculate(log));
    }
}
