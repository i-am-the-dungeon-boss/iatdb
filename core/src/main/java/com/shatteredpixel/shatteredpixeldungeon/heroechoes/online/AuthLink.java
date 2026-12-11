package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

/**
 * One sign-in method on the player account. The server does not send the
 * platform subject (Play Games player id, SteamID).
 */
public final class AuthLink {

	public String provider = "";
	public String linkedAt = "";

	public AuthLink() {
	}

	public AuthLink(String provider, String linkedAt) {
		this.provider = provider != null ? provider : "";
		this.linkedAt = linkedAt != null ? linkedAt : "";
	}
}
