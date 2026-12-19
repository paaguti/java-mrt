package org.javamrt.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

class CommonTest {

	@Test
	void timeBoundaryCalculationsUseUtc() {
		// 2024-03-15 14:23:45 UTC = 1710512625
		long ts = 1710512625L;
		assertEquals(1709251200L, Common.beginMonth(ts));
		assertEquals(1710460800L, Common.midNight(ts));
		assertEquals(1710511200L, Common.startHour(ts));
		assertEquals(1425L, Common.secondsOfHour(ts));
		assertEquals(14 * 3600L + 23 * 60L + 45L, Common.secondsOfDay(ts));
		assertEquals(14 * 86400L + 14 * 3600L + 23 * 60L + 45L, Common.secondsOfMonth(ts));
	}

	@Test
	void utcTimeFormatsSingleAndDoubleDigitDays() {
		// 2024-03-05 07:09:00 UTC = 1709622540
		assertEquals("07:09UTC  5-03-2024", Common.UTCTime(1709622540L));
		// 2024-03-15 14:23:45 UTC = 1710512625
		assertEquals("14:23UTC 15-03-2024", Common.UTCTime(1710512625L));
	}

	@Test
	void daysHandlesLeapYearRulesCorrectly() {
		assertEquals(28, Common.days(2, 2023));
		assertEquals(29, Common.days(2, 2024));
		assertEquals(28, Common.days(2, 1900));
		assertEquals(29, Common.days(2, 2000));
		assertEquals(31, Common.days(1, 2024));
		assertEquals(30, Common.days(4, 2024));
		assertEquals(31, Common.days(8, 2024));
		assertEquals(30, Common.days(9, 2024));
		assertThrows(DateTimeException.class, () -> Common.days(13, 2024));
	}

	@Test
	void minutesAndMain() {
		assertEquals(180, Common.minutes(3));
		PrintStream origOut = System.out;
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try {
			System.setOut(new PrintStream(baos));
			Common.main(new String[]{"17", "8", "2009"});
			Common.main(new String[0]);
		} finally {
			System.setOut(origOut);
		}
		String out = baos.toString();
		assertTrue(out.contains("UTC: 17/08/2009"));
	}

	@Test
	void concurrentCallsAreThreadSafe() throws Exception {
		try (var pool = Executors.newFixedThreadPool(4)) {
			List<Callable<String>> tasks = new ArrayList<>();
			for (int i = 0; i < 100; i++) {
				long ts = 1710512625L + i * 3600L;
				tasks.add(() -> Common.UTCTime(ts) + ":" + Common.midNight(ts));
			}
			List<Future<String>> results = pool.invokeAll(tasks);
			for (Future<String> f : results) {
				assertNotNull(f.get());
			}
		}
	}
}
