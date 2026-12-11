package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

/** A member of a Private Dungeon, plus the boss depths they have in the Hall of Echoes. */
public final class Challenger {

	public String id = "";
	public String username = "";
	/** {@code dungeon_master} or {@code challenger}. */
	public String role = "";
	public int[] echoDepths = new int[0];

	public boolean isDungeonMaster() {
		return "dungeon_master".equals(role);
	}
}
