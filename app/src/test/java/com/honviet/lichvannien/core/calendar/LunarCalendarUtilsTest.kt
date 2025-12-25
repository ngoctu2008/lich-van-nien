package com.honviet.lichvannien.core.calendar

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class LunarCalendarUtilsTest {

    @Test
    fun `convertSolarToLunar - Test Case 1 - 2024 New Year`() {
        // Feb 10, 2024 (Solar) should be Jan 1, 2024 (Lunar)
        val expected = intArrayOf(1, 1, 2024, 0)
        val actual = LunarCalendarUtils.convertSolarToLunar(10, 2, 2024)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun `convertSolarToLunar - Test Case 2 - Mid month`() {
        // March 25, 2024 (Solar) should be Feb 16, 2024 (Lunar)
        val expected = intArrayOf(16, 2, 2024, 0)
        val actual = LunarCalendarUtils.convertSolarToLunar(25, 3, 2024)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun `convertSolarToLunar - Test Case 3 - A known past date`() {
        // Feb 5, 2000 (Solar) was Jan 1, 2000 (Lunar)
        val expected = intArrayOf(1, 1, 2000, 0)
        val actual = LunarCalendarUtils.convertSolarToLunar(5, 2, 2000)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun `convertSolarToLunar - Leap Month Case`() {
        // March 22, 2023 (Solar) was Feb 1 (Leap), 2023 (Lunar)
        val expected = intArrayOf(1, 2, 2023, 1)
        val actual = LunarCalendarUtils.convertSolarToLunar(22, 3, 2023)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun `convertLunarToSolar - Leap Month Case`() {
        // Feb 1 (Leap), 2023 (Lunar) should be March 22, 2023 (Solar)
        val expected = intArrayOf(22, 3, 2023)
        val actual = LunarCalendarUtils.convertLunarToSolar(1, 2, 2023, true)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun `getCanChiYear returns correct value for 2024`() {
        val canChi = LunarCalendarUtils.getCanChiYear(2024)
        assertEquals("Giáp Thìn", canChi)
    }

    @Test
    fun `getCanChiYear returns correct value for 1990`() {
        val canChi = LunarCalendarUtils.getCanChiYear(1990)
        assertEquals("Canh Ngọ", canChi)
    }
}
