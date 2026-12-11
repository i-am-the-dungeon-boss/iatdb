package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

/**
 * Store sign-in that yields a server-verifiable credential. Android supplies a
 * Play Games server auth code; desktop supplies a Steam web-API ticket.
 * Missing or declined sign-in leaves device auth in place.
 */
public interface PlatformSignIn {

	/** {@code play_games} or {@code steam}. */
	String provider();

	/** False when the build has no store credentials, or the store is not running. */
	boolean available();

	/**
	 * Already-signed-in credential only. Must not show a consent dialog.
	 */
	void requestSilentCredential(CredentialCallback callback);

	/**
	 * May show the store's sign-in UI. Decline calls {@link CredentialCallback#onUnavailable()}.
	 */
	void requestInteractiveCredential(CredentialCallback callback);

	interface CredentialCallback {
		void onCredential(String credential);

		void onUnavailable();
	}
}
