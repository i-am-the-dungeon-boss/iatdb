package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

/** One-time code that attaches a second store sign-in to this account. */
public final class LinkCode {

	public final String code;
	public final String expiresAt;

	public LinkCode(String code, String expiresAt) {
		this.code = code != null ? code : "";
		this.expiresAt = expiresAt != null ? expiresAt : "";
	}
}
