package com.example.smartbudgetmanager;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Small, UI-independent helpers for exact two-decimal SAR calculations. */
public final class SalaryMath {
    // A generous bound keeps cents exact when persisted in the existing REAL columns.
    public static final long MAX_CENTS = 99_999_999_999L;

    private SalaryMath() {}

    public static long parseCents(String input) {
        if (input == null) throw new IllegalArgumentException("Enter an amount");
        String value = input.trim().replace(',', '.').replace('٫', '.');
        if (!value.matches("\\p{Nd}+(?:\\.\\p{Nd}{1,2})?")) {
            throw new IllegalArgumentException("Enter up to two decimal places");
        }
        try {
            long cents = new BigDecimal(value).movePointRight(2).longValueExact();
            if (cents < 0 || cents > MAX_CENTS) throw new IllegalArgumentException("Amount out of range");
            return cents;
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Amount out of range", ex);
        }
    }

    public static long fromAmount(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Invalid amount");
        }
        try {
            long cents = BigDecimal.valueOf(amount).movePointRight(2)
                    .setScale(0, RoundingMode.HALF_UP).longValueExact();
            if (cents > MAX_CENTS) throw new IllegalArgumentException("Amount out of range");
            return cents;
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Amount out of range", ex);
        }
    }

    public static double toAmount(long cents) {
        return cents / 100.0;
    }

    public static long allocated(long[] amounts) {
        long total = 0;
        for (long amount : amounts) {
            if (amount < 0 || amount > MAX_CENTS) throw new IllegalArgumentException("Invalid allocation");
            total = Math.addExact(total, amount);
        }
        return total;
    }

    public static boolean canAllocate(long salary, long[] amounts) {
        return salary > 0 && salary <= MAX_CENTS && allocated(amounts) <= salary;
    }

    public static long[] distributeEvenly(long salary, int count) {
        if (salary <= 0 || salary > MAX_CENTS || count <= 0) {
            throw new IllegalArgumentException("Enter a positive salary");
        }
        long[] result = new long[count];
        long each = salary / count;
        long remainder = salary % count;
        // Share leftover halalas so the final total equals the income exactly.
        for (int i = 0; i < count; i++) {
            result[i] = each + (i < remainder ? 1 : 0);
        }
        return result;
    }

    public static double percentage(long amount, long salary) {
        return salary > 0 ? 100.0 * amount / salary : 0;
    }

    public static String editableAmount(long cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }
}
