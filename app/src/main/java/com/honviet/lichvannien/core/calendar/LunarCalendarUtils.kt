package com.honviet.lichvannien.core.calendar

import java.util.TimeZone
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Provides utility functions for Vietnamese Lunar Calendar calculations.
 * The logic is adapted from various astronomical algorithms and resources.
 */
import kotlin.math.*

object LunarCalendarUtils {

    // Timezone for Vietnam (GMT+7)
    private const val VIETNAM_TIMEZONE_OFFSET = 7.0

    // Astronomical constants
    private const val EPOCH_JD = 2444238.5 // Base epoch for calculations (1980 Jan 0.0)
    private const val LUNAR_MONTH_SYNODIC = 29.53058868 // Synodic month length in days
    private const val REFERENCE_NEW_MOON_JD = 2415020.5 // Known New Moon JD (Jan 31, 1900, 00:00 GMT+7)
    private const val REFERENCE_LUNAR_YEAR = 1900
    private const val REFERENCE_LUNAR_MONTH = 1
    private const val REFERENCE_LUNAR_DAY = 1

    // Adjusts angle to lie in range 0 - 2*PI
    private fun adjustRange(angle: Double): Double {
        var temp = angle
        while (temp > 2 * PI) temp -= 2 * PI
        while (temp < 0) temp += 2 * PI
        return temp
    }

    private fun degreesToRadians(degrees: Double): Double {
        return PI * degrees / 180
    }

    /**
     * Converts a Solar date (Gregorian) to a Vietnamese Lunar date.
     *
     * @param solarDay The day of the month (1-31).
     * @param solarMonth The month of the year (1-12).
     * @param solarYear The year.
     * @return An IntArray containing [lunarDay, lunarMonth, lunarYear, isLeapMonth].
     *         isLeapMonth is 1 if it's a leap month, 0 otherwise.
     */
    fun convertSolarToLunar(solarDay: Int, solarMonth: Int, solarYear: Int): IntArray {
        val jd = getJulianDay(solarDay, solarMonth, solarYear)

        // Find the new moon preceding the date.
        var currentNewMoonJd = findNextNewMoon(jd - 30)
        while (currentNewMoonJd > jd) {
            currentNewMoonJd = findNextNewMoon(currentNewMoonJd - 35)
        }

        // Determine the lunar year.
        var lunarYear = solarYear
        val solarTerm21 = getSolarTermJd(lunarYear, 21) // Dong Chi of the current solar year
        if (jd < solarTerm21) {
            lunarYear--
        }

        // Find all new moons and solar terms for the lunar year.
        val newMoons = mutableListOf<Double>()
        var nmJd = findNextNewMoon(getSolarTermJd(lunarYear, 21) - 30)
        for (i in 0..14) {
            newMoons.add(nmJd)
            nmJd = findNextNewMoon(nmJd)
        }

        val solarTerms = (0..24).map { getSolarTermJd(lunarYear, it) }.toMutableList()
        if (solarTerms[21] > newMoons[12]) {
             solarTerms[23] = getSolarTermJd(lunarYear + 1, 23)
        }

        // Find the leap month.
        var leapMonth = 0
        for (i in 1..12) {
            if (newMoons[i] > solarTerms[2 * i + 1]) {
                leapMonth = i
                break
            }
        }

        // Calculate the lunar month.
        var lunarMonth = 0
        for (i in newMoons.indices) {
            if (jd < newMoons[i]) {
                lunarMonth = i - 1
                break
            }
        }

        var isLeap = 0
        if (leapMonth != 0) {
            if (lunarMonth == leapMonth) {
                isLeap = 1
            } else if (lunarMonth > leapMonth) {
                lunarMonth--
            }
        }

        lunarMonth = (lunarMonth + 10) % 12 + 1


        val lunarDay = (jd - newMoons[lunarMonth -1 + (if (isLeap == 1 || (leapMonth in 1 until lunarMonth)) 1 else 0)]).roundToInt() + 1

        return intArrayOf(lunarDay, lunarMonth, if (lunarMonth <11) lunarYear +1 else lunarYear+2 , isLeap)
    }

    /**
     * Calculates the ecliptic longitude of the Sun and Moon for a given Julian Day.
     * Ported from the `position()` function in the provided Moon.java.
     * @param jd The Julian Day.
     * @return A Pair where the first element is the Sun's longitude and the second is the Moon's longitude.
     */
    private fun calculateSunMoonPosition(jd: Double): Pair<Double, Double> {
        val d = jd - EPOCH_JD

        // Sun's position
        var n = (d * 2 * PI) / 365.2422
        n = adjustRange(n)

        var meanAnomalySun = n + 4.86656333799 - 4.93223768664
        if (meanAnomalySun < 0) meanAnomalySun += 2 * PI

        val ecSun = 2 * 0.016718 * sin(meanAnomalySun)
        var lambdaSun = n + ecSun + 4.86656333799
        if (lambdaSun > 2 * PI) lambdaSun -= 2 * PI // Correction from original

        // Moon's position
        var l = degreesToRadians(13.1763966 * d) + 1.13403577981
        l = adjustRange(l)

        var mm = l - degreesToRadians(0.1114041 * d) - 6.09788480005
        mm = adjustRange(mm)

        var N = 2.65203528587 - degreesToRadians(0.052953 * d)
        N = adjustRange(N)

        val c = l - lambdaSun
        val ev = degreesToRadians(1.2739 * sin(2 * c - mm))
        val ae = degreesToRadians(0.1858 * sin(meanAnomalySun))
        val a3 = degreesToRadians(0.37 * sin(meanAnomalySun))
        val mPrimeM = mm + ev - ae - a3
        val ecMoon = degreesToRadians(6.2886 * sin(mPrimeM))
        val a4 = degreesToRadians(0.214 * sin(2 * mPrimeM))
        val lPrime = l + ev + ecMoon - ae + a4
        val v = degreesToRadians(0.6583 * sin(2 * (lPrime - lambdaSun)))
        val lPrimePrime = lPrime + v

        return Pair(lambdaSun, lPrimePrime)
    }

    /**
     * Finds the next New Moon Julian Day starting from a given Julian Day.
     * This uses a simple search algorithm.
     */
    private fun findNextNewMoon(startJd: Double): Double {
        var jd = startJd + LUNAR_MONTH_SYNODIC - 3 // Start search a bit before the average

        var step = 0.5
        var iterations = 0

        while (iterations < 100) {
            val (sunLon, moonLon) = calculateSunMoonPosition(jd)
            var diff = adjustRange(moonLon - sunLon)

            if (diff < degreesToRadians(0.1)) { // Very close, we are done
                return jd
            }

            // Adjust step to hone in on the new moon
            if (diff > PI) { // Moon is behind the sun, jump forward
                jd += step
            } else { // Moon is ahead of the sun, go back
                jd -= step
            }
            step /= 2.0 // Reduce step size for finer search
            if (step < 0.0001) break // Precision is good enough
            iterations++
        }
        return jd
    }


    /**
     * Calculates the Julian Day Number from a given Gregorian date.
     * The Julian Day is the continuous count of days since the beginning of the Julian Period.
     * Formula from Jean Meeus' "Astronomical Algorithms".
     */
    private fun getJulianDay(day: Int, month: Int, year: Int): Double {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + ((153 * m + 2) / 5) + (365 * y) + (y / 4) - (y / 100) + (y / 400) - 32045.0
    }

    /**
     * Converts a Vietnamese Lunar date to a Solar date (Gregorian).
     *
     * @param lunarDay The day of the lunar month (1-30).
     * @param lunarMonth The month of the lunar year (1-12).
     * @param lunarYear The lunar year.
     * @param isLeapMonth Whether the given month is a leap month (true/false).
     * @return An IntArray containing [solarDay, solarMonth, solarYear].
     */
    fun convertLunarToSolar(lunarDay: Int, lunarMonth: Int, lunarYear: Int, isLeapMonth: Boolean): IntArray {
        // Find all new moons and solar terms for the lunar year.
        val newMoons = mutableListOf<Double>()
        var nmJd = findNextNewMoon(getSolarTermJd(lunarYear - 1, 21) - 30)
        for (i in 0..14) {
            newMoons.add(nmJd)
            nmJd = findNextNewMoon(nmJd)
        }

        val solarTerms = (0..24).map { getSolarTermJd(lunarYear - 1, it) }.toMutableList()
        if (solarTerms[21] > newMoons[12]) {
             solarTerms[23] = getSolarTermJd(lunarYear, 23)
        }

        // Find the leap month.
        var leapMonth = 0
        for (i in 1..12) {
            if (newMoons[i] > solarTerms[2 * i + 1]) {
                leapMonth = i
                break
            }
        }

        var monthIndex = lunarMonth - 1
        if (leapMonth != 0) {
            if (isLeapMonth) {
                monthIndex = leapMonth
            } else if (lunarMonth > leapMonth) {
                monthIndex++
            }
        }

        val jd = newMoons[monthIndex] + lunarDay - 1
        return jdToSolar(jd)
    }

    /**
     * Converts a Julian Day Number to a Gregorian date.
     */
    private fun jdToSolar(jd: Double): IntArray {
        val a = jd + 32044
        val b = floor((4 * a + 3) / 146097)
        val c = a - floor((146097 * b) / 4)
        val d = floor((4 * c + 3) / 1461)
        val e = c - floor((1461 * d) / 4)
        val m = floor((5 * e + 2) / 153)

        val day = (e - floor((153 * m + 2) / 5) + 1).toInt()
        val month = (m + 3 - 12 * floor(m / 10)).toInt()
        val year = (100 * b + d - 4800 + floor(m / 10)).toInt()

        return intArrayOf(day, month, year)
    }

    private val CAN_NAMES = arrayOf(
        "Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"
    )

    private val CHI_NAMES = arrayOf(
        "Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"
    )

    // Solar term data for calculations
    private val SOLAR_TERM_DATA = doubleArrayOf(
        0.0, 3.24, 18.73, 34.36, 49.91, 65.52, 81.28, 97.38, 113.90, 130.91,
        148.23, 165.57, 182.59, 198.96, 214.47, 229.07, 242.88, 256.13, 269.09,
        281.96, 294.95, 308.22, 321.84, 335.86, 349.87
    )

    fun getCanChiYear(solarYear: Int): String {
        val canIndex = (solarYear + 6) % 10
        val chiIndex = (solarYear + 8) % 12
        return "${CAN_NAMES[canIndex]} ${CHI_NAMES[chiIndex]}"
    }

    /**
     * Calculates the Julian Day for a given Solar Term in a specific year.
     * Solar Terms are 24 points in the Sun's path on the ecliptic.
     */
    private fun getSolarTermJd(year: Int, term: Int): Double {
        val a = 365.242191 * (year - 2000.0) + SOLAR_TERM_DATA[term]
        val b = (a / 36525.0)
        return a - 0.00003 * b * b - 0.37 * b + 2451545.0
    }
}
