package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.Echo;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoPlayMode;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoStorage;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoTestSupport;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.GdxTestExtension;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.boss.EchoFightResult;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.ApiFailure;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.CompositeEchoLookup;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoClient;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoClientTest;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoHttpTransport;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoLookupOutcome;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoOnlineSettings;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerAuth;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.EchoPlayerSession;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.LinkCode;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAuthOutcome;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformSignIn;
import org.assertj.core.api.Assertions;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

@ExtendWith(GdxTestExtension.class)
class PrivateDungeonApiTest {

	private static final String SESSION = "{"
			+ "\"token\":\"linked-jwt\","
			+ "\"username\":\"Hero\","
			+ "\"has_credentials\":false,"
			+ "\"master_key\":true,"
			+ "\"auth_links\":["
			+ "{\"provider\":\"play_games\",\"linked_at\":\"2026-12-11T00:00:00.000Z\"},"
			+ "{\"provider\":\"device\",\"linked_at\":\"2026-12-11T00:00:00.000Z\"}"
			+ "]}";

	@AfterEach
	void cleanup() {
		Dungeon.easyMode = false;
		Dungeon.echoPlayMode = EchoPlayMode.SOLO;
		PrivateDungeonRun.resetForTests();
		EchoOnlineSettings.resetForTests();
		EchoPlayerSession.resetForTests();
		PlatformAccounts.resetForTests();
		CompositeEchoLookup.resetForTests();
	}

	@Test
	@DisplayName("Play sign-in sends the server auth code, device id, and current JWT")
	void playSignInLinksExistingSession() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(200, SESSION);
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		client.authenticatePlatform(
				"play_games", "auth-code", EchoPlayerSession.deviceId(), null, "ab12cd34");

		EchoHttpTransport.Request request = transport.requests.get(0);
		Assertions.assertThat(request.url).isEqualTo("https://echo.test/v1/auth/play-games");
		Assertions.assertThat(request.headers.get("X-API-Key")).isEqualTo("secret");
		Assertions.assertThat(request.headers.get("Authorization")).isEqualTo("Bearer current-jwt");
		JSONObject body = new JSONObject(request.body);
		Assertions.assertThat(body.getString("server_auth_code")).isEqualTo("auth-code");
		Assertions.assertThat(body.getString("device_id")).isEqualTo(EchoPlayerSession.deviceId());
		Assertions.assertThat(body.getString("link_code")).isEqualTo("ab12cd34");
		Assertions.assertThat(body.has("ticket")).isFalse();
		Assertions.assertThat(EchoPlayerSession.jwt()).isEqualTo("linked-jwt");
		Assertions.assertThat(EchoPlayerSession.masterKey()).isTrue();
		Assertions.assertThat(EchoPlayerSession.hasAuthProvider("play_games")).isTrue();
		Assertions.assertThat(EchoPlayerSession.hasAuthProvider("device")).isTrue();
		Assertions.assertThat(EchoPlayerSession.authLinks().get(0).linkedAt)
				.isEqualTo("2026-12-11T00:00:00.000Z");
	}

	@Test
	@DisplayName("Steam sign-in posts the hex ticket")
	void steamSignInPostsTicket() throws Exception {
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(201, SESSION);
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		client.authenticatePlatform("steam", "abc123", "device-0123456789abcd", "Hero", null);

		JSONObject body = new JSONObject(transport.requests.get(0).body);
		Assertions.assertThat(transport.requests.get(0).url).isEqualTo("https://echo.test/v1/auth/steam");
		Assertions.assertThat(body.getString("ticket")).isEqualTo("abc123");
		Assertions.assertThat(body.getString("username")).isEqualTo("Hero");
		Assertions.assertThat(body.has("server_auth_code")).isFalse();
		Assertions.assertThat(transport.requests.get(0).headers.containsKey("Authorization")).isFalse();
	}

	@Test
	@DisplayName("a new platform player who needs a username does not wipe an existing session")
	void usernameRequiredKeepsDeviceSession() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(422, "{\"detail\":{\"username\":[\"username is required\"]}}");
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		PlatformAuthOutcome outcome = EchoPlayerAuth.completePlatformSignIn(
				client, "play_games", "auth-code", null, null);

		Assertions.assertThat(outcome.kind).isEqualTo(PlatformAuthOutcome.Kind.USERNAME_REQUIRED);
		Assertions.assertThat(EchoPlayerSession.jwt()).isEqualTo("current-jwt");
	}

	@Test
	@DisplayName("auth_link_conflict is reported and the current session stays")
	void conflictDoesNotMerge() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(409, "{\"detail\":\"auth_link_conflict\",\"provider\":\"steam\"}");
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		PlatformAuthOutcome outcome = EchoPlayerAuth.completePlatformSignIn(
				client, "steam", "ticket", null, null);

		Assertions.assertThat(outcome.kind).isEqualTo(PlatformAuthOutcome.Kind.CONFLICT);
		Assertions.assertThat(outcome.provider).isEqualTo("steam");
		Assertions.assertThat(EchoPlayerSession.jwt()).isEqualTo("current-jwt");
		ApiFailure failure = ApiFailure.parse(409, "{\"detail\":\"auth_link_conflict\",\"provider\":\"play_games\"}");
		Assertions.assertThat(failure.isAuthConflict()).isTrue();
		Assertions.assertThat(failure.provider).isEqualTo("play_games");
	}

	@Test
	@DisplayName("silent launch sign-in forwards the store credential with the current session")
	void silentLaunchLinks() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(200, SESSION);
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);
		PlatformAccounts.signIn = new ImmediateSignIn("play_games", "server-code");

		EchoPlayerAuth.linkPlatformOnLaunch(client);

		Assertions.assertThat(transport.requests).hasSize(1);
		Assertions.assertThat(new JSONObject(transport.requests.get(0).body).getString("server_auth_code"))
				.isEqualTo("server-code");
		Assertions.assertThat(transport.requests.get(0).headers.get("Authorization"))
				.isEqualTo("Bearer current-jwt");
		Assertions.assertThat(EchoPlayerSession.masterKey()).isTrue();
	}

	@Test
	@DisplayName("link-code issue reads the code and expiry")
	void linkCode() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(201, "{\"code\":\"AB12CD34\",\"expires_at\":\"2026-12-11T00:15:00.000Z\"}");
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		LinkCode code = client.issueLinkCode();

		Assertions.assertThat(transport.requests.get(0).url).isEqualTo("https://echo.test/v1/auth/link-code");
		Assertions.assertThat(transport.requests.get(0).headers.get("Authorization"))
				.isEqualTo("Bearer current-jwt");
		Assertions.assertThat(code.code).isEqualTo("AB12CD34");
		Assertions.assertThat(code.expiresAt).isEqualTo("2026-12-11T00:15:00.000Z");
	}

	@Test
	@DisplayName("Ranked echo fetch stays public and omits private_dungeon_id")
	void rankedFetchUnchanged() {
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(404, "{\"detail\":\"No echo found\"}");
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		Assertions.assertThat(client.fetchEcho(5).isNotFound()).isTrue();
		Assertions.assertThat(transport.requests.get(0).url)
				.isEqualTo("https://echo.test/v1/echoes/5?easy_mode=false");
		Assertions.assertThat(transport.requests.get(0).url).doesNotContain("private_dungeon_id");
		Assertions.assertThat(transport.requests.get(0).headers.containsKey("Authorization")).isFalse();
		Assertions.assertThat(transport.requests.get(0).headers.containsKey("X-API-Key")).isFalse();
	}

	@Test
	@DisplayName("a Private Dungeon echo fetch is authenticated and a 404 is an empty Hall")
	void privateFetch404IsEmptyHall() {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoOnlineSettings.setBackendUrl("https://echo.test");
		PrivateDungeonRun.select("6740e0a0e0a0e0a0e0a0e0a0", "Friends League");
		Dungeon.echoPlayMode = EchoPlayMode.PRIVATE_DUNGEON;
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(404, "{\"detail\":\"No echo found\"}");
		transport.enqueue(404, "{\"detail\":\"No echo found\"}");
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		EchoLookupOutcome outcome = new CompositeEchoLookup(client, new EchoStorage()).findEchoForDepth(5);

		Assertions.assertThat(outcome.isNotFound()).isTrue();
		Assertions.assertThat(transport.requests.get(0).url)
				.isEqualTo("https://echo.test/v1/echoes/5?easy_mode=false&private_dungeon_id=6740e0a0e0a0e0a0e0a0e0a0");
		Assertions.assertThat(transport.requests.get(0).headers.get("Authorization"))
				.isEqualTo("Bearer current-jwt");
		Assertions.assertThat(transport.requests.get(0).headers.get("X-API-Key")).isEqualTo("secret");
	}

	@Test
	@DisplayName("echo upload and leaderboard post carry private_dungeon_id only for that run")
	void scopedWrites() throws Exception {
		Echo echo = EchoTestSupport.warriorEchoWithData(5);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(201, "{}");
		transport.enqueue(201, "{}");
		transport.enqueue(201, "{}");
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		client.uploadEcho(echo);
		Assertions.assertThat(transport.requests.get(0).body).doesNotContain("private_dungeon_id");

		client.uploadEcho(echo, "6740e0a0e0a0e0a0e0a0e0a0");
		Assertions.assertThat(new JSONObject(transport.requests.get(1).body).getString("private_dungeon_id"))
				.isEqualTo("6740e0a0e0a0e0a0e0a0e0a0");

		client.postLeaderboardResult(new EchoFightResult(
				"5-1", true, 5, 1L, "1", "WARRIOR", 10, 4, 8), "6740e0a0e0a0e0a0e0a0e0a0");
		Assertions.assertThat(new JSONObject(transport.requests.get(2).body).getString("private_dungeon_id"))
				.isEqualTo("6740e0a0e0a0e0a0e0a0e0a0");
	}

	@Test
	@DisplayName("a Private Dungeon leaderboard read is authenticated and keeps the player name")
	void scopedLeaderboard() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(200, "[{"
				+ "\"rank\":1,\"player_class\":\"MAGE\",\"user_name\":\"PlayerB\","
				+ "\"boss_win\":true,\"damage_dealt\":412,\"damage_taken\":88,\"turns\":61"
				+ "}]");
		EchoClient client = new EchoClient("https://echo.test", "secret", transport);

		java.util.List<com.shatteredpixel.shatteredpixeldungeon.heroechoes.boss.EchoLeaderboardEntry> entries = client
				.fetchLeaderboard(10, 25, "6740e0a0e0a0e0a0e0a0e0a0");
		Assertions.assertThat(entries).hasSize(1);
		Assertions.assertThat(transport.requests.get(0).url).contains("private_dungeon_id=6740e0a0e0a0e0a0e0a0e0a0");
		Assertions.assertThat(transport.requests.get(0).headers.get("Authorization"))
				.isEqualTo("Bearer current-jwt");
		Assertions.assertThat(entries.get(0).userName).isEqualTo("PlayerB");
		Assertions.assertThat(entries.get(0).damageTaken).isEqualTo(88);
	}

	@Test
	@DisplayName("Private Dungeon routes use the API key and JWT")
	void dungeonRoutes() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		String dungeon = "{"
				+ "\"id\":\"6740e0a0e0a0e0a0e0a0e0a0\","
				+ "\"name\":\"The Sewers\","
				+ "\"state\":\"sealed\","
				+ "\"challenger_count\":1,"
				+ "\"dungeon_code\":\"AB12CD34\","
				+ "\"summons_link\":\"iatdb://dungeon/AB12CD34\","
				+ "\"is_dungeon_master\":true,"
				+ "\"dungeon_master\":{\"id\":\"p1\",\"username\":\"Hero\"},"
				+ "\"my_best_rank\":null"
				+ "}";
		transport.enqueue(200, "{\"private_dungeons\":[" + dungeon + "]}");
		transport.enqueue(201, dungeon);
		transport.enqueue(200, "{"
				+ "\"id\":\"6740e0a0e0a0e0a0e0a0e0a0\",\"name\":\"The Sewers\",\"state\":\"sealed\","
				+ "\"challenger_count\":4,"
				+ "\"dungeon_master\":{\"id\":\"p1\",\"username\":\"Hero\"},"
				+ "\"join_requires_master_key\":false,\"already_member\":false}");
		transport.enqueue(200, dungeon);
		transport.enqueue(200, "{\"left\":true}");
		transport.enqueue(200, "{\"kicked\":true}");
		transport.enqueue(200, "{\"dungeon_code\":\"ZX98YU76\",\"summons_link\":\"iatdb://dungeon/ZX98YU76\"}");
		transport.enqueue(200, dungeon);
		transport.enqueue(200, "{\"challengers\":[{\"id\":\"p1\",\"username\":\"Hero\","
				+ "\"role\":\"dungeon_master\",\"echo_depths\":[5,15]}]}");
		PrivateDungeonClient api = new PrivateDungeonClient("https://echo.test", "secret", transport);

		List<PrivateDungeon> list = api.list();
		Assertions.assertThat(list).hasSize(1);
		Assertions.assertThat(list.get(0).myBestRank).isEqualTo(0);
		Assertions.assertThat(list.get(0).dungeonMaster).isTrue();
		Assertions.assertThat(list.get(0).masterName).isEqualTo("Hero");

		Assertions.assertThat(api.create("The Sewers").state).isEqualTo("sealed");
		Assertions.assertThat(new JSONObject(transport.requests.get(1).body).getString("name"))
				.isEqualTo("The Sewers");

		DungeonPreview preview = api.preview("ab12-cd34");
		Assertions.assertThat(transport.requests.get(2).url)
				.isEqualTo("https://echo.test/v1/private-dungeons/preview?code=AB12CD34");
		Assertions.assertThat(preview.joinRequiresMasterKey).isFalse();
		Assertions.assertThat(preview.challengerCount).isEqualTo(4);

		Assertions.assertThat(api.join("AB12CD34").id).isEqualTo("6740e0a0e0a0e0a0e0a0e0a0");
		api.leave("6740e0a0e0a0e0a0e0a0e0a0", "p2");
		Assertions.assertThat(new JSONObject(transport.requests.get(4).body).getString("successor_id"))
				.isEqualTo("p2");
		api.kick("6740e0a0e0a0e0a0e0a0e0a0", "p2");
		Assertions.assertThat(api.resetSummons("6740e0a0e0a0e0a0e0a0e0a0").dungeonCode).isEqualTo("ZX98YU76");
		Assertions.assertThat(api.transfer("6740e0a0e0a0e0a0e0a0e0a0", "p2").id)
				.isEqualTo("6740e0a0e0a0e0a0e0a0e0a0");
		Assertions.assertThat(api.challengers("6740e0a0e0a0e0a0e0a0e0a0").get(0).echoDepths)
				.containsExactly(5, 15);

		for (int i = 0; i < transport.requests.size(); i++) {
			Assertions.assertThat(transport.requests.get(i).headers.get("X-API-Key")).isEqualTo("secret");
			Assertions.assertThat(transport.requests.get(i).headers.get("Authorization"))
					.isEqualTo("Bearer current-jwt");
		}
	}

	@Test
	@DisplayName("Master Key price and product ids come from the entitlement route")
	void masterKeyOfferAndVerify() throws Exception {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		EchoClientTest.FakeEchoHttpTransport transport = new EchoClientTest.FakeEchoHttpTransport();
		transport.enqueue(200, "{"
				+ "\"owned\":false,\"price\":null,"
				+ "\"play_product_id\":\"master_key\",\"steam_item_id\":\"1001\"}");
		transport.enqueue(200, "{\"owned\":true,\"store\":\"play\"}");
		transport.enqueue(200, "{\"owned\":true,\"store\":\"steam\"}");
		PrivateDungeonClient api = new PrivateDungeonClient("https://echo.test", "secret", transport);

		MasterKeyOffer offer = api.masterKeyOffer();
		Assertions.assertThat(offer.owned).isFalse();
		Assertions.assertThat(offer.hasPrice()).isFalse();
		Assertions.assertThat(offer.playProductId).isEqualTo("master_key");
		Assertions.assertThat(offer.steamItemId).isEqualTo("1001");
		Assertions.assertThat(transport.requests.get(0).url)
				.isEqualTo("https://echo.test/v1/entitlements/master-key");

		Assertions.assertThat(api.verifyPlayPurchase("token-1").store).isEqualTo("play");
		Assertions.assertThat(new JSONObject(transport.requests.get(1).body).getString("purchase_token"))
				.isEqualTo("token-1");
		Assertions.assertThat(EchoPlayerSession.masterKey()).isTrue();

		EchoPlayerSession.setMasterKey(false);
		Assertions.assertThat(api.verifySteamPurchase("99").store).isEqualTo("steam");
		Assertions.assertThat(new JSONObject(transport.requests.get(2).body).getString("orderid")).isEqualTo("99");
		Assertions.assertThat(EchoPlayerSession.masterKey()).isTrue();
	}

	@Test
	@DisplayName("master key and auth links survive a session reload")
	void sessionPersistsLinks() {
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, null, 0L);
		// Re-apply through the client parser by a direct session write already done above
		// is not enough: use the full signature.
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.AuthLink> links = new java.util.ArrayList<>();
		links.add(new com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.AuthLink(
				"steam", "2026-12-11T00:00:00.000Z"));
		EchoPlayerSession.applyAuthResponse("current-jwt", "Hero", false, "", 0L, true, links);
		EchoPlayerSession.reloadForTests();

		Assertions.assertThat(EchoPlayerSession.masterKey()).isTrue();
		Assertions.assertThat(EchoPlayerSession.hasAuthProvider("steam")).isTrue();
		Assertions.assertThat(EchoPlayerSession.authLinks().get(0).linkedAt)
				.isEqualTo("2026-12-11T00:00:00.000Z");
	}

	private static final class ImmediateSignIn implements PlatformSignIn {
		private final String provider;
		private final String credential;

		private ImmediateSignIn(String provider, String credential) {
			this.provider = provider;
			this.credential = credential;
		}

		@Override
		public String provider() {
			return provider;
		}

		@Override
		public boolean available() {
			return true;
		}

		@Override
		public void requestSilentCredential(CredentialCallback callback) {
			callback.onCredential(credential);
		}

		@Override
		public void requestInteractiveCredential(CredentialCallback callback) {
			callback.onCredential(credential);
		}
	}
}
