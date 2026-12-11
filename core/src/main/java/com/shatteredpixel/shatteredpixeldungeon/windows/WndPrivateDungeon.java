package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.Challenger;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRules;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRun;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingListPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.village.VillageGateway;

import java.util.List;

/**
 * Sealed or Unsealed Private Dungeon. Start Run is locked while Sealed.
 * Continue Run replaces Start Run when this dungeon's save exists.
 */
public class WndPrivateDungeon extends Window {

	private static final int MARGIN = 2;
	private static final int BUTTON_HEIGHT = 18;

	public WndPrivateDungeon(PrivateDungeon dungeon, List<Challenger> challengers, boolean saveExists) {
		int width = PixelScene.landscape() ? 144 : 120;
		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(dungeon.name, 9);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width - 4);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		boolean unsealed = PrivateDungeonRules.isUnsealed(dungeon.state);
		String stateLine = unsealed
				? Messages.get(this, "unsealed_line", dungeon.challengerCount, rankText(dungeon))
				: Messages.get(this, "sealed_line", PrivateDungeonRules.sealedProgress(dungeon.challengerCount));
		RenderedTextBlock state = PixelScene.renderTextBlock(6);
		state.text(stateLine, width);
		state.setPos(0, pos);
		add(state);
		pos = state.bottom() + MARGIN;

		PrivateDungeonRules.RunAction action = PrivateDungeonRules.runAction(dungeon.state, saveExists);
		String runLabel;
		if (action == PrivateDungeonRules.RunAction.CONTINUE) {
			runLabel = Messages.get(this, "continue_run");
		} else if (action == PrivateDungeonRules.RunAction.START) {
			runLabel = Messages.get(this, "start_run");
		} else {
			runLabel = Messages.get(this, "start_locked");
		}
		RedButton run = new RedButton(runLabel) {
			@Override
			protected void onClick() {
				hide();
				PrivateDungeonRun.select(dungeon.id, dungeon.name);
				VillageGateway.beginPrivateDungeonRun();
			}
		};
		run.enable(action != PrivateDungeonRules.RunAction.LOCKED);
		run.setRect(0, pos, width, BUTTON_HEIGHT);
		add(run);
		pos += BUTTON_HEIGHT + MARGIN;

		if (!unsealed && dungeon.dungeonMaster && !PrivateDungeonFlow.ownsMasterKey()) {
			RenderedTextBlock upsell = PixelScene.renderTextBlock(6);
			upsell.text(Messages.get(this, "upsell"), width);
			upsell.setPos(0, pos);
			add(upsell);
			pos = upsell.bottom() + MARGIN;
			RedButton key = new RedButton(Messages.get(WndMasterKey.class, "buy")) {
				@Override
				protected void onClick() {
					hide();
					WndMasterKey.showToUnseal(dungeon.id);
				}
			};
			key.setRect(0, pos, width, BUTTON_HEIGHT);
			add(key);
			pos += BUTTON_HEIGHT + MARGIN;
		}

		RedButton board = new RedButton(Messages.get(this, "leaderboard")) {
			@Override
			protected void onClick() {
				hide();
				WndPrivateLeaderboard.show(dungeon.id, dungeon.name);
			}
		};
		board.setRect(0, pos, width, BUTTON_HEIGHT);
		add(board);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton summons = new RedButton(Messages.get(this, "summons")) {
			@Override
			protected void onClick() {
				hide();
				PrivateDungeonFlow.show(new WndPrivateDungeonShare(dungeon, false));
			}
		};
		summons.setRect(0, pos, width, BUTTON_HEIGHT);
		add(summons);
		pos += BUTTON_HEIGHT + MARGIN;

		if (dungeon.dungeonMaster) {
			RedButton settings = new RedButton(Messages.get(this, "settings")) {
				@Override
				protected void onClick() {
					hide();
					PrivateDungeonFlow.show(new WndDungeonMaster(dungeon, challengers));
				}
			};
			settings.setRect(0, pos, width, BUTTON_HEIGHT);
			add(settings);
			pos += BUTTON_HEIGHT + MARGIN;
		}

		RenderedTextBlock hall = PixelScene.renderTextBlock(
				Messages.get(this, "hall"), 6);
		hall.setPos(0, pos);
		add(hall);
		pos = hall.bottom() + MARGIN;

		ScrollingListPane list = new ScrollingListPane();
		add(list);
		int rows = challengers != null ? challengers.size() : 0;
		if (!unsealed) {
			rows += PrivateDungeonRules.openFreeSeats(dungeon.challengerCount);
		}
		list.setRect(0, pos, width, Math.min(Math.max(rows, 1), 4) * 18);
		if (challengers != null) {
			for (int i = 0; i < challengers.size(); i++) {
				list.addItem(new ScrollingListPane.ListItem(null, null, challengerLabel(challengers.get(i))));
			}
		}
		if (!unsealed) {
			int open = PrivateDungeonRules.openFreeSeats(dungeon.challengerCount);
			for (int i = 0; i < open; i++) {
				list.addItem(new ScrollingListPane.ListItem(null, null, Messages.get(this, "open_slot")));
			}
		}
		pos = list.bottom() + MARGIN;

		RedButton leave = new RedButton(Messages.get(this, "leave")) {
			@Override
			protected void onClick() {
				hide();
				confirmLeave(dungeon, challengers);
			}
		};
		leave.setRect(0, pos, width, BUTTON_HEIGHT);
		add(leave);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton back = new RedButton(Messages.get(this, "back")) {
			@Override
			protected void onClick() {
				hide();
				WndPrivateDungeons.show();
			}
		};
		back.setRect(0, pos, width, BUTTON_HEIGHT);
		add(back);
		pos += BUTTON_HEIGHT;

		resize(width, (int) Math.min(pos, PixelScene.landscape() ? 180 : 220));
	}

	private static String rankText(PrivateDungeon dungeon) {
		if (dungeon.myBestRank > 0) {
			return Messages.get(WndPrivateDungeons.class, "best", dungeon.myBestRank);
		}
		return Messages.get(WndPrivateDungeons.class, "best_none");
	}

	static String challengerLabel(Challenger challenger) {
		StringBuilder depths = new StringBuilder();
		for (int i = 0; i < PrivateDungeonRules.BOSS_DEPTHS.length; i++) {
			int depth = PrivateDungeonRules.BOSS_DEPTHS[i];
			if (i > 0) {
				depths.append(' ');
			}
			if (PrivateDungeonRules.depthHasEcho(challenger.echoDepths, depth)) {
				depths.append(depth);
			} else {
				depths.append('-');
			}
		}
		String role = challenger.isDungeonMaster()
				? Messages.get(WndPrivateDungeon.class, "dungeon_master")
				: Messages.get(WndPrivateDungeon.class, "challenger");
		return Messages.get(WndPrivateDungeon.class, "member", challenger.username, role, depths.toString());
	}

	private void confirmLeave(PrivateDungeon dungeon, List<Challenger> challengers) {
		if (dungeon.dungeonMaster && !PrivateDungeonRules.masterCanLeave(dungeon.challengerCount)) {
			PrivateDungeonFlow.show(new WndError(Messages.get(this, "cannot_leave")));
			return;
		}
		if (!dungeon.dungeonMaster) {
			PrivateDungeonFlow.show(new WndOptions(
					Messages.get(this, "leave_title"),
					Messages.get(this, "leave_body", dungeon.name),
					Messages.get(this, "leave"),
					Messages.get(WndPrivateDungeons.class, "cancel")) {
				@Override
				protected void onSelect(int index) {
					if (index == 0) {
						PrivateDungeonFlow.leave(dungeon, null);
					} else {
						PrivateDungeonFlow.openDungeon(dungeon.id);
					}
				}
			});
			return;
		}
		PrivateDungeonFlow.show(new WndOptions(
				Messages.get(this, "successor_title"),
				Messages.get(this, "successor_body"),
				successorOptions(challengers)) {
			@Override
			protected void onSelect(int index) {
				String[] ids = successorIds(challengers);
				if (index < 0 || index >= ids.length) {
					PrivateDungeonFlow.openDungeon(dungeon.id);
					return;
				}
				PrivateDungeonFlow.leave(dungeon, ids[index]);
			}
		});
	}

	private static String[] successorOptions(List<Challenger> challengers) {
		int count = 0;
		if (challengers != null) {
			for (int i = 0; i < challengers.size(); i++) {
				if (!challengers.get(i).isDungeonMaster()) {
					count++;
				}
			}
		}
		String[] labels = new String[count + 1];
		int n = 0;
		if (challengers != null) {
			for (int i = 0; i < challengers.size(); i++) {
				if (!challengers.get(i).isDungeonMaster()) {
					labels[n++] = challengers.get(i).username;
				}
			}
		}
		labels[n] = Messages.get(WndPrivateDungeons.class, "cancel");
		return labels;
	}

	private static String[] successorIds(List<Challenger> challengers) {
		int count = 0;
		if (challengers != null) {
			for (int i = 0; i < challengers.size(); i++) {
				if (!challengers.get(i).isDungeonMaster()) {
					count++;
				}
			}
		}
		String[] ids = new String[count];
		int n = 0;
		if (challengers != null) {
			for (int i = 0; i < challengers.size(); i++) {
				if (!challengers.get(i).isDungeonMaster()) {
					ids[n++] = challengers.get(i).id;
				}
			}
		}
		return ids;
	}
}
