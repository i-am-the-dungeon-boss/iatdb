package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.Echo;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoPlayMode;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.boss.EchoFightResult;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.boss.EchoLeaderboardEntry;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.SentryCrashReporting;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.policy.EchoPolicy;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.policy.EchoPolicyInput;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRun;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Strings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EchoClient {

	private static final String SOURCE_CLIENT = "iatdb-desktop-1.0";

	private final String baseUrl;
	private final String apiKey;
	private final EchoHttpTransport transport;

	public EchoClient(String baseUrl, String apiKey, EchoHttpTransport transport) {
		this.baseUrl = trimTrailingSlash(baseUrl);
		this.apiKey = apiKey != null ? apiKey : "";
		this.transport = transport;
	}

	public static EchoClient createDefault() {
		return new EchoClient(
				EchoOnlineSettings.backendUrl(),
				EchoOnlineSettings.apiKey(),
				new JavaEchoHttpTransport());
	}

	/**
	 * Reachability probe and version source in one call. Returns the backend's
	 * game version name, or null when the backend did not answer with one —
	 * callers treat null as unreachable rather than substituting a placeholder.
	 */
	public String fetchGameVersion() throws Exception {
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"GET",
				baseUrl + "/v1/game-version",
				jsonHeaders(false, false),
				null));
		return parseVersionName(response.statusCode, response.body);
	}

	static String parseVersionName(int statusCode, String body) {
		if (statusCode != 200 || Strings.isBlank(body)) {
			return null;
		}
		try {
			JSONObject json = new JSONObject(body);
			String versionName = json.optString("version_name", "");
			return Strings.isBlank(versionName) ? null : versionName.trim();
		} catch (Exception ignored) {
			return null;
		}
	}

	/**
	 * Ranked echo lookup. Outcomes:
	 * <ul>
	 * <li>200 + valid body → {@link EchoLookupOutcome.Status#FOUND}</li>
	 * <li>200 + bad/incomplete body → {@link EchoLookupOutcome.FailureKind#DECODE}</li>
	 * <li>404 → {@link EchoLookupOutcome.Status#NOT_FOUND} (empty pool)</li>
	 * <li>other HTTP → {@link EchoLookupOutcome.FailureKind#SERVER}</li>
	 * <li>transport throw → {@link EchoLookupOutcome.FailureKind#NETWORK}</li>
	 * </ul>
	 */
	public EchoLookupOutcome fetchEcho(int depth) {
		return fetchEcho(depth, null);
	}

	/**
	 * Ranked when {@code privateDungeonId} is blank (public, no auth). A Private
	 * Dungeon id requires the API key and the player JWT, and never reads Ranked.
	 */
	public EchoLookupOutcome fetchEcho(int depth, String privateDungeonId) {
		boolean scoped = !Strings.isBlank(privateDungeonId);
		String url = baseUrl + "/v1/echoes/" + depth + easyModeQuery();
		if (scoped) {
			url += "&private_dungeon_id=" + urlEncode(privateDungeonId.trim());
		}
		logFetch("GET " + url);
		try {
			EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
					"GET",
					url,
					jsonHeaders(scoped, scoped),
					null));

			if (response.statusCode == 200) {
				try {
					EchoFetchResult decoded = EchoWireCodec.decodeEchoFetch(response.body);
					logFetch("depth=" + depth + " status=200 FOUND echo_id="
							+ (decoded.echo != null ? decoded.echo.echoId : "?"));
					return EchoLookupOutcome.found(decoded);
				} catch (Exception corruptBody) {
					logFetch("depth=" + depth + " status=200 DECODE: " + corruptBody.getMessage());
					SentryCrashReporting.report(corruptBody);
					return EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.DECODE);
				}
			}
			if (response.statusCode == 404) {
				logFetch("depth=" + depth + " status=404 NOT_FOUND");
				return EchoLookupOutcome.notFound();
			}
			logFetch("depth=" + depth + " status=" + response.statusCode + " SERVER");
			SentryCrashReporting.report(new EchoHttpTransport.HttpException(response.statusCode, response.body));
			return EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.SERVER, response.statusCode);
		} catch (Exception networkError) {
			logFetch("depth=" + depth + " NETWORK: " + networkError.getMessage());
			SentryCrashReporting.report(networkError);
			return EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.NETWORK);
		}
	}

	/**
	 * Asks the backend to generate a fight policy for a local (solo) echo.
	 * Returns null on any failure; callers must treat that as an error (no
	 * local-policy fallback).
	 */
	public EchoPolicy fetchEchoPolicy(Echo echo) {
		String echoId = echo != null ? echo.echoId : null;
		logFetch("POST policy echo_id=" + echoId);
		try {
			EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
					"POST",
					baseUrl + "/v1/echoes/policy",
					jsonHeaders(true, true),
					EchoWireCodec.encodeEchoPolicyRequest(EchoPolicyInput.fromEcho(echo))));
			if (response.statusCode != 200) {
				logFetch("policy echo_id=" + echoId + " status=" + response.statusCode + " FAIL");
				SentryCrashReporting.report(new EchoHttpTransport.HttpException(response.statusCode, response.body));
				return null;
			}
			EchoPolicy policy = EchoWireCodec.decodeEchoPolicyResponse(response.body);
			logFetch("policy echo_id=" + echoId + " status=200"
					+ (policy != null && policy.isSupported() ? " OK" : " UNSUPPORTED"));
			return policy;
		} catch (Exception failure) {
			logFetch("policy echo_id=" + echoId + " ERROR: " + failure.getMessage());
			SentryCrashReporting.report(failure);
			return null;
		}
	}

	private static void logFetch(String message) {
		DeviceCompat.log("EchoFetch", message);
	}

	/**
	 * Validates the current Bearer JWT. Updates cached profile fields on success.
	 *
	 * @return true when the token is accepted by the server
	 */
	public boolean fetchMe() throws Exception {
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"GET",
				baseUrl + "/v1/auth/me",
				jsonHeaders(true, true),
				null));
		if (response.statusCode == 401 || response.statusCode == 403) {
			return false;
		}
		ensureSuccess(response);
		applySessionJson(response.body, true);
		return true;
	}

	/**
	 * Registers or re-authenticates this device. Persists session on success.
	 *
	 * @return true if a session is available afterward
	 */
	public boolean authenticateDevice(String deviceId, String username) throws Exception {
		JSONObject body = new JSONObject();
		body.put("device_id", deviceId);
		if (!Strings.isBlank(username)) {
			body.put("username", username.trim());
		}
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"POST",
				baseUrl + "/v1/auth/device",
				jsonHeaders(true, false),
				body.toString()));
		if (response.statusCode != 200 && response.statusCode != 201) {
			throw new EchoHttpTransport.HttpException(response.statusCode, response.body);
		}
		applySessionJson(response.body, false);
		return EchoPlayerSession.hasSession();
	}

	/**
	 * Play Games or Steam sign-in. Sends the current JWT when one exists so the
	 * store identity links onto this player instead of creating another.
	 * {@code deviceId} is sent when non-blank. Does not clear the local session;
	 * the caller decides what a conflict means.
	 */
	public void authenticatePlatform(
			String provider,
			String credential,
			String deviceId,
			String username,
			String linkCode) throws Exception {
		JSONObject body = new JSONObject();
		if ("steam".equals(provider)) {
			body.put("ticket", credential != null ? credential : "");
		} else {
			body.put("server_auth_code", credential != null ? credential : "");
		}
		if (!Strings.isBlank(deviceId)) {
			body.put("device_id", deviceId);
		}
		if (!Strings.isBlank(username)) {
			body.put("username", username.trim());
		}
		if (!Strings.isBlank(linkCode)) {
			body.put("link_code", linkCode.trim());
		}
		String path = "steam".equals(provider) ? "/v1/auth/steam" : "/v1/auth/play-games";
		boolean bearer = !EchoPlayerSession.jwt().isEmpty();
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"POST",
				baseUrl + path,
				jsonHeaders(true, bearer),
				body.toString()));
		if (response.statusCode != 200 && response.statusCode != 201) {
			throw new EchoHttpTransport.HttpException(response.statusCode, response.body);
		}
		applySessionJson(response.body, false);
	}

	public LinkCode issueLinkCode() throws Exception {
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"POST",
				baseUrl + "/v1/auth/link-code",
				jsonHeaders(true, true),
				"{}"));
		if (response.statusCode != 201 && response.statusCode != 200) {
			throw new EchoHttpTransport.HttpException(response.statusCode, response.body);
		}
		JSONObject json = new JSONObject(response.body);
		return new LinkCode(json.optString("code", ""), json.optString("expires_at", ""));
	}

	public void changeUsername(String username) throws Exception {
		JSONObject body = new JSONObject();
		body.put("username", username != null ? username.trim() : "");
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"PATCH",
				baseUrl + "/v1/auth/username",
				jsonHeaders(true, true),
				body.toString()));
		ensureSuccess(response);
		applySessionJson(response.body, false);
	}

	public void setCredentials(String email, String password) throws Exception {
		JSONObject body = new JSONObject();
		body.put("email", email != null ? email.trim() : "");
		body.put("password", password != null ? password : "");
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"PUT",
				baseUrl + "/v1/auth/credentials",
				jsonHeaders(true, true),
				body.toString()));
		ensureSuccess(response);
		applySessionJson(response.body, false);
	}

	public void uploadEcho(Echo echo) throws Exception {
		uploadEcho(echo, scopedDungeonId());
	}

	public void uploadEcho(Echo echo, String privateDungeonId) throws Exception {
		String body = EchoWireCodec.encodeEchoUpload(echo, SOURCE_CLIENT, privateDungeonId);
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"POST",
				baseUrl + "/v1/echoes",
				jsonHeaders(true, true),
				body));
		ensureSuccess(response);
	}

	public void postLeaderboardResult(EchoFightResult result) throws Exception {
		postLeaderboardResult(result, scopedDungeonId());
	}

	public void postLeaderboardResult(EchoFightResult result, String privateDungeonId) throws Exception {
		String body = EchoWireCodec.encodeLeaderboardResult(result, privateDungeonId);
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"POST",
				baseUrl + "/v1/leaderboard/results",
				jsonHeaders(true, true),
				body));
		ensureSuccess(response);
	}

	public void postIntegrityReport(IntegrityReport report) throws Exception {
		JSONObject body = new JSONObject();
		body.put("report_id", report.reportId);
		body.put("detected_at", report.detectedAt);
		body.put("reason", report.reason);
		body.put("hero_class", report.heroClass);
		body.put("hero_level", report.heroLevel);
		body.put("depth", report.depth);
		body.put("seed", report.seed);
		body.put("game_version", report.gameVersion);
		body.put("echo_play_mode", report.playMode);
		body.put("easy_mode", report.easyMode);
		body.put("save_slot", report.saveSlot);
		body.put("client_id", EchoPlayerSession.deviceId());

		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"POST",
				baseUrl + "/v1/integrity/report",
				jsonHeaders(true, true),
				body.toString()));
		ensureSuccess(response);
	}

	public List<EchoLeaderboardEntry> fetchLeaderboard(int depth, int limit) throws Exception {
		return fetchLeaderboard(depth, limit, null);
	}

	/**
	 * Ranked board when {@code privateDungeonId} is blank. A Private Dungeon id
	 * requires the API key and JWT. Non-200 on a scoped board is an error; Ranked
	 * still returns an empty list, matching the previous client.
	 */
	public List<EchoLeaderboardEntry> fetchLeaderboard(int depth, int limit, String privateDungeonId)
			throws Exception {
		boolean scoped = !Strings.isBlank(privateDungeonId);
		String url = baseUrl + "/v1/leaderboard/" + depth + "?limit=" + limit + easyModeQueryAmp();
		if (scoped) {
			url += "&private_dungeon_id=" + urlEncode(privateDungeonId.trim());
		}
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				"GET",
				url,
				jsonHeaders(scoped, scoped),
				null));
		if (response.statusCode == 200) {
			return EchoWireCodec.decodeLeaderboardEntries(response.body);
		}
		if (!scoped) {
			return java.util.Collections.emptyList();
		}
		throw new EchoHttpTransport.HttpException(response.statusCode, response.body);
	}

	/**
	 * Dungeon id for the active Private Dungeon run. Blank outside that mode.
	 * A Private Dungeon run with no id must not fall through to the Ranked pool.
	 */
	static String scopedDungeonId() {
		if (Dungeon.echoPlayMode != EchoPlayMode.PRIVATE_DUNGEON) {
			return null;
		}
		String id = PrivateDungeonRun.id();
		if (Strings.isBlank(id)) {
			throw new IllegalStateException("private dungeon upload requires an id");
		}
		return id;
	}

	private static String easyModeQuery() {
		return "?easy_mode=" + Dungeon.easyMode;
	}

	private static String easyModeQueryAmp() {
		return "&easy_mode=" + Dungeon.easyMode;
	}

	/**
	 * @param keepToken profile refresh ({@code GET /v1/auth/me}) must not replace the JWT
	 */
	private void applySessionJson(String body, boolean keepToken) throws Exception {
		JSONObject json = new JSONObject(body);
		String token = keepToken ? EchoPlayerSession.jwt() : json.optString("token", "");
		String name = json.optString("username", keepToken ? EchoPlayerSession.username() : "");
		boolean credentials = json.optBoolean("has_credentials", false);
		String linkedEmail = json.has("email") ? json.optString("email", "") : "";
		boolean ownsMasterKey = json.has("master_key")
				? json.optBoolean("master_key", false)
				: keepToken && EchoPlayerSession.masterKey();
		List<AuthLink> links = json.has("auth_links")
				? parseAuthLinks(json)
				: (keepToken ? EchoPlayerSession.authLinks() : new ArrayList<AuthLink>());
		EchoPlayerSession.applyAuthResponse(
				token,
				name,
				credentials,
				linkedEmail,
				json.optLong("muted_until", 0L),
				ownsMasterKey,
				links);
	}

	static List<AuthLink> parseAuthLinks(JSONObject json) {
		List<AuthLink> links = new ArrayList<>();
		if (json == null) {
			return links;
		}
		JSONArray array = json.optJSONArray("auth_links");
		if (array == null) {
			return links;
		}
		for (int i = 0; i < array.length(); i++) {
			JSONObject row = array.optJSONObject(i);
			if (row == null) {
				continue;
			}
			String provider = row.optString("provider", "");
			if (!provider.isEmpty()) {
				links.add(new AuthLink(provider, row.optString("linked_at", "")));
			}
		}
		return links;
	}

	static String urlEncode(String value) {
		try {
			return URLEncoder.encode(value, "UTF-8");
		} catch (UnsupportedEncodingException e) {
			return value;
		}
	}

	private Map<String, String> jsonHeaders(boolean includeApiKey, boolean includeBearer) {
		Map<String, String> headers = new HashMap<>();
		headers.put("Content-Type", "application/json");
		headers.put("Accept", "application/json");
		if (includeApiKey && !apiKey.isEmpty()) {
			headers.put("X-API-Key", apiKey);
		}
		if (includeBearer) {
			String token = EchoPlayerSession.jwt();
			if (!token.isEmpty()) {
				headers.put("Authorization", "Bearer " + token);
			}
		}
		return headers;
	}

	private static String trimTrailingSlash(String url) {
		if (url == null) {
			return "";
		}
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}

	private static void ensureSuccess(EchoHttpTransport.Response response) throws EchoHttpTransport.HttpException {
		if (response.statusCode >= 400) {
			throw new EchoHttpTransport.HttpException(response.statusCode, response.body);
		}
	}

}
