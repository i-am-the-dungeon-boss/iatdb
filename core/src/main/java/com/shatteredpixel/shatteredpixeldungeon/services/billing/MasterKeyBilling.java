package com.shatteredpixel.shatteredpixeldungeon.services.billing;

/**
 * One-time Master Key purchase. Product ids come from the entitlement route;
 * this interface only starts the store flow and returns the receipt the
 * backend verifies. Null on {@link com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts}
 * means this build has no store.
 */
public interface MasterKeyBilling {

	boolean available();

	void formattedPrice(String productId, PriceCallback callback);

	void purchase(String productId, TokenCallback callback);

	/** A purchase already owned on this store, if the store can see one. */
	void restore(String productId, TokenCallback callback);

	interface PriceCallback {
		void onPrice(String formatted);
	}

	interface TokenCallback {
		void onToken(String token);

		void onPending();

		void onCanceled();

		void onUnavailable(String reason);
	}
}
