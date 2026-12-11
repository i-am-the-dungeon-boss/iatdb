package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoBackendProbe;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerAuthGate;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.SummonsInbox;
import com.shatteredpixel.shatteredpixeldungeon.levels.VillageLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;

/**
 * Opens the join preview for a Summons Link. A link that arrives during a run
 * waits until the player is on the title screen or in the village.
 */
public final class PrivateDungeonDeepLink {

	private PrivateDungeonDeepLink() {
	}

	public static void presentPending() {
		if (SummonsInbox.peek().isEmpty()) {
			return;
		}
		if (!EchoBackendProbe.isOnlineReady()) {
			return;
		}
		if (Game.scene() instanceof GameScene
				&& Dungeon.level != null
				&& !(Dungeon.level instanceof VillageLevel)) {
			return;
		}
		String code = SummonsInbox.take();
		if (code.isEmpty()) {
			return;
		}
		EchoPlayerAuthGate.ensureReadyThen(() -> PrivateDungeonFlow.previewCode(code));
	}
}
