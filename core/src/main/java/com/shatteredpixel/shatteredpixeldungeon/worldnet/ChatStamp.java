/*
 * I am the Dungeon Boss
 * Copyright (C) 2026 Dungeon Boss
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.worldnet;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Send time shown beside a line in the world chat log.
 *
 * <p>Numeric and {@link Locale#ROOT}, so the same stamp is readable in every
 * language the game ships. A missing time ({@code <= 0}, the wire default) is
 * blank — the log omits it rather than printing a fake clock.
 */
public final class ChatStamp {

	private ChatStamp() {
	}

	/**
	 * {@code HH:mm} in {@code zone} when that local day is {@code nowMillis}.
	 * {@code MM-dd HH:mm} for an earlier day this year, and {@code yyyy-MM-dd HH:mm}
	 * for another year. Empty when {@code atMillis} was never stored.
	 */
	public static String format(long atMillis, long nowMillis, TimeZone zone) {
		if (atMillis <= 0) {
			return "";
		}
		Calendar at = calendar(atMillis, zone);
		Calendar now = calendar(nowMillis, zone);
		String pattern;
		if (sameDay(at, now)) {
			pattern = "HH:mm";
		} else if (at.get(Calendar.YEAR) == now.get(Calendar.YEAR)) {
			pattern = "MM-dd HH:mm";
		} else {
			pattern = "yyyy-MM-dd HH:mm";
		}
		SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ROOT);
		format.setTimeZone(zone);
		return format.format(new Date(atMillis));
	}

	private static boolean sameDay(Calendar at, Calendar now) {
		return at.get(Calendar.YEAR) == now.get(Calendar.YEAR)
				&& at.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR);
	}

	private static Calendar calendar(long millis, TimeZone zone) {
		Calendar calendar = Calendar.getInstance(zone);
		calendar.setTimeInMillis(millis);
		return calendar;
	}
}
