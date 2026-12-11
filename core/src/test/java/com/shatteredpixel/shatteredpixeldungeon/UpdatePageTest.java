package com.shatteredpixel.shatteredpixeldungeon;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Update button store page")
class UpdatePageTest {

	@Test
	@DisplayName("Play installs open the Play listing")
	void playOpensPlay() {
		Assertions.assertThat(UpdatePage.forLaunch("com.android.vending", null))
				.isEqualTo("https://play.google.com/store/apps/details?id=com.dungeonboss.iatdb");
	}

	@Test
	@DisplayName("Steam demo opens the demo store page")
	void steamDemoOpensDemo() {
		Assertions.assertThat(UpdatePage.forLaunch(null, "5307440"))
				.isEqualTo("https://store.steampowered.com/app/5307440");
	}

	@Test
	@DisplayName("Steam full game opens the full store page")
	void steamFullOpensFull() {
		Assertions.assertThat(UpdatePage.forLaunch(null, "5020980"))
				.isEqualTo("https://store.steampowered.com/app/5020980");
	}

	@Test
	@DisplayName("Play wins when both signals are present")
	void playWinsOverSteam() {
		Assertions.assertThat(UpdatePage.forLaunch("com.android.vending", "5307440"))
				.isEqualTo("https://play.google.com/store/apps/details?id=com.dungeonboss.iatdb");
	}

	@Test
	@DisplayName("any other launch keeps the GitHub latest release")
	void otherLaunchesKeepGitHub() {
		Assertions.assertThat(UpdatePage.forLaunch(null, null))
				.isEqualTo(ProjectLinks.LATEST_RELEASE_URL);
		Assertions.assertThat(UpdatePage.forLaunch("com.android.packageinstaller", "  "))
				.isEqualTo(ProjectLinks.LATEST_RELEASE_URL);
		Assertions.assertThat(UpdatePage.forLaunch(null, "999"))
				.isEqualTo(ProjectLinks.LATEST_RELEASE_URL);
	}

	@Test
	@DisplayName("a padded Steam app id still matches")
	void paddedSteamIdMatches() {
		Assertions.assertThat(UpdatePage.forLaunch(null, " 5307440 "))
				.isEqualTo("https://store.steampowered.com/app/5307440");
	}
}
