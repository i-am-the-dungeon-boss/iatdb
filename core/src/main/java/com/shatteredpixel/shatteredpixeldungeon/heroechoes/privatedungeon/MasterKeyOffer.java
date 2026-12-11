package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

/**
 * {@code GET /v1/entitlements/master-key}. Empty price or product id means the
 * server has not configured that value; the client does not invent one.
 */
public final class MasterKeyOffer {

	public boolean owned;
	public String price = "";
	public String playProductId = "";
	public String steamItemId = "";

	public boolean hasPrice() {
		return price != null && !price.isEmpty();
	}
}
