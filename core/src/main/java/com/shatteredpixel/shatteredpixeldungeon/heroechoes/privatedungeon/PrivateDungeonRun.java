package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoPlayMode;

/**
 * The one local save for a Private Dungeon. The folder is keyed by the dungeon
 * id, so it never shares a slot with Solo, Ranked, or another Private Dungeon.
 */
public final class PrivateDungeonRun {

	/** The only slot a Private Dungeon uses. */
	public static final int SLOT = 1;

	private static String dungeonId = "";
	private static String dungeonName = "";

	private PrivateDungeonRun() {
	}

	public static String id() {
		return dungeonId;
	}

	public static String name() {
		return dungeonName;
	}

	public static void select(String id) {
		select(id, dungeonName);
	}

	public static void select(String id, String name) {
		dungeonId = sanitizeId(id);
		dungeonName = name != null ? name : "";
		Dungeon.privateDungeonId = dungeonId;
	}

	public static void clearSelection() {
		dungeonId = "";
		dungeonName = "";
		Dungeon.privateDungeonId = "";
	}

	public static void resetForTests() {
		clearSelection();
	}

	/**
	 * Suffix appended to {@code game1}. Empty selection uses {@code none} so a
	 * forgotten id cannot land in the Solo or Ranked folder.
	 */
	public static String folderSuffix() {
		String id = dungeonId.isEmpty() ? "none" : dungeonId;
		return "-pd-" + id;
	}

	public static boolean hasSave(String id) {
		String previousId = dungeonId;
		String previousName = dungeonName;
		EchoPlayMode previousMode = Dungeon.echoPlayMode;
		try {
			select(id, previousName);
			Dungeon.echoPlayMode = EchoPlayMode.PRIVATE_DUNGEON;
			return GamesInProgress.gameExists(SLOT);
		} finally {
			dungeonId = previousId;
			dungeonName = previousName;
			Dungeon.privateDungeonId = previousId;
			Dungeon.echoPlayMode = previousMode;
		}
	}

	static String sanitizeId(String id) {
		if (id == null || id.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		int limit = Math.min(id.length(), 64);
		for (int i = 0; i < limit; i++) {
			char c = id.charAt(i);
			boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
			if (ok) {
				sb.append(c);
			}
		}
		return sb.toString();
	}
}
