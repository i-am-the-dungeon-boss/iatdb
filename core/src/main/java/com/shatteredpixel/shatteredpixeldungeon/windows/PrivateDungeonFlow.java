package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.ApiFailure;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoHttpTransport;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerSession;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.Challenger;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.DungeonPreview;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.MasterKeyOffer;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonClient;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRules;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRun;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.SummonsLink;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;

import java.util.List;

/**
 * Network and navigation for the Private Dungeon screens. Windows stay on the
 * render thread; this class does the HTTP off-thread and hops back.
 */
public final class PrivateDungeonFlow {

	private PrivateDungeonFlow() {
	}

	public static void show(Window window) {
		if (Game.scene() instanceof GameScene) {
			GameScene.show(window);
		} else if (Game.scene() != null) {
			Game.scene().add(window);
		}
	}

	public static void openList() {
		inBackground(() -> {
			List<PrivateDungeon> dungeons = client().list();
			onRender(() -> show(new WndPrivateDungeons(dungeons)));
		});
	}

	public static void create(String name) {
		inBackground(() -> {
			PrivateDungeon dungeon = client().create(name);
			onRender(() -> show(new WndPrivateDungeonShare(dungeon, true)));
		});
	}

	public static void openDungeon(String id) {
		inBackground(() -> {
			PrivateDungeonClient api = client();
			PrivateDungeon dungeon = api.get(id);
			List<Challenger> challengers = api.challengers(id);
			boolean save = PrivateDungeonRun.hasSave(dungeon.id);
			onRender(() -> show(new WndPrivateDungeon(dungeon, challengers, save)));
		});
	}

	public static void previewCode(String raw) {
		String code = SummonsLink.codeFrom(raw);
		if (code.isEmpty()) {
			code = SummonsLink.normalizeCode(raw);
		}
		if (code.isEmpty()) {
			show(new WndError(Messages.get(WndPrivateDungeons.class, "code_empty")));
			return;
		}
		final String lookup = code;
		inBackground(() -> {
			try {
				DungeonPreview preview = client().preview(lookup);
				onRender(() -> presentPreview(preview, lookup));
			} catch (EchoHttpTransport.HttpException e) {
				ApiFailure failure = ApiFailure.from(e);
				onRender(() -> show(new WndError(failureMessage(failure))));
			}
		});
	}

	public static void presentPreview(DungeonPreview preview, String code) {
		if (preview.alreadyMember) {
			openDungeon(preview.id);
			return;
		}
		if (PrivateDungeonRules.showKeySeatPrompt(preview.joinRequiresMasterKey)) {
			WndMasterKey.showForJoin(preview, code);
			return;
		}
		show(new WndJoinPrivateDungeon(preview, code));
	}

	public static void join(String code) {
		inBackground(() -> {
			try {
				PrivateDungeon dungeon = client().join(code);
				final String id = dungeon.id;
				onRender(() -> openDungeon(id));
			} catch (EchoHttpTransport.HttpException e) {
				ApiFailure failure = ApiFailure.from(e);
				if ("master_key_required".equals(failure.code)) {
					onRender(() -> previewCode(code));
					return;
				}
				onRender(() -> show(new WndError(failureMessage(failure))));
			}
		});
	}

	public static void leave(PrivateDungeon dungeon, String successorId) {
		inBackground(() -> {
			client().leave(dungeon.id, successorId);
			onRender(PrivateDungeonFlow::openList);
		});
	}

	public static void kick(PrivateDungeon dungeon, String playerId) {
		inBackground(() -> {
			client().kick(dungeon.id, playerId);
			final String id = dungeon.id;
			onRender(() -> openDungeon(id));
		});
	}

	public static void transfer(PrivateDungeon dungeon, String playerId) {
		inBackground(() -> {
			client().transfer(dungeon.id, playerId);
			final String id = dungeon.id;
			onRender(() -> openDungeon(id));
		});
	}

	public static void resetSummons(PrivateDungeon dungeon) {
		inBackground(() -> {
			PrivateDungeon rotated = client().resetSummons(dungeon.id);
			rotated.name = dungeon.name;
			onRender(() -> show(new WndPrivateDungeonShare(rotated, false)));
		});
	}

	public static void loadMasterKey(MasterKeyCallback callback) {
		inBackground(() -> {
			MasterKeyOffer offer = client().masterKeyOffer();
			onRender(() -> callback.onOffer(offer));
		});
	}

	public static String failureMessage(ApiFailure failure) {
		if (failure == null) {
			return Messages.get(WndPrivateDungeons.class, "failed");
		}
		if ("private_dungeon_not_found".equals(failure.code)) {
			return Messages.get(WndPrivateDungeons.class, "not_found");
		}
		if ("master_key_required".equals(failure.code)) {
			return Messages.get(WndMasterKey.class, "key_seat_body");
		}
		if ("dungeon_sealed".equals(failure.code)) {
			return Messages.get(WndPrivateDungeon.class, "sealed_runs");
		}
		if ("dungeon_master_cannot_leave".equals(failure.code)) {
			return Messages.get(WndPrivateDungeon.class, "cannot_leave");
		}
		if ("not_dungeon_master".equals(failure.code)) {
			return Messages.get(WndDungeonMaster.class, "not_master");
		}
		if ("not_a_challenger".equals(failure.code)) {
			return Messages.get(WndPrivateDungeons.class, "not_member");
		}
		if (failure.status == 503) {
			return Messages.get(WndMasterKey.class, "not_configured");
		}
		if (failure.status == 422 && failure.message.length() > 0) {
			return failure.message;
		}
		return Messages.get(WndPrivateDungeons.class, "failed");
	}

	public static String providerName(String provider) {
		if ("steam".equals(provider)) {
			return Messages.get(WndLinkAccounts.class, "steam");
		}
		return Messages.get(WndLinkAccounts.class, "play_games");
	}

	private static PrivateDungeonClient client() {
		return PrivateDungeonClient.createDefault();
	}

	private interface Background {
		void run() throws Exception;
	}

	private static void inBackground(Background work) {
		new Thread(() -> {
			try {
				work.run();
			} catch (EchoHttpTransport.HttpException e) {
				ApiFailure failure = ApiFailure.from(e);
				onRender(() -> show(new WndError(failureMessage(failure))));
			} catch (Exception e) {
				onRender(() -> show(new WndError(Messages.get(WndPrivateDungeons.class, "failed"))));
			}
		}, "private-dungeon").start();
	}

	private static void onRender(Runnable action) {
		Game.runOnRenderThread(new com.watabou.utils.Callback() {
			@Override
			public void call() {
				action.run();
			}
		});
	}

	public interface MasterKeyCallback {
		void onOffer(MasterKeyOffer offer);
	}

	/** True when this account's cached Master Key flag says it is owned. */
	public static boolean ownsMasterKey() {
		return EchoPlayerSession.masterKey();
	}
}
