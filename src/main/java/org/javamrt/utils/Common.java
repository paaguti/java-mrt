// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.utils;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Thread-safe UTC time conversion utilities using {@code java.time}.
 */
public final class Common {

	private static final DateTimeFormatter UTC_TIME_FORMATTER =
			DateTimeFormatter.ofPattern("HH:mm'UTC'  d-MM-yyyy").withZone(ZoneOffset.UTC);

	private Common() {
	}

	/**
	 * Calculate the timestamp (epoch seconds) for the beginning of the UTC month containing {@code time}.
	 *
	 * @param time epoch seconds
	 * @return epoch seconds at 00:00:00 UTC on the first day of that month
	 */
	public static long beginMonth(long time) {
		ZonedDateTime zdt = Instant.ofEpochSecond(time).atZone(ZoneOffset.UTC);
		return zdt.withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS).toEpochSecond();
	}

	/**
	 * Calculate the timestamp (epoch seconds) of the UTC midnight before or equal to {@code time}.
	 *
	 * @param time epoch seconds
	 * @return epoch seconds at 00:00:00 UTC of that day
	 */
	public static long midNight(long time) {
		return Instant.ofEpochSecond(time)
				.atZone(ZoneOffset.UTC)
				.truncatedTo(ChronoUnit.DAYS)
				.toEpochSecond();
	}

	/**
	 * Calculate the timestamp (epoch seconds) for the beginning of the UTC hour containing {@code time}.
	 *
	 * @param time epoch seconds
	 * @return epoch seconds at the start of that hour
	 */
	public static long startHour(long time) {
		return Instant.ofEpochSecond(time)
				.atZone(ZoneOffset.UTC)
				.truncatedTo(ChronoUnit.HOURS)
				.toEpochSecond();
	}

	/**
	 * @param time epoch seconds
	 * @return the seconds elapsed since the start of the UTC hour
	 */
	public static long secondsOfHour(long time) {
		return time - startHour(time);
	}

	/**
	 * @param time epoch seconds
	 * @return the seconds elapsed since UTC midnight of the day
	 */
	public static long secondsOfDay(long time) {
		return time - midNight(time);
	}

	/**
	 * @param time epoch seconds
	 * @return the seconds elapsed since the beginning of the UTC month
	 */
	public static long secondsOfMonth(long time) {
		return time - beginMonth(time);
	}

	/**
	 * Format an epoch-seconds timestamp in UTC.
	 *
	 * @param utcTime epoch seconds
	 * @return formatted string {@code HH:mmUTC dd-MM-yyyy} (single-digit day space-padded to width 2)
	 */
	public static String UTCTime(long utcTime) {
		ZonedDateTime zdt = Instant.ofEpochSecond(utcTime).atZone(ZoneOffset.UTC);
		if (zdt.getDayOfMonth() >= 10) {
			return String.format("%02d:%02dUTC %2d-%02d-%04d",
					zdt.getHour(),
					zdt.getMinute(),
					zdt.getDayOfMonth(),
					zdt.getMonthValue(),
					zdt.getYear());
		}
		return UTC_TIME_FORMATTER.format(zdt);
	}

	/**
	 * Return the number of days in the given month and Gregorian year.
	 *
	 * @param month month of year (1-12)
	 * @param year  Gregorian year
	 * @return number of days in that month
	 */
	public static int days(int month, int year) {
		return YearMonth.of(year, month).lengthOfMonth();
	}

	public static int minutes(int seconds) {
		return seconds * 60;
	}

	public static void main(String[] args) {
		int year = 2009;
		int month = 8;
		int date = 17;
		try {
			date = Integer.parseInt(args[0]);
			month = Integer.parseInt(args[1]);
			year = Integer.parseInt(args[2]);
		} catch (Exception ignored) {
			year = 2009;
			month = 8;
			date = 17;
		}
		ZonedDateTime zdt = ZonedDateTime.of(year, month, date, 0, 0, 0, 0, ZoneOffset.UTC);
		printCal(zdt, "UTC");
		System.out.printf(" son %d segundos de la epoca%n", zdt.toEpochSecond());
	}

	private static void printCal(ZonedDateTime zdt, String zone) {
		System.out.printf("%s: %2d/%02d/%04d %2d:%02d:%02d",
				zone,
				zdt.getDayOfMonth(),
				zdt.getMonthValue(),
				zdt.getYear(),
				zdt.getHour(),
				zdt.getMinute(),
				zdt.getSecond());
	}
}
