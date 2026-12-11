package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.DungeonPreview;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRules;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

/** Join preview for a Summons Link or a typed Dungeon Code. */
public class WndJoinPrivateDungeon extends Window {

	private static final int MARGIN = 2;
	private static final int BUTTON_HEIGHT = 18;

	public WndJoinPrivateDungeon(DungeonPreview preview, String code) {
		int width = PixelScene.landscape() ? 144 : 120;
		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(WndPrivateDungeons.class, "preview_title"),
				9);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		String state = PrivateDungeonRules.isUnsealed(preview.state)
				? Messages.get(WndPrivateDungeons.class, "unsealed")
				: Messages.get(WndPrivateDungeons.class, "sealed");
		RenderedTextBlock body = PixelScene.renderTextBlock(6);
		body.text(Messages.get(WndPrivateDungeons.class, "preview_body",
				preview.name,
				preview.masterName,
				preview.challengerCount,
				state), width);
		body.setPos(0, pos);
		add(body);
		pos = body.bottom() + MARGIN * 2;

		RedButton join = new RedButton(Messages.get(WndPrivateDungeons.class, "join_btn")) {
			@Override
			protected void onClick() {
				hide();
				PrivateDungeonFlow.join(code);
			}
		};
		join.setRect(0, pos, width, BUTTON_HEIGHT);
		add(join);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton cancel = new RedButton(Messages.get(WndPrivateDungeons.class, "cancel")) {
			@Override
			protected void onClick() {
				hide();
			}
		};
		cancel.setRect(0, pos, width, BUTTON_HEIGHT);
		add(cancel);
		pos += BUTTON_HEIGHT;

		resize(width, (int) pos);
	}
}
