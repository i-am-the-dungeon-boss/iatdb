package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.SentryCrashReporting;
import com.watabou.utils.Strings;

import org.json.JSONObject;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Ensures a Payload player session exists for online play.
 */
public final class EchoPlayerAuth {

	public enum SessionResult {
		OK, USERNAME_TAKEN, FAILED
	}

	private EchoPlayerAuth() {
	}

	/**
	 * Registers or refreshes device auth using {@code username}.
	 * Empty username fails (caller should prompt first).
	 */
	public static SessionResult ensureSession(EchoClient client, String username) {
		if (client == null) {
			return SessionResult.FAILED;
		}
		try {
			if (EchoPlayerSession.hasSession()) {
				return refreshExistingDevice(client) ? SessionResult.OK : SessionResult.FAILED;
			}
			String name = username != null ? username.trim() : "";
			if (name.isEmpty()) {
				return SessionResult.FAILED;
			}
			boolean ok = client.authenticateDevice(EchoPlayerSession.deviceId(), name);
			if (ok && !EchoPlayerSession.username().isEmpty()) {
				SPDSettings.playerName(EchoPlayerSession.username());
			}
			return ok ? SessionResult.OK : SessionResult.FAILED;
		} catch (EchoHttpTransport.HttpException e) {
			if (isUsernameTaken(e)) {
				EchoPlayerSession.clearSession();
				return SessionResult.USERNAME_TAKEN;
			}
			if (!isExpectedAuthFailure(e.statusCode)) {
				SentryCrashReporting.report(e);
			}
			EchoPlayerSession.clearSession();
			return SessionResult.FAILED;
		} catch (Exception e) {
			SentryCrashReporting.report(e);
			EchoPlayerSession.clearSession();
			return SessionResult.FAILED;
		}
	}

	/**
	 * On app launch: if a local JWT exists, validate it with the server.
	 * <ul>
	 * <li>Valid → keep session</li>
	 * <li>Invalid/expired but device still registered → refresh JWT only (no new
	 * account)</li>
	 * <li>Player/device gone → clear session; next Solo/Ranked prompts for a new
	 * username</li>
	 * </ul>
	 */
	public static boolean validateOrRefreshOnLaunch(EchoClient client) {
		if (client == null || !EchoOnlineSettings.isConfigured()) {
			return true;
		}
		if (!EchoPlayerSession.hasSession()) {
			return true;
		}
		try {
			if (client.fetchMe()) {
				if (!EchoPlayerSession.username().isEmpty()) {
					SPDSettings.playerName(EchoPlayerSession.username());
				}
				return true;
			}
		} catch (Exception e) {
			SentryCrashReporting.report(e);
		}

		// Do not pass a username here — that would silently recreate a deleted player.
		EchoPlayerSession.clearSession();
		return refreshExistingDevice(client);
	}

	/**
	 * Re-issues a JWT for an already-registered device. Never creates a player.
	 */
	static boolean refreshExistingDevice(EchoClient client) {
		try {
			return client.authenticateDevice(EchoPlayerSession.deviceId(), null);
		} catch (EchoHttpTransport.HttpException e) {
			if (isExpectedAuthFailure(e.statusCode)) {
				EchoPlayerSession.clearSession();
				return false;
			}
			SentryCrashReporting.report(e);
			EchoPlayerSession.clearSession();
			return false;
		} catch (Exception e) {
			SentryCrashReporting.report(e);
			EchoPlayerSession.clearSession();
			return false;
		}
	}

	/** Client auth outcomes that should not page Sentry. */
	static boolean isExpectedAuthFailure(int statusCode) {
		return statusCode == 401 || statusCode == 403 || statusCode == 404 || statusCode == 422;
	}

	/**
	 * After the device session is validated, attach Play Games or Steam when that
	 * sign-in is already available. A missing or declined store leaves the device
	 * session alone. Blocks the caller (the backend probe thread) until the store
	 * answers or {@link #PLATFORM_LINK_TIMEOUT_MS} elapses.
	 */
	public static void linkPlatformOnLaunch(EchoClient client) {
		PlatformSignIn signIn = PlatformAccounts.signIn;
		if (client == null || signIn == null || !signIn.available()) {
			return;
		}
		final String[] credential = new String[1];
		final CountDownLatch latch = new CountDownLatch(1);
		signIn.requestSilentCredential(new PlatformSignIn.CredentialCallback() {
			@Override
			public void onCredential(String value) {
				credential[0] = value;
				latch.countDown();
			}

			@Override
			public void onUnavailable() {
				latch.countDown();
			}
		});
		try {
			if (!latch.await(PLATFORM_LINK_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
				return;
			}
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			return;
		}
		if (Strings.isBlank(credential[0])) {
			return;
		}
		PlatformAuthOutcome outcome = completePlatformSignIn(
				client, signIn.provider(), credential[0], null, null);
		if (outcome.kind == PlatformAuthOutcome.Kind.USERNAME_REQUIRED) {
			PlatformAccounts.pendingCredential = credential[0];
			PlatformAccounts.pendingProvider = signIn.provider();
			PlatformAccounts.pendingUsername = true;
			return;
		}
		if (outcome.kind == PlatformAuthOutcome.Kind.CONFLICT) {
			PlatformAccounts.pendingConflictProvider = outcome.provider;
		}
	}

	/**
	 * Exchanges a store credential for a session. Sends the current device id and,
	 * when a JWT already exists, the Authorization header, so an existing player
	 * is linked rather than duplicated.
	 */
	public static PlatformAuthOutcome completePlatformSignIn(
			EchoClient client,
			String provider,
			String credential,
			String username,
			String linkCode) {
		if (client == null || Strings.isBlank(credential)) {
			return PlatformAuthOutcome.failed(null);
		}
		try {
			client.authenticatePlatform(
					provider, credential, EchoPlayerSession.deviceId(), username, linkCode);
			if (!EchoPlayerSession.username().isEmpty()) {
				SPDSettings.playerName(EchoPlayerSession.username());
			}
			PlatformAccounts.pendingCredential = null;
			PlatformAccounts.pendingUsername = false;
			PlatformAccounts.pendingConflictProvider = null;
			return PlatformAuthOutcome.ok();
		} catch (EchoHttpTransport.HttpException e) {
			ApiFailure failure = ApiFailure.from(e);
			if (failure.isUsernameRequired()) {
				return PlatformAuthOutcome.usernameRequired();
			}
			if (failure.isUsernameTaken()) {
				return PlatformAuthOutcome.usernameTaken();
			}
			if (failure.isAuthConflict()) {
				return PlatformAuthOutcome.conflict(
						Strings.isBlank(failure.provider) ? provider : failure.provider);
			}
			if (!failure.isExpected()) {
				SentryCrashReporting.report(e);
			}
			return PlatformAuthOutcome.failed(failure);
		} catch (Exception e) {
			SentryCrashReporting.report(e);
			return PlatformAuthOutcome.failed(null);
		}
	}

	static final long PLATFORM_LINK_TIMEOUT_MS = 8000L;

	/** Preferred display name: session username, else SPDSettings player name. */
	public static String preferredUsername() {
		if (EchoPlayerSession.hasSession() && !Strings.isBlank(EchoPlayerSession.username())) {
			return EchoPlayerSession.username();
		}
		String local = SPDSettings.playerName();
		return local != null ? local.trim() : "";
	}

	static boolean isUsernameTaken(EchoHttpTransport.HttpException e) {
		if (e == null || e.statusCode != 422) {
			return false;
		}
		try {
			JSONObject json = new JSONObject(e.responseBody);
			Object detail = json.opt("detail");
			if (!(detail instanceof JSONObject)) {
				return false;
			}
			return ((JSONObject) detail).has("username");
		} catch (Exception ignored) {
			return false;
		}
	}
}
