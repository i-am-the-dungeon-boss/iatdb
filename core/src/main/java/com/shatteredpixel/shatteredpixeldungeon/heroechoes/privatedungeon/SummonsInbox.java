package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

/**
 * A Summons Link that arrived before the village could show the join preview
 * (cold start, or a link opened while a run was on screen).
 */
public final class SummonsInbox {

	private static String pendingCode = "";

	private SummonsInbox() {
	}

	public static synchronized void offer(String raw) {
		String code = SummonsLink.codeFrom(raw);
		if (!code.isEmpty()) {
			pendingCode = code;
		}
	}

	public static synchronized String peek() {
		return pendingCode;
	}

	public static synchronized String take() {
		String code = pendingCode;
		pendingCode = "";
		return code;
	}

	public static synchronized void resetForTests() {
		pendingCode = "";
	}
}
