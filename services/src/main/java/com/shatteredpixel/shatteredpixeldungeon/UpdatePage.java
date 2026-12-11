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

package com.shatteredpixel.shatteredpixeldungeon;

/**
 * Where the forced-update button sends this install.
 *
 * <p>Play is the Android installer package {@code com.android.vending}. Steam is
 * the {@code SteamAppId} the Steam client puts in the environment when it
 * launches the game — {@code 5307440} is the demo that ships today,
 * {@code 5020980} is the full game. Anything else (dev desktop, sideload, iOS,
 * an unknown app id) keeps the GitHub latest-release page.
 */
public final class UpdatePage {

	private static final String PLAY_INSTALLER = "com.android.vending";
	private static final String STEAM_DEMO_APP = "5307440";
	private static final String STEAM_FULL_APP = "5020980";

	private UpdatePage() {
	}

	public static String forLaunch(String installerPackage, String steamAppId) {
		if (PLAY_INSTALLER.equals(installerPackage)) {
			return "https://play.google.com/store/apps/details?id=com.dungeonboss.iatdb";
		}
		String appId = steamAppId == null ? "" : steamAppId.trim();
		if (STEAM_DEMO_APP.equals(appId)) {
			return "https://store.steampowered.com/app/5307440";
		}
		if (STEAM_FULL_APP.equals(appId)) {
			return "https://store.steampowered.com/app/5020980";
		}
		return ProjectLinks.LATEST_RELEASE_URL;
	}
}
