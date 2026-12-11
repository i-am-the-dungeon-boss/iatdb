package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRules;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingListPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

import java.util.List;

/** My Private Dungeons: the list, create, and join-by-code entry. */
public class WndPrivateDungeons extends Window {

	private static final int MARGIN = 2;
	private static final int BUTTON_HEIGHT = 18;

	public static void show() {
		PrivateDungeonFlow.openList();
	}

	public WndPrivateDungeons(List<PrivateDungeon> dungeons) {
		int width = PixelScene.landscape() ? 144 : 120;
		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		if (dungeons == null || dungeons.isEmpty()) {
			RenderedTextBlock empty = PixelScene.renderTextBlock(6);
			empty.text(Messages.get(this, "empty"), width);
			empty.setPos(0, pos);
			add(empty);
			pos = empty.bottom() + MARGIN;
		} else {
			ScrollingListPane list = new ScrollingListPane();
			add(list);
			int shown = Math.min(dungeons.size(), 4);
			list.setRect(0, pos, width, shown * 20);
			for (int i = 0; i < dungeons.size(); i++) {
				list.addItem(new DungeonRow(dungeons.get(i)));
			}
			pos = list.bottom() + MARGIN;
		}

		RedButton create = new RedButton(Messages.get(this, "create")) {
			@Override
			protected void onClick() {
				hide();
				promptName();
			}
		};
		create.setRect(0, pos, width, BUTTON_HEIGHT);
		add(create);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton join = new RedButton(Messages.get(this, "join")) {
			@Override
			protected void onClick() {
				hide();
				promptCode();
			}
		};
		join.setRect(0, pos, width, BUTTON_HEIGHT);
		add(join);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton link = new RedButton(Messages.get(this, "link")) {
			@Override
			protected void onClick() {
				hide();
				WndLinkAccounts.show();
			}
		};
		link.setRect(0, pos, width, BUTTON_HEIGHT);
		add(link);
		pos += BUTTON_HEIGHT + MARGIN;

		resize(width, (int) pos);
	}

	private void promptName() {
		PrivateDungeonFlow.show(new WndTextInput(
				Messages.get(WndPrivateDungeons.class, "create_title"),
				Messages.get(WndPrivateDungeons.class, "create_body"),
				"",
				32,
				false,
				Messages.get(WndPrivateDungeons.class, "create_ok"),
				Messages.get(WndPrivateDungeons.class, "cancel")) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) {
					WndPrivateDungeons.show();
					return;
				}
				String name = text != null ? text.trim() : "";
				if (name.isEmpty()) {
					PrivateDungeonFlow.show(new WndError(Messages.get(WndPrivateDungeons.class, "name_empty")));
					return;
				}
				PrivateDungeonFlow.create(name);
			}
		});
	}

	private void promptCode() {
		PrivateDungeonFlow.show(new WndTextInput(
				Messages.get(WndPrivateDungeons.class, "code_title"),
				Messages.get(WndPrivateDungeons.class, "code_body"),
				"",
				16,
				false,
				Messages.get(WndPrivateDungeons.class, "find"),
				Messages.get(WndPrivateDungeons.class, "cancel")) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) {
					WndPrivateDungeons.show();
					return;
				}
				PrivateDungeonFlow.previewCode(text);
			}
		});
	}

	private static String rowLabel(PrivateDungeon dungeon) {
		String state = PrivateDungeonRules.isUnsealed(dungeon.state)
				? Messages.get(WndPrivateDungeons.class, "unsealed")
				: Messages.get(WndPrivateDungeons.class, "sealed");
		String rank = dungeon.myBestRank > 0
				? Messages.get(WndPrivateDungeons.class, "best", dungeon.myBestRank)
				: Messages.get(WndPrivateDungeons.class, "best_none");
		return Messages.get(WndPrivateDungeons.class, "row",
				dungeon.name, state, dungeon.challengerCount, rank);
	}

	private static class DungeonRow extends ScrollingListPane.ListItem {

		private final PrivateDungeon dungeon;

		DungeonRow(PrivateDungeon dungeon) {
			super(null, null, rowLabel(dungeon));
			this.dungeon = dungeon;
		}

		@Override
		public boolean onClick(float x, float y) {
			if (!inside(x, y)) {
				return false;
			}
			PrivateDungeonFlow.openDungeon(dungeon.id);
			return true;
		}
	}
}
