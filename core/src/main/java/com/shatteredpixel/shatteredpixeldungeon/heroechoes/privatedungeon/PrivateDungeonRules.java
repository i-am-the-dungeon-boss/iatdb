package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

/**
 * Seat and run rules the Private Dungeon screen decides locally. The server
 * remains the authority on join and Unseal; these answers only choose which
 * prompt to show.
 */
public final class PrivateDungeonRules {

	/** Free Challengers besides the Dungeon Master before a Key Seat is required. */
	public static final int FREE_CHALLENGERS = 4;

	public static final int[] BOSS_DEPTHS = { 5, 10, 15, 20, 25 };

	public enum RunAction {
		/** Unsealed, no save for this Private Dungeon. */
		START,
		/** Unsealed, and this Private Dungeon's one save is in progress. */
		CONTINUE,
		/** Sealed. Runs wait until the Private Dungeon is Unsealed. */
		LOCKED
	}

	private PrivateDungeonRules() {
	}

	public static boolean isUnsealed(String state) {
		return "unsealed".equals(state);
	}

	public static boolean canStartRun(String state) {
		return isUnsealed(state);
	}

	/** Challengers who joined, not counting the Dungeon Master. */
	public static int challengersJoined(int challengerCount) {
		return Math.max(0, challengerCount - 1);
	}

	/**
	 * {@code joined/4} for the Sealed progress line. Caps at 4 so a dungeon
	 * that is still Sealed past the free seats does not read as 5/4.
	 */
	public static String sealedProgress(int challengerCount) {
		int joined = challengersJoined(challengerCount);
		if (joined > FREE_CHALLENGERS) {
			joined = FREE_CHALLENGERS;
		}
		return joined + "/" + FREE_CHALLENGERS;
	}

	public static int openFreeSeats(int challengerCount) {
		int remaining = FREE_CHALLENGERS - challengersJoined(challengerCount);
		return Math.max(0, remaining);
	}

	public static RunAction runAction(String state, boolean saveExists) {
		if (!canStartRun(state)) {
			return RunAction.LOCKED;
		}
		return saveExists ? RunAction.CONTINUE : RunAction.START;
	}

	/** The preview flag already includes whether this account owns the Master Key. */
	public static boolean showKeySeatPrompt(boolean joinRequiresMasterKey) {
		return joinRequiresMasterKey;
	}

	/** A Dungeon Master who is the only player cannot leave. Successor-less leave is out of scope. */
	public static boolean masterCanLeave(int challengerCount) {
		return challengerCount >= 2;
	}

	public static boolean canKick(boolean viewerIsMaster, String targetRole) {
		return viewerIsMaster && targetRole != null && !"dungeon_master".equals(targetRole);
	}

	public static boolean depthHasEcho(int[] echoDepths, int depth) {
		if (echoDepths == null) {
			return false;
		}
		for (int i = 0; i < echoDepths.length; i++) {
			if (echoDepths[i] == depth) {
				return true;
			}
		}
		return false;
	}
}
