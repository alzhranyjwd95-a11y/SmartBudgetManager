package com.example.smartbudgetmanager;

import org.junit.Test;
import static org.junit.Assert.*;

public class SalaryMathTest {
    @Test public void parsesHalalasAndArabicDigits() {
        assertEquals(500001L, SalaryMath.parseCents("5000.01"));
        assertEquals(12345L, SalaryMath.parseCents("١٢٣٫٤٥"));
        assertEquals(12345L, SalaryMath.parseCents("123,45"));
        assertEquals(0L, SalaryMath.parseCents("0"));
    }

    @Test public void rejectsInvalidValues() {
        for (String value : new String[]{"", "-1", "NaN", "Infinity", "1.001", "1e5", "1000000000.00"}) {
            try {
                SalaryMath.parseCents(value);
                fail("Invalid value accepted: " + value);
            } catch (IllegalArgumentException expected) { }
        }
    }

    @Test public void remainingAndPercentages() {
        long salary = SalaryMath.parseCents("5000");
        long[] amounts = {120000, 50000, 30000, 70000, 20000, 30000};
        assertEquals(320000, SalaryMath.allocated(amounts));
        assertEquals(180000, salary - SalaryMath.allocated(amounts));
        assertEquals(24.0, SalaryMath.percentage(amounts[0], salary), 0.000001);
        assertTrue(SalaryMath.canAllocate(salary, amounts));
    }

    @Test public void cannotExceedIncomeByEvenOneHalala() {
        assertTrue(SalaryMath.canAllocate(500000, new long[]{500000, 0}));
        assertFalse(SalaryMath.canAllocate(500000, new long[]{500000, 1}));
        assertFalse(SalaryMath.canAllocate(0, new long[]{0}));
    }

    @Test public void automaticAllocationUsesEveryHalala() {
        for (long salary : new long[]{1, 5, 6, 7, 500000, 500001, SalaryMath.MAX_CENTS}) {
            long[] amounts = SalaryMath.distributeEvenly(salary, 6);
            assertEquals(salary, SalaryMath.allocated(amounts));
            long min = Long.MAX_VALUE, max = Long.MIN_VALUE;
            for (long amount : amounts) {
                min = Math.min(min, amount);
                max = Math.max(max, amount);
            }
            assertTrue(max - min <= 1);
        }
    }
}
