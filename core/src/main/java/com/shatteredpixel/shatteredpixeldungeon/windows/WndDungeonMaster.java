package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.Challenger;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRules;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

import java.util.List;

/** Dungeon Master controls: reset the Summons Link, kick, transfer. */
public class WndDungeonMaster extends Window {

	private static final int MARGIN = 2;
	private static final int BUTTON_HEIGHT = 16;

	public WndDungeonMaster(PrivateDungeon dungeon, List<Challenger> challengers) {
		int width = PixelScene.landscape() ? 144 : 120;
		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(
				Messages.get(this, "title", dungeon.name), 8);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		RenderedTextBlock link = PixelScene.renderTextBlock(6);
		link.text(Messages.get(this, "link", dungeon.summonsLink, dungeon.dungeonCode), width);
		link.setPos(0, pos);
		add(link);
		pos = link.bottom() + MARGIN;

		RedButton reset = new RedButton(Messages.get(this, "reset")) {
			@Override
			protected void onClick() {
				hide();
				PrivateDungeonFlow.show(new WndOptions(
						Messages.get(WndDungeonMaster.class, "reset_title"),
						Messages.get(WndDungeonMaster.class, "reset_body"),
						Messages.get(WndDungeonMaster.class, "reset"),
						Messages.get(WndPrivateDungeons.class, "cancel")) {
					@Override
					protected void onSelect(int index) {
						if (index == 0) {
							PrivateDungeonFlow.resetSummons(dungeon);
						} else {
							PrivateDungeonFlow.openDungeon(dungeon.id);
						}
					}
				});
			}
		};
		reset.setRect(0, pos, width, BUTTON_HEIGHT);
		add(reset);
		pos += BUTTON_HEIGHT + MARGIN;

		if (challengers != null) {
			for (int i = 0; i < challengers.size(); i++) {
				Challenger challenger = challengers.get(i);
				if (!PrivateDungeonRules.canKick(true, challenger.role)) {
					continue;
				}
				RedButton kick = new RedButton(Messages.get(this, "kick", challenger.username)) {
					@Override
					protected void onClick() {
						hide();
						confirmKick(dungeon, challenger);
					}
				};
				kick.setRect(0, pos, width, BUTTON_HEIGHT);
				add(kick);
				pos += BUTTON_HEIGHT + MARGIN;
			}
		}

		RedButton transfer = new RedButton(Messages.get(this, "transfer")) {
			@Override
			protected void onClick() {
				hide();
				pickSuccessor(dungeon, challengers, false);
			}
		};
		transfer.setRect(0, pos, width, BUTTON_HEIGHT);
		add(transfer);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton close = new RedButton(Messages.get(this, "close")) {
			@Override
			protected void onClick() {
				hide();
				PrivateDungeonFlow.openDungeon(dungeon.id);
			}
		};
		close.setRect(0, pos, width, BUTTON_HEIGHT);
		add(close);
		pos += BUTTON_HEIGHT;

		resize(width, (int) Math.min(pos, 220));
	}

	private static void confirmKick(PrivateDungeon dungeon, Challenger challenger) {
		PrivateDungeonFlow.show(new WndOptions(
				Messages.get(WndDungeonMaster.class, "kick_title", challenger.username),
				Messages.get(WndDungeonMaster.class, "kick_body", challenger.username, dungeon.name),
				Messages.get(WndDungeonMaster.class, "kick_confirm"),
				Messages.get(WndPrivateDungeons.class, "cancel")) {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					PrivateDungeonFlow.kick(dungeon, challenger.id);
				} else {
					PrivateDungeonFlow.openDungeon(dungeon.id);
				}
			}
		});
	}

	static void pickSuccessor(PrivateDungeon dungeon, List<Challenger> challengers, boolean andLeave) {
		int count = 0;
		if (challengers != null) {
			for (int i = 0; i < challengers.size(); i++) {
				if (!challengers.get(i).isDungeonMaster()) {
					count++;
				}
			}
		}
		if (count == 0) {
			PrivateDungeonFlow.show(new WndError(Messages.get(WndPrivateDungeon.class, "cannot_leave")));
			return;
		}
		String[] labels = new String[count + 1];
		String[] ids = new String[count];
		int n = 0;
		for (int i = 0; i < challengers.size(); i++) {
			if (!challengers.get(i).isDungeonMaster()) {
				labels[n] = challengers.get(i).username;
				ids[n] = challengers.get(i).id;
				n++;
			}
		}
		labels[n] = Messages.get(WndPrivateDungeons.class, "cancel");
		PrivateDungeonFlow.show(new WndOptions(
				Messages.get(WndDungeonMaster.class, "transfer_title"),
				Messages.get(WndDungeonMaster.class, andLeave ? "transfer_leave_body" : "transfer_body"),
				labels) {
			@Override
			protected void onSelect(int index) {
				if (index < 0 || index >= ids.length) {
					PrivateDungeonFlow.openDungeon(dungeon.id);
					return;
				}
				if (andLeave) {
					PrivateDungeonFlow.leave(dungeon, ids[index]);
				} else {
					PrivateDungeonFlow.transfer(dungeon, ids[index]);
				}
			}
		});
	}
}
