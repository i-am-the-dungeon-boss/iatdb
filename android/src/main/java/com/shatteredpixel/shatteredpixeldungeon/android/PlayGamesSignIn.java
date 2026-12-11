package com.shatteredpixel.shatteredpixeldungeon.android;

import android.app.Activity;

import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.PlayGamesSdk;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformSignIn;

/**
 * Play Games Services v2. Silent launch only uses an existing sign-in.
 * {@code requestServerSideAccess} yields the code posted to
 * {@code POST /v1/auth/play-games}. Absent app id or OAuth client id leaves
 * device auth in place.
 */
public final class PlayGamesSignIn implements PlatformSignIn {

	private final Activity activity;
	private final String oauthClientId;

	private PlayGamesSignIn(Activity activity, String oauthClientId) {
		this.activity = activity;
		this.oauthClientId = oauthClientId;
	}

	public static void install(Activity activity) {
		String appId = BuildConfig.PLAY_GAMES_APP_ID;
		String clientId = BuildConfig.PLAY_GAMES_OAUTH_CLIENT_ID;
		if (appId == null || appId.trim().isEmpty() || clientId == null || clientId.trim().isEmpty()) {
			return;
		}
		try {
			PlayGamesSdk.initialize(activity);
			PlatformAccounts.signIn = new PlayGamesSignIn(activity, clientId.trim());
		} catch (Throwable ignored) {
			PlatformAccounts.signIn = null;
		}
	}

	@Override
	public String provider() {
		return "play_games";
	}

	@Override
	public boolean available() {
		return oauthClientId != null && !oauthClientId.isEmpty();
	}

	@Override
	public void requestSilentCredential(CredentialCallback callback) {
		ensureClient().isAuthenticated().addOnCompleteListener(task -> {
			boolean signedIn = task.isSuccessful()
					&& task.getResult() != null
					&& task.getResult().isAuthenticated();
			if (!signedIn) {
				callback.onUnavailable();
				return;
			}
			requestCode(callback);
		});
	}

	@Override
	public void requestInteractiveCredential(CredentialCallback callback) {
		ensureClient().signIn().addOnCompleteListener(task -> {
			boolean signedIn = task.isSuccessful()
					&& task.getResult() != null
					&& task.getResult().isAuthenticated();
			if (!signedIn) {
				callback.onUnavailable();
				return;
			}
			requestCode(callback);
		});
	}

	private void requestCode(CredentialCallback callback) {
		ensureClient().requestServerSideAccess(oauthClientId, false).addOnCompleteListener(task -> {
			if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
				callback.onCredential(task.getResult());
			} else {
				callback.onUnavailable();
			}
		});
	}

	private com.google.android.gms.games.GamesSignInClient ensureClient() {
		return PlayGames.getGamesSignInClient(activity);
	}
}
