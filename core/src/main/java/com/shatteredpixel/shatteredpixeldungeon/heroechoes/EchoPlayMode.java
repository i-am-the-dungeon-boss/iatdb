package com.shatteredpixel.shatteredpixeldungeon.heroechoes;

import com.shatteredpixel.shatteredpixeldungeon.DebugSettings;

/**
 * How hero echoes are sourced for a run.
 */
public enum EchoPlayMode {
	RANKED, SOLO,
	/** A Private Dungeon's Hall of Echoes and Leaderboard. One save per dungeon id. */
	PRIVATE_DUNGEON,
	/** Sandbox arena — debug builds only; never for release. */
	DEBUG;

	/** False for {@link #DEBUG} outside {@link DebugSettings#isDebugBuild()}. */
	public static boolean isAllowed(EchoPlayMode mode) {
		if (mode == null) {
			return false;
		}
		if (mode == DEBUG) {
			return DebugSettings.isDebugBuild();
		}
		return true;
	}

	/**
	 * Coerces null / disallowed modes (e.g. DEBUG in release) to {@link #SOLO}.
	 */
	public static EchoPlayMode sanitize(EchoPlayMode mode) {
		if (mode == null) {
			return SOLO;
		}
		return isAllowed(mode) ? mode : SOLO;
	}
}
