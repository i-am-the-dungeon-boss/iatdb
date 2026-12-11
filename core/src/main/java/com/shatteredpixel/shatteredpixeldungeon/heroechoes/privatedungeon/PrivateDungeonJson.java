package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Parses Private Dungeon and Master Key bodies. Android-safe org.json only. */
public final class PrivateDungeonJson {

	private PrivateDungeonJson() {
	}

	public static PrivateDungeon dungeon(String body) {
		return dungeon(new JSONObject(body));
	}

	public static PrivateDungeon dungeon(JSONObject json) {
		PrivateDungeon dungeon = new PrivateDungeon();
		dungeon.id = json.optString("id", "");
		dungeon.name = json.optString("name", "");
		dungeon.state = json.optString("state", "");
		dungeon.challengerCount = json.optInt("challenger_count", 0);
		dungeon.dungeonCode = json.optString("dungeon_code", "");
		dungeon.summonsLink = json.optString("summons_link", "");
		dungeon.dungeonMaster = json.optBoolean("is_dungeon_master", false);
		dungeon.myBestRank = json.isNull("my_best_rank") ? 0 : json.optInt("my_best_rank", 0);
		JSONObject master = json.optJSONObject("dungeon_master");
		if (master != null) {
			dungeon.masterId = master.optString("id", "");
			dungeon.masterName = master.optString("username", "");
		}
		return dungeon;
	}

	public static List<PrivateDungeon> dungeonList(String body) {
		JSONObject json = new JSONObject(body);
		JSONArray array = json.optJSONArray("private_dungeons");
		List<PrivateDungeon> list = new ArrayList<>();
		if (array == null) {
			return list;
		}
		for (int i = 0; i < array.length(); i++) {
			JSONObject row = array.optJSONObject(i);
			if (row != null) {
				list.add(dungeon(row));
			}
		}
		return list;
	}

	public static DungeonPreview preview(String body) {
		JSONObject json = new JSONObject(body);
		DungeonPreview preview = new DungeonPreview();
		preview.id = json.optString("id", "");
		preview.name = json.optString("name", "");
		preview.state = json.optString("state", "");
		preview.challengerCount = json.optInt("challenger_count", 0);
		preview.joinRequiresMasterKey = json.optBoolean("join_requires_master_key", false);
		preview.alreadyMember = json.optBoolean("already_member", false);
		JSONObject master = json.optJSONObject("dungeon_master");
		if (master != null) {
			preview.masterId = master.optString("id", "");
			preview.masterName = master.optString("username", "");
		}
		return preview;
	}

	public static List<Challenger> challengers(String body) {
		JSONObject json = new JSONObject(body);
		JSONArray array = json.optJSONArray("challengers");
		List<Challenger> list = new ArrayList<>();
		if (array == null) {
			return list;
		}
		for (int i = 0; i < array.length(); i++) {
			JSONObject row = array.optJSONObject(i);
			if (row == null) {
				continue;
			}
			Challenger challenger = new Challenger();
			challenger.id = row.optString("id", "");
			challenger.username = row.optString("username", "");
			challenger.role = row.optString("role", "");
			JSONArray depths = row.optJSONArray("echo_depths");
			if (depths != null) {
				int[] values = new int[depths.length()];
				for (int d = 0; d < depths.length(); d++) {
					values[d] = depths.optInt(d, 0);
				}
				challenger.echoDepths = values;
			}
			list.add(challenger);
		}
		return list;
	}

	public static MasterKeyOffer masterKeyOffer(String body) {
		JSONObject json = new JSONObject(body);
		MasterKeyOffer offer = new MasterKeyOffer();
		offer.owned = json.optBoolean("owned", false);
		if (json.has("price") && !json.isNull("price")) {
			offer.price = json.optString("price", "");
		}
		if (json.has("play_product_id") && !json.isNull("play_product_id")) {
			offer.playProductId = json.optString("play_product_id", "");
		}
		if (json.has("steam_item_id") && !json.isNull("steam_item_id")) {
			offer.steamItemId = json.optString("steam_item_id", "");
		}
		return offer;
	}

	public static MasterKeyGrant masterKeyGrant(String body) {
		JSONObject json = new JSONObject(body);
		MasterKeyGrant grant = new MasterKeyGrant();
		grant.owned = json.optBoolean("owned", false);
		grant.store = json.optString("store", "");
		return grant;
	}

	public static String summonsCode(String body) {
		return new JSONObject(body).optString("dungeon_code", "");
	}

	public static String summonsLink(String body) {
		return new JSONObject(body).optString("summons_link", "");
	}
}
