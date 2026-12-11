package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

/**
 * The Summons Link and the Dungeon Code are one secret. The link is
 * {@code {base}/{code}} with the default base {@code iatdb://dungeon}.
 */
public final class SummonsLink {

	public static final String DEFAULT_BASE = "iatdb://dungeon";

	private SummonsLink() {
	}

	/** Uppercase letters and digits only. Separators in a typed code are dropped. */
	public static String normalizeCode(String raw) {
		if (raw == null || raw.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);
			if (c >= 'a' && c <= 'z') {
				c = (char) (c - 'a' + 'A');
			}
			if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	/**
	 * Pulls a Dungeon Code out of a Summons Link or a typed code.
	 * Empty when the text does not contain one.
	 */
	public static String codeFrom(String raw) {
		if (raw == null) {
			return "";
		}
		String trimmed = raw.trim();
		if (trimmed.isEmpty()) {
			return "";
		}
		String tail = trimmed;
		int marker = indexOfIgnoreCase(trimmed, "dungeon/");
		if (marker >= 0) {
			tail = trimmed.substring(marker + "dungeon/".length());
			int cut = tail.length();
			int slash = tail.indexOf('/');
			int query = tail.indexOf('?');
			int hash = tail.indexOf('#');
			if (slash >= 0) {
				cut = Math.min(cut, slash);
			}
			if (query >= 0) {
				cut = Math.min(cut, query);
			}
			if (hash >= 0) {
				cut = Math.min(cut, hash);
			}
			tail = tail.substring(0, cut);
		}
		String code = normalizeCode(tail);
		// Dungeon Codes are eight characters. Anything else is not a Summons Link.
		if (code.length() != 8) {
			return "";
		}
		return code;
	}

	private static int indexOfIgnoreCase(String value, String needle) {
		int limit = value.length() - needle.length();
		for (int i = 0; i <= limit; i++) {
			boolean match = true;
			for (int j = 0; j < needle.length(); j++) {
				char c = value.charAt(i + j);
				if (c >= 'A' && c <= 'Z') {
					c = (char) (c - 'A' + 'a');
				}
				if (c != needle.charAt(j)) {
					match = false;
					break;
				}
			}
			if (match) {
				return i;
			}
		}
		return -1;
	}
}
