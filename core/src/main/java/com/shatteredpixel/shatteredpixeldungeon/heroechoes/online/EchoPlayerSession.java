package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import com.watabou.utils.Strings;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Local player identity for Hero Echoes online writes: stable device id + JWT
 * session.
 * Persisted via {@link FileUtils} Local storage (desktop / Android / iOS).
 */
public final class EchoPlayerSession {

	static final String SESSION_FILE = "echoes-online/player-session.dat";

	private static final String KEY_DEVICE_ID = "device_id";
	private static final String KEY_JWT = "jwt";
	private static final String KEY_USERNAME = "username";
	private static final String KEY_HAS_CREDENTIALS = "has_credentials";
	private static final String KEY_EMAIL = "email";
	private static final String KEY_MUTED_UNTIL = "muted_until";
	private static final String KEY_MASTER_KEY = "master_key";
	private static final String KEY_AUTH_LINKS = "auth_links";

	private static String deviceId;
	private static String jwt = "";
	private static String username = "";
	private static boolean hasCredentials;
	private static String email = "";
	private static long mutedUntil;
	private static boolean masterKey;
	private static String authLinks = "";
	private static boolean loaded;

	private EchoPlayerSession() {
	}

	public static synchronized String deviceId() {
		ensureLoaded();
		if (Strings.isBlank(deviceId)) {
			deviceId = UUID.randomUUID().toString();
			persist();
		}
		return deviceId;
	}

	public static synchronized String jwt() {
		ensureLoaded();
		return jwt != null ? jwt : "";
	}

	public static synchronized String username() {
		ensureLoaded();
		return username != null ? username : "";
	}

	public static synchronized boolean hasCredentials() {
		ensureLoaded();
		return hasCredentials;
	}

	public static synchronized String email() {
		ensureLoaded();
		return email != null ? email : "";
	}

	public static synchronized boolean hasSession() {
		ensureLoaded();
		return !Strings.isBlank(jwt) && !Strings.isBlank(username);
	}

	/**
	 * Epoch ms at which a server-side chat mute lifts; 0 when there is none.
	 *
	 * <p>Delivered by the authentication response rather than asked for, and held
	 * here as a raw deadline. That is the whole reason the world socket carries no
	 * mute traffic: the deadline is known locally, so the client can grey its own
	 * composer out and let the mute expire without another round trip.
	 *
	 * <p>Whether it is still running is
	 * {@link com.shatteredpixel.shatteredpixeldungeon.worldnet.ServerMute}'s
	 * question, not this class's — the session stores what the server said and
	 * nothing more.
	 */
	public static synchronized long mutedUntil() {
		ensureLoaded();
		return mutedUntil;
	}

	public static synchronized boolean masterKey() {
		ensureLoaded();
		return masterKey;
	}

	public static synchronized void setMasterKey(boolean owned) {
		ensureLoaded();
		masterKey = owned;
		persist();
	}

	public static synchronized List<AuthLink> authLinks() {
		ensureLoaded();
		return decodeLinks(authLinks);
	}

	public static synchronized boolean hasAuthProvider(String provider) {
		if (provider == null || provider.isEmpty()) {
			return false;
		}
		List<AuthLink> links = authLinks();
		for (int i = 0; i < links.size(); i++) {
			if (provider.equals(links.get(i).provider)) {
				return true;
			}
		}
		return false;
	}

	public static synchronized void applyAuthResponse(
			String token,
			String name,
			boolean credentials,
			String linkedEmail,
			long muteExpiry) {
		applyAuthResponse(token, name, credentials, linkedEmail, muteExpiry, false, null);
	}

	public static synchronized void applyAuthResponse(
			String token,
			String name,
			boolean credentials,
			String linkedEmail,
			long muteExpiry,
			boolean ownsMasterKey,
			List<AuthLink> links) {
		ensureLoaded();
		jwt = token != null ? token : "";
		username = name != null ? name.trim() : "";
		hasCredentials = credentials;
		email = linkedEmail != null ? linkedEmail.trim() : "";
		// Taken as given rather than merged with what is already held: the server
		// is the authority, and an absent value means the mute has been lifted.
		mutedUntil = Math.max(muteExpiry, 0L);
		masterKey = ownsMasterKey;
		authLinks = encodeLinks(links);
		persist();
	}

	public static synchronized void clearSession() {
		ensureLoaded();
		jwt = "";
		username = "";
		hasCredentials = false;
		email = "";
		mutedUntil = 0L;
		masterKey = false;
		authLinks = "";
		persist();
	}

	/** Test-only: wipe in-memory + file state. */
	public static synchronized void resetForTests() {
		deviceId = null;
		jwt = "";
		username = "";
		hasCredentials = false;
		email = "";
		mutedUntil = 0L;
		masterKey = false;
		authLinks = "";
		loaded = false;
		try {
			if (FileUtils.fileExists(SESSION_FILE)) {
				FileUtils.deleteFile(SESSION_FILE);
			}
		} catch (Exception ignored) {
		}
	}

	/** Test-only: force reload from disk. */
	public static synchronized void reloadForTests() {
		loaded = false;
		ensureLoaded();
	}

	private static void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			if (!FileUtils.fileExists(SESSION_FILE)) {
				return;
			}
			Bundle bundle = FileUtils.bundleFromFile(SESSION_FILE);
			deviceId = bundle.contains(KEY_DEVICE_ID) ? bundle.getString(KEY_DEVICE_ID) : null;
			jwt = bundle.contains(KEY_JWT) ? bundle.getString(KEY_JWT) : "";
			username = bundle.contains(KEY_USERNAME) ? bundle.getString(KEY_USERNAME) : "";
			hasCredentials = bundle.contains(KEY_HAS_CREDENTIALS) && bundle.getBoolean(KEY_HAS_CREDENTIALS);
			email = bundle.contains(KEY_EMAIL) ? bundle.getString(KEY_EMAIL) : "";
			mutedUntil = bundle.contains(KEY_MUTED_UNTIL) ? bundle.getLong(KEY_MUTED_UNTIL) : 0L;
			masterKey = bundle.contains(KEY_MASTER_KEY) && bundle.getBoolean(KEY_MASTER_KEY);
			authLinks = bundle.contains(KEY_AUTH_LINKS) ? bundle.getString(KEY_AUTH_LINKS) : "";
		} catch (IOException ignored) {
			deviceId = null;
			jwt = "";
			username = "";
			hasCredentials = false;
			email = "";
			mutedUntil = 0L;
			masterKey = false;
			authLinks = "";
		}
	}

	static String encodeLinks(List<AuthLink> links) {
		if (links == null || links.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < links.size(); i++) {
			AuthLink link = links.get(i);
			if (link == null || Strings.isBlank(link.provider)) {
				continue;
			}
			if (sb.length() > 0) {
				sb.append(';');
			}
			sb.append(link.provider);
			sb.append('|');
			sb.append(link.linkedAt != null ? link.linkedAt : "");
		}
		return sb.toString();
	}

	static List<AuthLink> decodeLinks(String stored) {
		List<AuthLink> list = new ArrayList<>();
		if (stored == null || stored.isEmpty()) {
			return list;
		}
		int start = 0;
		while (start <= stored.length()) {
			int end = stored.indexOf(';', start);
			if (end < 0) {
				end = stored.length();
			}
			String row = stored.substring(start, end);
			int bar = row.indexOf('|');
			if (bar > 0) {
				list.add(new AuthLink(row.substring(0, bar), row.substring(bar + 1)));
			}
			if (end == stored.length()) {
				break;
			}
			start = end + 1;
		}
		return list;
	}

	private static void persist() {
		try {
			Bundle bundle = new Bundle();
			if (!Strings.isBlank(deviceId)) {
				bundle.put(KEY_DEVICE_ID, deviceId);
			}
			bundle.put(KEY_JWT, jwt != null ? jwt : "");
			bundle.put(KEY_USERNAME, username != null ? username : "");
			bundle.put(KEY_HAS_CREDENTIALS, hasCredentials);
			bundle.put(KEY_EMAIL, email != null ? email : "");
			bundle.put(KEY_MUTED_UNTIL, mutedUntil);
			bundle.put(KEY_MASTER_KEY, masterKey);
			bundle.put(KEY_AUTH_LINKS, authLinks != null ? authLinks : "");
			FileUtils.bundleToFile(SESSION_FILE, bundle);
		} catch (IOException ignored) {
		}
	}
}
