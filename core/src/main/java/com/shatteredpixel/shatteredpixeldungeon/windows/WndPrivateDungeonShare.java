package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;

/** Summons Link and Dungeon Code after create or after a reset. */
public class WndPrivateDungeonShare extends Window {

	private static final int MARGIN = 2;
	private static final int BUTTON_HEIGHT = 18;

	public WndPrivateDungeonShare(PrivateDungeon dungeon, boolean justCreated) {
		int width = PixelScene.landscape() ? 144 : 120;
		float pos = MARGIN;

		String titleKey = justCreated ? "created_title" : "reset_title";
		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(WndPrivateDungeons.class, titleKey), 9);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		RenderedTextBlock body = PixelScene.renderTextBlock(6);
		body.text(Messages.get(WndPrivateDungeons.class, "share_body",
				dungeon.name != null ? dungeon.name : "",
				dungeon.summonsLink,
				dungeon.dungeonCode), width);
		body.setPos(0, pos);
		add(body);
		pos = body.bottom() + MARGIN * 2;

		RedButton copy = new RedButton(Messages.get(WndPrivateDungeons.class, "copy_link")) {
			@Override
			protected void onClick() {
				if (Game.platform != null && Game.platform.copyToClipboard(dungeon.summonsLink)) {
					PrivateDungeonFlow.show(new WndMessage(Messages.get(WndPrivateDungeons.class, "copied")));
				}
			}
		};
		copy.setRect(0, pos, width, BUTTON_HEIGHT);
		add(copy);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton share = new RedButton(Messages.get(WndPrivateDungeons.class, "share")) {
			@Override
			protected void onClick() {
				if (Game.platform != null) {
					Game.platform.shareText(
							Messages.get(WndPrivateDungeons.class, "share_title", dungeon.name),
							dungeon.summonsLink + "\n" + Messages.get(WndPrivateDungeons.class, "code")
									+ " " + dungeon.dungeonCode);
				}
			}
		};
		share.setRect(0, pos, width, BUTTON_HEIGHT);
		add(share);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton open = new RedButton(Messages.get(WndPrivateDungeons.class, "open")) {
			@Override
			protected void onClick() {
				hide();
				PrivateDungeonFlow.openDungeon(dungeon.id);
			}
		};
		open.setRect(0, pos, width, BUTTON_HEIGHT);
		add(open);
		pos += BUTTON_HEIGHT;

		resize(width, (int) pos);
	}
}
