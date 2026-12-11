package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

import com.shatteredpixel.shatteredpixeldungeon.services.billing.MasterKeyBilling;

/**
 * Launchers install the store sign-in and Master Key billing here. Both stay
 * null when that store is not configured, and the game keeps working.
 */
public final class PlatformAccounts {

	public static PlatformSignIn signIn;
	public static MasterKeyBilling masterKeyBilling;

	/** Held only until the username prompt retries the platform call. */
	public static volatile String pendingCredential;
	public static volatile String pendingProvider;
	public static volatile boolean pendingUsername;
	public static volatile String pendingConflictProvider;

	private PlatformAccounts() {
	}

	public static void resetForTests() {
		signIn = null;
		masterKeyBilling = null;
		pendingCredential = null;
		pendingProvider = null;
		pendingUsername = false;
		pendingConflictProvider = null;
	}
}
