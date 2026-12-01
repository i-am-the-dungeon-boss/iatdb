package com.watabou.noosa.audio;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.GdxTestExtension;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

@ExtendWith(GdxTestExtension.class)
class MusicMuteTest {

	private Audio previousAudio;

	@AfterEach
	void cleanup() {
		com.watabou.noosa.audio.Music.INSTANCE.end();
		com.watabou.noosa.audio.Music.INSTANCE.enable(false);
		if (previousAudio != null) {
			Gdx.audio = previousAudio;
		}
	}

	@Test
	@DisplayName("disabled music does not start a track when a scene asks to play")
	void disabledMusicDoesNotStartTracks() {
		RecordingAudio audio = installRecordingAudio();
		com.watabou.noosa.audio.Music.INSTANCE.enable(false);

		com.watabou.noosa.audio.Music.INSTANCE.play("music/theme_1.ogg", true);
		com.watabou.noosa.audio.Music.INSTANCE.playTracks(
				new String[] { "music/sewers_1.ogg" }, new float[] { 1f }, false);
		com.watabou.noosa.audio.Music.INSTANCE.resume();

		Assertions.assertThat(audio.newMusicCalls.get()).isZero();
		Assertions.assertThat(audio.playCalls.get()).isZero();
		Assertions.assertThat(com.watabou.noosa.audio.Music.INSTANCE.isEnabled()).isFalse();
		Assertions.assertThat(com.watabou.noosa.audio.Music.INSTANCE.isPlaying()).isFalse();
	}

	@Test
	@DisplayName("a paused track does not resume after music is disabled")
	void pausedTrackDoesNotResumeAfterDisable() {
		RecordingAudio audio = installRecordingAudio();
		com.watabou.noosa.audio.Music.INSTANCE.enable(true);
		com.watabou.noosa.audio.Music.INSTANCE.play("music/theme_1.ogg", true);
		com.watabou.noosa.audio.Music.INSTANCE.pause();

		Assertions.assertThat(com.watabou.noosa.audio.Music.INSTANCE.paused()).isTrue();
		int playsWhileAudible = audio.playCalls.get();

		com.watabou.noosa.audio.Music.INSTANCE.enable(false);
		com.watabou.noosa.audio.Music.INSTANCE.resume();

		Assertions.assertThat(com.watabou.noosa.audio.Music.INSTANCE.isEnabled()).isFalse();
		Assertions.assertThat(com.watabou.noosa.audio.Music.INSTANCE.paused()).isFalse();
		Assertions.assertThat(audio.playCalls.get()).isEqualTo(playsWhileAudible);
		Assertions.assertThat(audio.disposeCalls.get()).isEqualTo(1);
		Assertions.assertThat(com.watabou.noosa.audio.Music.INSTANCE.isPlaying()).isFalse();
	}

	private RecordingAudio installRecordingAudio() {
		previousAudio = Gdx.audio;
		RecordingAudio audio = new RecordingAudio();
		Gdx.audio = audio.proxy();
		return audio;
	}

	private static final class RecordingAudio {
		final AtomicInteger newMusicCalls = new AtomicInteger();
		final AtomicInteger playCalls = new AtomicInteger();
		final AtomicInteger disposeCalls = new AtomicInteger();
		final boolean[] playing = new boolean[] { false };

		Audio proxy() {
			Music track = (Music) Proxy.newProxyInstance(
					Music.class.getClassLoader(),
					new Class<?>[] { Music.class },
					(proxy, method, args) -> {
						String name = method.getName();
						if ("play".equals(name)) {
							playCalls.incrementAndGet();
							playing[0] = true;
							return null;
						}
						if ("pause".equals(name) || "stop".equals(name)) {
							playing[0] = false;
							return null;
						}
						if ("dispose".equals(name)) {
							disposeCalls.incrementAndGet();
							playing[0] = false;
							return null;
						}
						if ("isPlaying".equals(name)) {
							return playing[0];
						}
						if ("isLooping".equals(name)) {
							return false;
						}
						if (method.getReturnType() == boolean.class) {
							return false;
						}
						if (method.getReturnType() == float.class) {
							return 0f;
						}
						if (method.getReturnType() == int.class) {
							return 0;
						}
						if (method.getReturnType() == long.class) {
							return 0L;
						}
						return null;
					});
			return (Audio) Proxy.newProxyInstance(
					Audio.class.getClassLoader(),
					new Class<?>[] { Audio.class },
					(proxy, method, args) -> {
						if ("newMusic".equals(method.getName())) {
							newMusicCalls.incrementAndGet();
							playing[0] = false;
							return track;
						}
						if (method.getReturnType() == boolean.class) {
							return false;
						}
						if (method.getReturnType() == float.class) {
							return 0f;
						}
						if (method.getReturnType() == int.class) {
							return 0;
						}
						if (method.getReturnType() == long.class) {
							return 0L;
						}
						return null;
					});
		}
	}

}
