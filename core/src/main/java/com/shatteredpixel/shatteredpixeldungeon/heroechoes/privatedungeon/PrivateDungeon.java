package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

/**
 * One Private Dungeon membership row, as {@code GET /v1/private-dungeons} returns it.
 * {@code myBestRank} is 0 when the player has no normal-mode fight yet.
 */
public final class PrivateDungeon {

	public String id = "";
	public String name = "";
	/** {@code sealed} or {@code unsealed}. */
	public String state = "";
	/** Every member, including the Dungeon Master. */
	public int challengerCount;
	public String dungeonCode = "";
	public String summonsLink = "";
	public boolean dungeonMaster;
	public String masterId = "";
	public String masterName = "";
	public int myBestRank;
}
