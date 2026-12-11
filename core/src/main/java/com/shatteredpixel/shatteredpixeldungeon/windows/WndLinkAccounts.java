package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoClient;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoHttpTransport;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerSession;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.LinkCode;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAuthOutcome;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformSignIn;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;

/**
 * Shows a link code from this account, or redeems one while signing in on
 * Play Games or Steam. One account holds both.
 */
public class WndLinkAccounts extends Window {

	private static final int MARGIN = 2;
	private static final int BUTTON_HEIGHT = 18;

	public static void show() {
		PrivateDungeonFlow.show(new WndLinkAccounts());
	}

	public WndLinkAccounts() {
		int width = PixelScene.landscape() ? 144 : 120;
		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		RenderedTextBlock body = PixelScene.renderTextBlock(6);
		body.text(Messages.get(this, "body", linkedStores()), width);
		body.setPos(0, pos);
		add(body);
		pos = body.bottom() + MARGIN * 2;

		RedButton showCode = new RedButton(Messages.get(this, "show_code")) {
			@Override
			protected void onClick() {
				issue();
			}
		};
		showCode.setRect(0, pos, width, BUTTON_HEIGHT);
		add(showCode);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton enter = new RedButton(Messages.get(this, "enter_code")) {
			@Override
			protected void onClick() {
				hide();
				promptCode();
			}
		};
		enter.setRect(0, pos, width, BUTTON_HEIGHT);
		add(enter);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton close = new RedButton(Messages.get(WndDungeonMaster.class, "close")) {
			@Override
			protected void onClick() {
				hide();
				WndPrivateDungeons.show();
			}
		};
		close.setRect(0, pos, width, BUTTON_HEIGHT);
		add(close);
		pos += BUTTON_HEIGHT;

		resize(width, (int) pos);
	}

	private static String linkedStores() {
		StringBuilder sb = new StringBuilder();
		if (EchoPlayerSession.hasAuthProvider("play_games")) {
			sb.append(Messages.get(WndLinkAccounts.class, "play_games"));
		}
		if (EchoPlayerSession.hasAuthProvider("steam")) {
			if (sb.length() > 0) {
				sb.append(", ");
			}
			sb.append(Messages.get(WndLinkAccounts.class, "steam"));
		}
		if (EchoPlayerSession.hasAuthProvider("device")) {
			if (sb.length() > 0) {
				sb.append(", ");
			}
			sb.append(Messages.get(WndLinkAccounts.class, "device"));
		}
		if (sb.length() == 0) {
			return Messages.get(WndLinkAccounts.class, "none");
		}
		return sb.toString();
	}

	private void issue() {
		new Thread(() -> {
			try {
				LinkCode code = EchoClient.createDefault().issueLinkCode();
				Game.runOnRenderThread(() -> PrivateDungeonFlow.show(new WndMessage(
						Messages.get(WndLinkAccounts.class, "code_body", code.code))));
			} catch (Exception e) {
				Game.runOnRenderThread(() -> PrivateDungeonFlow.show(
						new WndError(Messages.get(WndPrivateDungeons.class, "failed"))));
			}
		}, "link-code").start();
	}

	private void promptCode() {
		PlatformSignIn signIn = PlatformAccounts.signIn;
		if (signIn == null || !signIn.available()) {
			PrivateDungeonFlow.show(new WndError(Messages.get(this, "sign_in_unavailable")));
			return;
		}
		PrivateDungeonFlow.show(new WndTextInput(
				Messages.get(this, "enter_title"),
				Messages.get(this, "enter_body"),
				"",
				8,
				false,
				Messages.get(this, "redeem"),
				Messages.get(WndPrivateDungeons.class, "cancel")) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) {
					WndLinkAccounts.show();
					return;
				}
				String code = text != null ? text.trim() : "";
				if (code.isEmpty()) {
					PrivateDungeonFlow.show(new WndError(Messages.get(WndLinkAccounts.class, "code_empty")));
					return;
				}
				redeem(code);
			}
		});
	}

	private void redeem(String code) {
		PlatformSignIn signIn = PlatformAccounts.signIn;
		signIn.requestInteractiveCredential(new PlatformSignIn.CredentialCallback() {
			@Override
			public void onCredential(String credential) {
				new Thread(() -> {
					PlatformAuthOutcome outcome = com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerAuth
							.completePlatformSignIn(
									EchoClient.createDefault(), signIn.provider(), credential, null, code);
					Game.runOnRenderThread(() -> present(outcome));
				}, "link-redeem").start();
			}

			@Override
			public void onUnavailable() {
				Game.runOnRenderThread(() -> PrivateDungeonFlow.show(
						new WndError(Messages.get(WndLinkAccounts.class, "sign_in_unavailable"))));
			}
		});
	}

	private static void present(PlatformAuthOutcome outcome) {
		if (outcome.kind == PlatformAuthOutcome.Kind.OK) {
			PrivateDungeonFlow.show(new WndMessage(Messages.get(WndLinkAccounts.class, "linked")));
			return;
		}
		if (outcome.kind == PlatformAuthOutcome.Kind.CONFLICT) {
			PlatformSignInPrompts.showConflict(outcome.provider);
			return;
		}
		if (outcome.kind == PlatformAuthOutcome.Kind.USERNAME_REQUIRED
				|| outcome.kind == PlatformAuthOutcome.Kind.USERNAME_TAKEN) {
			PlatformSignInPrompts.presentIfNeeded(null);
			return;
		}
		String message = Messages.get(WndPrivateDungeons.class, "failed");
		if (outcome.failure != null && outcome.failure.isLinkCodeInvalid()) {
			message = Messages.get(WndLinkAccounts.class, "code_invalid");
		}
		PrivateDungeonFlow.show(new WndError(message));
	}
}
