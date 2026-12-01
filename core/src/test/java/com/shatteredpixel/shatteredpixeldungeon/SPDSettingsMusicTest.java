package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.GdxTestExtension;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.GameSettings;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(GdxTestExtension.class)
class SPDSettingsMusicTest {

	@AfterEach
	void cleanup() {
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).remove(SPDSettings.KEY_MUSIC);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).remove(SPDSettings.KEY_MUSIC_VOL);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).remove(SPDSettings.KEY_MUSIC_BG);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).remove(SPDSettings.KEY_SOUND_FX);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).remove(SPDSettings.KEY_SFX_VOL);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).flush();
		SPDSettings.soundFx(true);
		SPDSettings.SFXVol(10);
		Music.INSTANCE.end();
		Music.INSTANCE.enable(false);
	}

	@Test
	@DisplayName("fresh install reports music off")
	void freshInstallReportsMusicOff() {
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).remove(SPDSettings.KEY_MUSIC);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).flush();

		Assertions.assertThat(SPDSettings.music()).isFalse();
	}

	@Test
	@DisplayName("saved music=true is ignored and cannot re-enable music")
	void savedMusicOnIsIgnored() {
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).putBoolean(SPDSettings.KEY_MUSIC, true);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).putInteger(SPDSettings.KEY_MUSIC_VOL, 10);
		Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE).flush();
		Music.INSTANCE.enable(true);

		Assertions.assertThat(SPDSettings.music()).isFalse();

		SPDSettings.music(true);

		Assertions.assertThat(SPDSettings.music()).isFalse();
		Assertions.assertThat(Music.INSTANCE.isEnabled()).isFalse();
		Assertions.assertThat(Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE)
				.getBoolean(SPDSettings.KEY_MUSIC, false)).isTrue();
	}

	@Test
	@DisplayName("sound effects still follow their own mute and volume")
	void soundEffectsStayIndependent() {
		SPDSettings.soundFx(false);
		SPDSettings.SFXVol(4);

		SPDSettings.music(true);

		Assertions.assertThat(SPDSettings.soundFx()).isFalse();
		Assertions.assertThat(SPDSettings.SFXVol()).isEqualTo(4);
		Assertions.assertThat(Sample.INSTANCE.isEnabled()).isFalse();

		SPDSettings.soundFx(true);
		SPDSettings.SFXVol(7);

		Assertions.assertThat(SPDSettings.soundFx()).isTrue();
		Assertions.assertThat(SPDSettings.SFXVol()).isEqualTo(7);
		Assertions.assertThat(Sample.INSTANCE.isEnabled()).isTrue();
	}

}
