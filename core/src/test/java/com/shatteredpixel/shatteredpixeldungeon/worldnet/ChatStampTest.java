package com.shatteredpixel.shatteredpixeldungeon.worldnet;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Calendar;
import java.util.TimeZone;

@DisplayName("World chat log timestamps")
class ChatStampTest {

	private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

	@Test
	@DisplayName("same local day is a 24-hour clock")
	void sameDayIsHourAndMinute() {
		long at = utc(2026, 12, 11, 14, 32);
		long now = utc(2026, 12, 11, 18, 0);

		Assertions.assertThat(ChatStamp.format(at, now, UTC)).isEqualTo("14:32");
	}

	@Test
	@DisplayName("a previous day in the same year includes the date")
	void previousDayIncludesDate() {
		long at = utc(2026, 12, 10, 14, 32);
		long now = utc(2026, 12, 11, 18, 0);

		Assertions.assertThat(ChatStamp.format(at, now, UTC)).isEqualTo("12-10 14:32");
	}

	@Test
	@DisplayName("a previous year includes the year")
	void previousYearIncludesYear() {
		long at = utc(2025, 12, 11, 14, 32);
		long now = utc(2026, 12, 11, 18, 0);

		Assertions.assertThat(ChatStamp.format(at, now, UTC)).isEqualTo("2025-12-11 14:32");
	}

	@Test
	@DisplayName("uses the zone it is given")
	void usesTheGivenZone() {
		long at = utc(2026, 12, 11, 14, 32);
		long now = utc(2026, 12, 11, 18, 0);

		Assertions.assertThat(ChatStamp.format(at, now, TimeZone.getTimeZone("America/New_York")))
				.isEqualTo("09:32");
	}

	@Test
	@DisplayName("a missing send time is blank")
	void missingTimeIsBlank() {
		long now = utc(2026, 12, 11, 18, 0);

		Assertions.assertThat(ChatStamp.format(0L, now, UTC)).isEmpty();
		Assertions.assertThat(ChatStamp.format(-1L, now, UTC)).isEmpty();
	}

	private static long utc(int year, int month, int day, int hour, int minute) {
		Calendar calendar = Calendar.getInstance(UTC);
		calendar.clear();
		calendar.set(year, month - 1, day, hour, minute, 0);
		return calendar.getTimeInMillis();
	}
}
