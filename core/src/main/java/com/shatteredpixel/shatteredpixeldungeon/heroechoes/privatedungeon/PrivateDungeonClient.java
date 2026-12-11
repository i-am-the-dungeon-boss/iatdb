package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoClient;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoHttpTransport;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoOnlineSettings;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerSession;
import com.watabou.utils.Strings;

import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Private Dungeon and Master Key routes. Ranked calls stay on {@link EchoClient}.
 */
public final class PrivateDungeonClient {

	private final String baseUrl;
	private final String apiKey;
	private final EchoHttpTransport transport;

	public PrivateDungeonClient(String baseUrl, String apiKey, EchoHttpTransport transport) {
		this.baseUrl = trimTrailingSlash(baseUrl);
		this.apiKey = apiKey != null ? apiKey : "";
		this.transport = transport;
	}

	public static PrivateDungeonClient createDefault() {
		return new PrivateDungeonClient(
				EchoOnlineSettings.backendUrl(),
				EchoOnlineSettings.apiKey(),
				new com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.JavaEchoHttpTransport());
	}

	public List<PrivateDungeon> list() throws Exception {
		EchoHttpTransport.Response response = send("GET", "/v1/private-dungeons", null);
		return PrivateDungeonJson.dungeonList(response.body);
	}

	public PrivateDungeon create(String name) throws Exception {
		JSONObject body = new JSONObject();
		body.put("name", name != null ? name.trim() : "");
		EchoHttpTransport.Response response = send("POST", "/v1/private-dungeons", body.toString());
		if (response.statusCode != 201 && response.statusCode != 200) {
			throw failure(response);
		}
		return PrivateDungeonJson.dungeon(response.body);
	}

	public DungeonPreview preview(String code) throws Exception {
		String path = "/v1/private-dungeons/preview?code=" + encode(SummonsLink.normalizeCode(code));
		EchoHttpTransport.Response response = send("GET", path, null);
		return PrivateDungeonJson.preview(response.body);
	}

	public PrivateDungeon join(String code) throws Exception {
		JSONObject body = new JSONObject();
		body.put("code", SummonsLink.normalizeCode(code));
		EchoHttpTransport.Response response = send("POST", "/v1/private-dungeons/join", body.toString());
		return PrivateDungeonJson.dungeon(response.body);
	}

	public PrivateDungeon get(String id) throws Exception {
		EchoHttpTransport.Response response = send("GET", "/v1/private-dungeons/" + encode(id), null);
		return PrivateDungeonJson.dungeon(response.body);
	}

	public void leave(String id, String successorId) throws Exception {
		JSONObject body = new JSONObject();
		if (!Strings.isBlank(successorId)) {
			body.put("successor_id", successorId);
		}
		send("POST", "/v1/private-dungeons/" + encode(id) + "/leave", body.toString());
	}

	public void kick(String id, String playerId) throws Exception {
		JSONObject body = new JSONObject();
		body.put("player_id", playerId != null ? playerId : "");
		send("POST", "/v1/private-dungeons/" + encode(id) + "/kick", body.toString());
	}

	public PrivateDungeon resetSummons(String id) throws Exception {
		EchoHttpTransport.Response response = send(
				"POST", "/v1/private-dungeons/" + encode(id) + "/summons", "{}");
		PrivateDungeon dungeon = new PrivateDungeon();
		dungeon.id = id != null ? id : "";
		dungeon.dungeonCode = PrivateDungeonJson.summonsCode(response.body);
		dungeon.summonsLink = PrivateDungeonJson.summonsLink(response.body);
		return dungeon;
	}

	public PrivateDungeon transfer(String id, String playerId) throws Exception {
		JSONObject body = new JSONObject();
		body.put("player_id", playerId != null ? playerId : "");
		EchoHttpTransport.Response response = send(
				"POST", "/v1/private-dungeons/" + encode(id) + "/transfer", body.toString());
		return PrivateDungeonJson.dungeon(response.body);
	}

	public List<Challenger> challengers(String id) throws Exception {
		EchoHttpTransport.Response response = send(
				"GET", "/v1/private-dungeons/" + encode(id) + "/challengers", null);
		return PrivateDungeonJson.challengers(response.body);
	}

	public MasterKeyOffer masterKeyOffer() throws Exception {
		EchoHttpTransport.Response response = send("GET", "/v1/entitlements/master-key", null);
		MasterKeyOffer offer = PrivateDungeonJson.masterKeyOffer(response.body);
		if (offer.owned) {
			EchoPlayerSession.setMasterKey(true);
		}
		return offer;
	}

	public MasterKeyGrant verifyPlayPurchase(String purchaseToken) throws Exception {
		JSONObject body = new JSONObject();
		body.put("purchase_token", purchaseToken != null ? purchaseToken : "");
		return verify("/v1/entitlements/master-key/play", body);
	}

	public MasterKeyGrant verifySteamPurchase(String orderId) throws Exception {
		JSONObject body = new JSONObject();
		body.put("orderid", orderId != null ? orderId : "");
		return verify("/v1/entitlements/master-key/steam", body);
	}

	private MasterKeyGrant verify(String path, JSONObject body) throws Exception {
		EchoHttpTransport.Response response = send("POST", path, body.toString());
		MasterKeyGrant grant = PrivateDungeonJson.masterKeyGrant(response.body);
		if (grant.owned) {
			EchoPlayerSession.setMasterKey(true);
		}
		return grant;
	}

	private EchoHttpTransport.Response send(String method, String path, String body) throws Exception {
		EchoHttpTransport.Response response = transport.send(new EchoHttpTransport.Request(
				method,
				baseUrl + path,
				jsonHeaders(),
				body));
		if (response.statusCode >= 400) {
			throw failure(response);
		}
		return response;
	}

	private static EchoHttpTransport.HttpException failure(EchoHttpTransport.Response response) {
		return new EchoHttpTransport.HttpException(response.statusCode, response.body);
	}

	private Map<String, String> jsonHeaders() {
		Map<String, String> headers = new HashMap<>();
		headers.put("Content-Type", "application/json");
		headers.put("Accept", "application/json");
		if (!apiKey.isEmpty()) {
			headers.put("X-API-Key", apiKey);
		}
		String token = EchoPlayerSession.jwt();
		if (!token.isEmpty()) {
			headers.put("Authorization", "Bearer " + token);
		}
		return headers;
	}

	static String encode(String value) {
		if (value == null) {
			return "";
		}
		try {
			return URLEncoder.encode(value, "UTF-8");
		} catch (UnsupportedEncodingException e) {
			return value;
		}
	}

	private static String trimTrailingSlash(String url) {
		if (url == null) {
			return "";
		}
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}
}
