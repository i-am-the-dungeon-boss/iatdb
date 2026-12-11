package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

/**
 * Result of one Play Games or Steam sign-in call. A conflict or a failure
 * does not clear a device session that was already on this install.
 */
public final class PlatformAuthOutcome {

	public enum Kind {
		OK, USERNAME_REQUIRED, USERNAME_TAKEN, CONFLICT, FAILED
	}

	public final Kind kind;
	public final String provider;
	public final ApiFailure failure;

	private PlatformAuthOutcome(Kind kind, String provider, ApiFailure failure) {
		this.kind = kind;
		this.provider = provider != null ? provider : "";
		this.failure = failure;
	}

	public static PlatformAuthOutcome ok() {
		return new PlatformAuthOutcome(Kind.OK, "", null);
	}

	public static PlatformAuthOutcome usernameRequired() {
		return new PlatformAuthOutcome(Kind.USERNAME_REQUIRED, "", null);
	}

	public static PlatformAuthOutcome usernameTaken() {
		return new PlatformAuthOutcome(Kind.USERNAME_TAKEN, "", null);
	}

	public static PlatformAuthOutcome conflict(String provider) {
		return new PlatformAuthOutcome(Kind.CONFLICT, provider, null);
	}

	public static PlatformAuthOutcome failed(ApiFailure failure) {
		return new PlatformAuthOutcome(Kind.FAILED, "", failure);
	}
}
