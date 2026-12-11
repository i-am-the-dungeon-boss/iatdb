package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoClient;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerAuth;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAuthOutcome;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.watabou.noosa.Game;
import com.watabou.utils.Strings;

/**
 * Username and link-conflict prompts that follow a silent store sign-in.
 */
public final class PlatformSignInPrompts {

	private PlatformSignInPrompts() {
	}

	public static void presentIfNeeded(Runnable after) {
		if (PlatformAccounts.pendingUsername && !Strings.isBlank(PlatformAccounts.pendingCredential)) {
			boolean taken = false;
			promptUsername(taken, after);
			return;
		}
		if (!Strings.isBlank(PlatformAccounts.pendingConflictProvider)) {
			String provider = PlatformAccounts.pendingConflictProvider;
			PlatformAccounts.pendingConflictProvider = null;
			showConflict(provider);
		}
		if (after != null) {
			after.run();
		}
	}

	public static void showConflict(String provider) {
		PrivateDungeonFlow.show(new WndOptions(
				Messages.get(WndLinkAccounts.class, "conflict_title"),
				Messages.get(WndLinkAccounts.class, "conflict_body", PrivateDungeonFlow.providerName(provider)),
				Messages.get(WndLinkAccounts.class, "open_link"),
				Messages.get(WndPrivateDungeons.class, "cancel")) {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					WndLinkAccounts.show();
				}
			}
		});
	}

	private static void promptUsername(boolean taken, Runnable after) {
		String error = taken ? Messages.get(TitleScene.class, "auth_username_taken") : null;
		PrivateDungeonFlow.show(new WndTextInput(
				Messages.get(TitleScene.class, "auth_title"),
				Messages.get(TitleScene.class, "auth_body"),
				EchoPlayerAuth.preferredUsername(),
				32,
				false,
				Messages.get(TitleScene.class, "auth_ok"),
				Messages.get(TitleScene.class, "auth_cancel"),
				error,
				false) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) {
					PlatformAccounts.pendingCredential = null;
					PlatformAccounts.pendingUsername = false;
					if (after != null) {
						after.run();
					}
					return;
				}
				String name = text != null ? text.trim() : "";
				if (name.isEmpty()) {
					promptUsername(false, after);
					return;
				}
				SPDSettings.playerName(name);
				String credential = PlatformAccounts.pendingCredential;
				String provider = PlatformAccounts.pendingProvider;
				new Thread(() -> {
					PlatformAuthOutcome outcome = EchoPlayerAuth.completePlatformSignIn(
							EchoClient.createDefault(), provider, credential, name, null);
					Game.runOnRenderThread(() -> {
						if (outcome.kind == PlatformAuthOutcome.Kind.OK) {
							if (after != null) {
								after.run();
							}
							return;
						}
						if (outcome.kind == PlatformAuthOutcome.Kind.USERNAME_TAKEN
								|| outcome.kind == PlatformAuthOutcome.Kind.USERNAME_REQUIRED) {
							promptUsername(outcome.kind == PlatformAuthOutcome.Kind.USERNAME_TAKEN, after);
							return;
						}
						if (outcome.kind == PlatformAuthOutcome.Kind.CONFLICT) {
							showConflict(outcome.provider);
						}
						if (after != null) {
							after.run();
						}
					});
				}, "platform-username").start();
			}
		});
	}
}
