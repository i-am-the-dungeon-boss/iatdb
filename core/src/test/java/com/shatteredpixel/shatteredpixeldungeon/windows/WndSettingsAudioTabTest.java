package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.GdxTestExtension;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(GdxTestExtension.class)
class WndSettingsAudioTabTest {

	private static final float GAP = 1f;

	private int previousZoom;
	private int previousWidth;
	private int previousHeight;
	private PlatformSupport previousPlatform;

	@BeforeEach
	void rememberPlatform() {
		previousZoom = PixelScene.defaultZoom;
		previousWidth = Game.width;
		previousHeight = Game.height;
		previousPlatform = Game.platform;
		PixelScene.defaultZoom = 1;
		Game.width = 240;
		Game.height = 160;
		if (Game.platform == null) {
			PlatformSupport platform = mock(PlatformSupport.class);
			when(platform.splitforTextBlock(anyString(), anyBoolean()))
					.thenAnswer(invocation -> new String[] { invocation.getArgument(0) });
			Game.platform = platform;
		}
	}

	@AfterEach
	void restorePlatform() {
		PixelScene.defaultZoom = previousZoom;
		Game.width = previousWidth;
		Game.height = previousHeight;
		Game.platform = previousPlatform;
	}

	@Test
	@DisplayName("audio tab keeps SFX controls and drops music controls")
	void audioTabKeepsSfxControlsOnly() {
		assertSfxFlushUnderSeparator(122f);
		assertSfxFlushUnderSeparator(223f);
	}

	private static void assertSfxFlushUnderSeparator(float width) {
		Component tab = newAudioTab();
		tab.setRect(0, 0, width, 0);

		ArrayList<String> labels = new ArrayList<>();
		OptionSlider sfx = null;
		CheckBox mute = null;
		ColorBlock separator = null;
		int sliders = 0;
		int checks = 0;
		for (Gizmo gizmo : directMembers(tab)) {
			if (gizmo instanceof OptionSlider) {
				sliders++;
				sfx = (OptionSlider) gizmo;
				labels.add(sfx.titleText());
			} else if (gizmo instanceof CheckBox) {
				checks++;
				mute = (CheckBox) gizmo;
				labels.add(mute.text());
			} else if (gizmo instanceof ColorBlock) {
				ColorBlock block = (ColorBlock) gizmo;
				if (separator == null || block.y < separator.y) {
					separator = block;
				}
			}
		}

		Assertions.assertThat(labels)
				.doesNotContain("Music Volume", "Mute Music", "Play Music in Background");
		Assertions.assertThat(labels).containsExactly("SFX Volume", "Mute SFX");
		Assertions.assertThat(sliders).isEqualTo(1);
		Assertions.assertThat(checks).isEqualTo(1);
		Assertions.assertThat(sfx.top()).isEqualTo(separator.y + separator.height + GAP);
		Assertions.assertThat(sfx.left()).isEqualTo(0f);
		Assertions.assertThat(sfx.width()).isEqualTo(width);
		Assertions.assertThat(mute.top()).isEqualTo(sfx.bottom() + GAP);
		Assertions.assertThat(mute.left()).isEqualTo(0f);
		Assertions.assertThat(mute.width()).isEqualTo(width);
		Assertions.assertThat(tab.height()).isEqualTo(mute.bottom());
	}

	private static Component newAudioTab() {
		try {
			Class<?> type = Class.forName(
					"com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$AudioTab");
			Constructor<?> ctor = type.getDeclaredConstructor();
			ctor.setAccessible(true);
			return (Component) ctor.newInstance();
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static ArrayList<Gizmo> directMembers(Group group) {
		try {
			Field members = Group.class.getDeclaredField("members");
			members.setAccessible(true);
			@SuppressWarnings("unchecked")
			ArrayList<Gizmo> raw = (ArrayList<Gizmo>) members.get(group);
			ArrayList<Gizmo> live = new ArrayList<>();
			for (int i = 0; i < raw.size(); i++) {
				if (raw.get(i) != null) {
					live.add(raw.get(i));
				}
			}
			return live;
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

}
