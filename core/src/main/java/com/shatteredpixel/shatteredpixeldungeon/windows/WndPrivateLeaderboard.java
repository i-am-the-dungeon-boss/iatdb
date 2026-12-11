package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.boss.EchoLeaderboardEntry;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoClient;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingListPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;

import java.util.List;

/**
 * Private Dungeon Leaderboard. Same fight rows as {@link WndLeaderboard}, scoped
 * to this dungeon. No honorable mentions.
 */
public class WndPrivateLeaderboard extends Window {

	private static final int[] DEPTHS = { 5, 10, 15, 20, 25 };
	private static final int MARGIN = 2;

	private final String dungeonId;
	private final String dungeonName;
	private final ScrollingListPane list;
	private int depth = 5;

	public static void show(String dungeonId, String dungeonName) {
		PrivateDungeonFlow.show(new WndPrivateLeaderboard(dungeonId, dungeonName));
	}

	private WndPrivateLeaderboard(String dungeonId, String dungeonName) {
		this.dungeonId = dungeonId;
		this.dungeonName = dungeonName;

		int width = PixelScene.landscape() ? 160 : 120;
		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(
				Messages.get(this, "title", dungeonName), 8);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		float buttonWidth = width / (float) DEPTHS.length;
		for (int i = 0; i < DEPTHS.length; i++) {
			final int bossDepth = DEPTHS[i];
			RedButton tab = new RedButton(Integer.toString(bossDepth), 8) {
				@Override
				protected void onClick() {
					depth = bossDepth;
					load();
				}
			};
			tab.setRect(i * buttonWidth, pos, buttonWidth - 1, 14);
			add(tab);
		}
		pos += 16;

		list = new ScrollingListPane();
		add(list);
		list.setRect(0, pos, width, 90);
		pos = list.bottom() + MARGIN;

		RedButton close = new RedButton(Messages.get(WndDungeonMaster.class, "close")) {
			@Override
			protected void onClick() {
				hide();
				PrivateDungeonFlow.openDungeon(dungeonId);
			}
		};
		close.setRect(0, pos, width, 16);
		add(close);
		pos += 16;

		resize(width, (int) pos);
		load();
	}

	private void load() {
		list.clear();
		list.addTitle(Messages.get(this, "depth", depth));
		final int requested = depth;
		new Thread(() -> {
			try {
				List<EchoLeaderboardEntry> entries = EchoClient.createDefault()
						.fetchLeaderboard(requested, 25, dungeonId);
				Game.runOnRenderThread(() -> {
					if (requested != depth) {
						return;
					}
					list.clear();
					list.addTitle(Messages.get(WndPrivateLeaderboard.class, "depth", requested));
					if (entries.isEmpty()) {
						list.addItem(new ScrollingListPane.ListItem(
								null, null, Messages.get(WndPrivateLeaderboard.class, "empty")));
						return;
					}
					for (int i = 0; i < entries.size(); i++) {
						list.addItem(new ScrollingListPane.ListItem(
								null, null, line(entries.get(i))));
					}
				});
			} catch (Exception e) {
				Game.runOnRenderThread(() -> PrivateDungeonFlow.show(
						new WndError(Messages.get(WndPrivateDungeons.class, "failed"))));
			}
		}, "private-leaderboard").start();
	}

	private static String line(EchoLeaderboardEntry entry) {
		String name = entry.userName.length() > 0 ? entry.userName : entry.playerClass;
		String outcome = entry.bossWin
				? Messages.get(WndLeaderboard.class, "win")
				: Messages.get(WndLeaderboard.class, "loss");
		return Messages.get(WndPrivateLeaderboard.class, "entry",
				entry.rank,
				name,
				entry.playerClass,
				outcome,
				entry.damageDealt,
				entry.damageTaken,
				entry.turns);
	}
}
