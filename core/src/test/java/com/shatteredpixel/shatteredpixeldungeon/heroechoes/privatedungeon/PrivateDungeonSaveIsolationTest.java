package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoPlayMode;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.GdxTestExtension;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(GdxTestExtension.class)
class PrivateDungeonSaveIsolationTest {

	private static final String DUNGEON_A = "6740e0a0e0a0e0a0e0a0e0a0";
	private static final String DUNGEON_B = "6740e0a0e0a0e0a0e0a0e0b1";

	@AfterEach
	void cleanup() throws Exception {
		GamesInProgress.selectEchoPlayMode(EchoPlayMode.SOLO);
		FileUtils.deleteDir("game1-solo");
		FileUtils.deleteDir("game1-ranked");
		FileUtils.deleteDir("game1-pd-" + DUNGEON_A);
		FileUtils.deleteDir("game1-pd-" + DUNGEON_B);
		FileUtils.deleteDir("game2-pd-" + DUNGEON_A);
	}

	@Test
	@DisplayName("each Private Dungeon has its own folder, apart from Solo and Ranked")
	void foldersAreIsolated() {
		GamesInProgress.selectEchoPlayMode(EchoPlayMode.SOLO);
		Assertions.assertThat(GamesInProgress.gameFolder(1)).isEqualTo("game1-solo");

		GamesInProgress.selectEchoPlayMode(EchoPlayMode.RANKED);
		Assertions.assertThat(GamesInProgress.gameFolder(1)).isEqualTo("game1-ranked");

		PrivateDungeonRun.select(DUNGEON_A, "Friends League");
		GamesInProgress.selectEchoPlayMode(EchoPlayMode.PRIVATE_DUNGEON);
		Assertions.assertThat(GamesInProgress.gameFolder(1)).isEqualTo("game1-pd-" + DUNGEON_A);
		Assertions.assertThat(PrivateDungeonRun.SLOT).isEqualTo(1);

		PrivateDungeonRun.select(DUNGEON_B, "Office");
		Assertions.assertThat(GamesInProgress.gameFolder(1)).isEqualTo("game1-pd-" + DUNGEON_B);
	}

	@Test
	@DisplayName("a save in one Private Dungeon is invisible to Solo, Ranked, and other dungeons")
	void oneSaveDoesNotLeak() throws Exception {
		PrivateDungeonRun.select(DUNGEON_A, "Friends League");
		GamesInProgress.selectEchoPlayMode(EchoPlayMode.PRIVATE_DUNGEON);
		Bundle bundle = new Bundle();
		bundle.put("marker", "run");
		FileUtils.bundleToFile(GamesInProgress.gameFile(PrivateDungeonRun.SLOT), bundle);

		Assertions.assertThat(PrivateDungeonRun.hasSave(DUNGEON_A)).isTrue();
		Assertions.assertThat(PrivateDungeonRun.hasSave(DUNGEON_B)).isFalse();

		GamesInProgress.selectEchoPlayMode(EchoPlayMode.SOLO);
		Assertions.assertThat(GamesInProgress.gameExists(1)).isFalse();
		Assertions.assertThat(GamesInProgress.gameFolder(1)).isEqualTo("game1-solo");

		GamesInProgress.selectEchoPlayMode(EchoPlayMode.RANKED);
		Assertions.assertThat(GamesInProgress.gameExists(1)).isFalse();
		Assertions.assertThat(GamesInProgress.gameFolder(1)).isEqualTo("game1-ranked");

		Assertions.assertThat(PrivateDungeonRun.hasSave(DUNGEON_A)).isTrue();
		Assertions.assertThat(Dungeon.echoPlayMode).isEqualTo(EchoPlayMode.RANKED);
	}

	@Test
	@DisplayName("a second slot in the same Private Dungeon folder is not the Continue save")
	void onlySlotOneCounts() throws Exception {
		PrivateDungeonRun.select(DUNGEON_A, "Friends League");
		GamesInProgress.selectEchoPlayMode(EchoPlayMode.PRIVATE_DUNGEON);
		Bundle bundle = new Bundle();
		bundle.put("marker", "other");
		FileUtils.bundleToFile(GamesInProgress.gameFile(2), bundle);

		Assertions.assertThat(PrivateDungeonRun.hasSave(DUNGEON_A)).isFalse();
	}

	@Test
	@DisplayName("switching back to Solo clears the Private Dungeon id")
	void soloClearsPrivateSelection() {
		PrivateDungeonRun.select(DUNGEON_A, "Friends League");
		GamesInProgress.selectEchoPlayMode(EchoPlayMode.PRIVATE_DUNGEON);
		GamesInProgress.selectEchoPlayMode(EchoPlayMode.SOLO);

		Assertions.assertThat(PrivateDungeonRun.id()).isEmpty();
		Assertions.assertThat(Dungeon.privateDungeonId).isEmpty();
		Assertions.assertThat(GamesInProgress.gameFolder(1)).isEqualTo("game1-solo");
	}
}
