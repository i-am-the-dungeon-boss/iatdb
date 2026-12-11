/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoPlayMode;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoPlayModePaths;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRun;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.SaveFiles;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

public class GamesInProgress {

	public static final int MAX_SLOTS = HeroClass.values().length;

	// null means we have loaded info and it is empty, no entry means unknown.
	private static HashMap<String, Info> slotStates = new HashMap<>();
	public static int curSlot;

	public static HeroClass selectedClass;
	public static boolean randomizedClass = false;
	public static EchoPlayMode selectedEchoPlayMode = EchoPlayMode.SOLO;

	/**
	 * Menu selection for ranked/solo. Updates run mode so save listing and
	 * loading use the selected mode's folder.
	 */
	public static void selectEchoPlayMode(EchoPlayMode mode) {
		EchoPlayMode allowed = EchoPlayMode.sanitize(mode);
		selectedEchoPlayMode = allowed;
		Dungeon.echoPlayMode = allowed;
		if (allowed != EchoPlayMode.PRIVATE_DUNGEON) {
			PrivateDungeonRun.clearSelection();
		}
		Challenges.clearIfDisallowed(allowed);
		SPDSettings.clearEasyModeIfDisallowed(allowed);
		SPDSettings.clearCustomSeedIfDisallowed(allowed);
		SPDSettings.clearDailyIfDisallowed(allowed);
		clearRandomizeIfDisallowed(allowed);
		if (SPDSettings.easyModeAllowedForPlayMode(allowed)) {
			SPDSettings.applyEasyModeSoloDefaultIfNeeded();
		}
		clearSlotCache();
	}

	public static void applySelectedEchoPlayMode() {
		Dungeon.echoPlayMode = EchoPlayMode.sanitize(selectedEchoPlayMode);
	}

	/** Hero/challenge randomize is only offered / applied in solo echo runs. */
	public static boolean randomizeAllowedForPlayMode(EchoPlayMode mode) {
		return mode == EchoPlayMode.SOLO;
	}

	/** Clears randomized-class flag when the play mode disallows it. */
	public static void clearRandomizeIfDisallowed(EchoPlayMode mode) {
		if (!randomizeAllowedForPlayMode(mode)) {
			randomizedClass = false;
		}
	}

	public static void clearSlotCache() {
		slotStates.clear();
	}

	private static final String GAME_FOLDER = "game%d%s";
	private static final String GAME_FILE = "game.dat";
	private static final String DEPTH_FILE = "depth%d.dat";
	private static final String DEPTH_BRANCH_FILE = "depth%d-branch%d.dat";

	public static boolean gameExists(int slot) {
		return FileUtils.dirExists(gameFolder(slot))
				&& FileUtils.fileLength(gameFile(slot)) > 1;
	}

	public static String gameFolder(int slot) {
		return Messages.format(GAME_FOLDER, slot, EchoPlayModePaths.gameFolderSuffix());
	}

	public static String gameFile(int slot) {
		return gameFolder(slot) + "/" + GAME_FILE;
	}

	public static String depthFile(int slot, int depth, int branch) {
		if (branch == 0) {
			return gameFolder(slot) + "/" + Messages.format(DEPTH_FILE, depth);
		} else {
			return gameFolder(slot) + "/" + Messages.format(DEPTH_BRANCH_FILE, depth, branch);
		}
	}

	public static int firstEmpty() {
		for (int i = 1; i <= MAX_SLOTS; i++) {
			if (check(i) == null)
				return i;
		}
		return -1;
	}

	public static ArrayList<Info> checkAll() {
		ArrayList<Info> result = new ArrayList<>();
		for (int i = 1; i <= MAX_SLOTS; i++) {
			Info curr = check(i);
			if (curr != null)
				result.add(curr);
		}
		switch (SPDSettings.gamesInProgressSort()) {
			case "level":
			default:
				Collections.sort(result, levelComparator);
				break;
			case "last_played":
				Collections.sort(result, lastPlayedComparator);
				break;
		}

		return result;
	}

	public static Info check(int slot) {

		String cacheKey = slotCacheKey(slot);
		if (slotStates.containsKey(cacheKey)) {

			return slotStates.get(cacheKey);

		} else if (!gameExists(slot)) {

			slotStates.put(cacheKey, null);
			return null;

		} else {

			Info info;
			try {

				// slot previews read every save on the title screen, so the checksum
				// verdict is deliberately ignored here; only loading a run acts on it
				Bundle bundle = SaveFiles.readGame(slot).bundle;

				if (bundle.getInt("version") < ShatteredPixelDungeon.v2_5_4) {
					info = null;
				} else {

					info = new Info();
					info.slot = slot;
					Dungeon.preview(info, bundle);
				}

			} catch (IOException e) {
				info = null;
			} catch (Exception e) {
				ShatteredPixelDungeon.reportException(e);
				info = null;
			}

			slotStates.put(cacheKey, info);
			return info;

		}
	}

	private static String slotCacheKey(int slot) {
		return EchoPlayModePaths.gameFolderSuffix() + ":" + slot;
	}

	public static void set(int slot) {
		Info info = new Info();
		info.slot = slot;

		info.lastPlayed = Dungeon.lastPlayed;

		info.depth = Dungeon.depth;
		info.challenges = Dungeon.challenges;

		info.seed = Dungeon.seed;
		info.customSeed = Dungeon.customSeedText;
		info.daily = Dungeon.daily;
		info.dailyReplay = Dungeon.dailyReplay;
		info.easyMode = Dungeon.easyMode;
		info.echoPlayMode = Dungeon.echoPlayMode;

		info.level = Dungeon.hero.lvl;
		info.str = Dungeon.hero.STR;
		info.strBonus = Dungeon.hero.STR() - Dungeon.hero.STR;
		info.exp = Dungeon.hero.exp;
		info.hp = Dungeon.hero.HP;
		info.ht = Dungeon.hero.HT;
		info.shld = Dungeon.hero.shielding();
		info.heroClass = Dungeon.hero.heroClass;
		info.subClass = Dungeon.hero.subClass;
		info.armorTier = Dungeon.hero.tier();

		info.goldCollected = Statistics.goldCollected;
		info.maxDepth = Statistics.deepestFloor;

		slotStates.put(slotCacheKey(slot), info);
	}

	public static void setUnknown(int slot) {
		slotStates.remove(slotCacheKey(slot));
	}

	public static void delete(int slot) {
		slotStates.put(slotCacheKey(slot), null);
	}

	public static class Info {
		public int slot;

		public int depth;
		public int version;
		public int challenges;

		public long seed;
		public String customSeed;
		public boolean daily;
		public boolean dailyReplay;
		public boolean easyMode;
		public EchoPlayMode echoPlayMode = EchoPlayMode.SOLO;
		public long lastPlayed;

		public int level;
		public int str;
		public int strBonus;
		public int exp;
		public int hp;
		public int ht;
		public int shld;
		public HeroClass heroClass;
		public HeroSubClass subClass;
		public int armorTier;

		public int goldCollected;
		public int maxDepth;
	}

	public static final Comparator<GamesInProgress.Info> levelComparator = new Comparator<GamesInProgress.Info>() {
		@Override
		public int compare(GamesInProgress.Info lhs, GamesInProgress.Info rhs) {
			if (rhs.level != lhs.level) {
				return (int) Math.signum(rhs.level - lhs.level);
			} else {
				return lastPlayedComparator.compare(lhs, rhs);
			}
		}
	};

	public static final Comparator<GamesInProgress.Info> lastPlayedComparator = new Comparator<GamesInProgress.Info>() {
		@Override
		public int compare(GamesInProgress.Info lhs, GamesInProgress.Info rhs) {
			return (int) Math.signum(rhs.lastPlayed - lhs.lastPlayed);
		}
	};
}
