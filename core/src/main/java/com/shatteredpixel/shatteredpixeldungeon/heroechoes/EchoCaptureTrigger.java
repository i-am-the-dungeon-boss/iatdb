package com.shatteredpixel.shatteredpixeldungeon.heroechoes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.boss.EchoFightRecorder;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.boss.EchoLeaderboardStorage;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.debug.EchoSnapshotDebug;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoOnlineSync;
import com.watabou.noosa.Game;

/**
 * Decides when a boss victory should persist a hero echo and performs the save.
 */
public final class EchoCaptureTrigger {

	private EchoCaptureTrigger() {
	}

	public static boolean shouldCapture(int depth, boolean heroAlive) {
		// a run loaded from modified save data records nothing at all — not online, and
		// not locally either. The boss fight itself resolves as usual.
		return heroAlive
				&& !Dungeon.currentRunModified()
				&& com.shatteredpixel.shatteredpixeldungeon.levels.EchoReplacementDecider.isBossDepth(depth);
	}

	/** Called from boss {@code die()} when the player wins on a boss floor. */
	public static void onBossDefeated() {
		captureBossVictory(
				Dungeon.hero,
				Dungeon.depth,
				new EchoStorage());
		recordDefaultBossKillLeaderboard(
				Dungeon.hero,
				Dungeon.depth,
				new EchoLeaderboardStorage());
	}

	/**
	 * Solo/local leaderboard entry for defeating the regional default boss.
	 * Echo-boss kills are recorded by {@code EchoBoss} with fight stats instead.
	 */
	public static void recordDefaultBossKillLeaderboard(Hero hero, int depth, EchoLeaderboardStorage storage) {
		if (Dungeon.isEchoBossActive()) {
			return;
		}
		if (!shouldCapture(depth, hero != null && hero.isAlive()) || storage == null) {
			return;
		}
		new EchoFightRecorder(storage).recordBossDefeat(
				null,
				depth,
				hero.heroClass,
				Game.version);
	}

	public static void captureBossVictory(Hero hero, int depth, EchoStorage storage) {
		if (!shouldCapture(depth, hero != null && hero.isAlive())) {
			return;
		}
		if (storage == null) {
			return;
		}
		Echo echo = Echo.fromHero(
				hero,
				depth,
				Game.version,
				Dungeon.seed);
		EchoSnapshotDebug.applyIfEnabled(echo);
		if (Dungeon.echoPlayMode == EchoPlayMode.RANKED
				|| Dungeon.echoPlayMode == EchoPlayMode.PRIVATE_DUNGEON) {
			EchoOnlineSync.instance().uploadEchoAsync(echo);
		} else {
			storage.save(echo);
		}
	}

	public static void saveEcho(Echo echo, int depth, EchoStorage storage) {
		if (!shouldCapture(depth, echo != null) || storage == null || echo == null) {
			return;
		}
		echo.depth = depth;
		storage.save(echo);
	}
}
