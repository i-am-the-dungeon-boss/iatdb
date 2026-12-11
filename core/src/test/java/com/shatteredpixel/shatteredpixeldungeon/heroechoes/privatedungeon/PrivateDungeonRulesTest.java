package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PrivateDungeonRulesTest {

	@Test
	@DisplayName("runs start only while Unsealed, and Continue replaces Start when a save exists")
	void runActionFollowsSealAndSave() {
		Assertions.assertThat(PrivateDungeonRules.runAction("sealed", false))
				.isEqualTo(PrivateDungeonRules.RunAction.LOCKED);
		Assertions.assertThat(PrivateDungeonRules.runAction("sealed", true))
				.isEqualTo(PrivateDungeonRules.RunAction.LOCKED);
		Assertions.assertThat(PrivateDungeonRules.runAction("unsealed", false))
				.isEqualTo(PrivateDungeonRules.RunAction.START);
		Assertions.assertThat(PrivateDungeonRules.runAction("unsealed", true))
				.isEqualTo(PrivateDungeonRules.RunAction.CONTINUE);
	}

	@Test
	@DisplayName("Sealed progress counts Challengers besides the Dungeon Master, capped at 4")
	void sealedProgressCountsJoiners() {
		Assertions.assertThat(PrivateDungeonRules.challengersJoined(1)).isEqualTo(0);
		Assertions.assertThat(PrivateDungeonRules.sealedProgress(1)).isEqualTo("0/4");
		Assertions.assertThat(PrivateDungeonRules.sealedProgress(3)).isEqualTo("2/4");
		Assertions.assertThat(PrivateDungeonRules.sealedProgress(5)).isEqualTo("4/4");
		Assertions.assertThat(PrivateDungeonRules.openFreeSeats(3)).isEqualTo(2);
		Assertions.assertThat(PrivateDungeonRules.openFreeSeats(5)).isEqualTo(0);
	}

	@Test
	@DisplayName("a Key Seat prompt follows the preview flag")
	void keySeatPromptFollowsPreview() {
		Assertions.assertThat(PrivateDungeonRules.showKeySeatPrompt(true)).isTrue();
		Assertions.assertThat(PrivateDungeonRules.showKeySeatPrompt(false)).isFalse();
	}

	@Test
	@DisplayName("the only Dungeon Master cannot leave, and the Dungeon Master cannot be kicked")
	void leaveAndKickRules() {
		Assertions.assertThat(PrivateDungeonRules.masterCanLeave(1)).isFalse();
		Assertions.assertThat(PrivateDungeonRules.masterCanLeave(2)).isTrue();
		Assertions.assertThat(PrivateDungeonRules.canKick(true, "challenger")).isTrue();
		Assertions.assertThat(PrivateDungeonRules.canKick(true, "dungeon_master")).isFalse();
		Assertions.assertThat(PrivateDungeonRules.canKick(false, "challenger")).isFalse();
	}

	@Test
	@DisplayName("Hall of Echoes depth chips match the five boss depths")
	void depthChips() {
		Assertions.assertThat(PrivateDungeonRules.depthHasEcho(new int[] { 5, 15 }, 5)).isTrue();
		Assertions.assertThat(PrivateDungeonRules.depthHasEcho(new int[] { 5, 15 }, 10)).isFalse();
		Assertions.assertThat(PrivateDungeonRules.depthHasEcho(null, 5)).isFalse();
		Assertions.assertThat(PrivateDungeonRules.BOSS_DEPTHS).containsExactly(5, 10, 15, 20, 25);
	}
}
