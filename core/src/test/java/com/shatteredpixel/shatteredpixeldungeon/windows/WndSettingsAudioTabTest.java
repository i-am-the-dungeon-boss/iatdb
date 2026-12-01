package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.utils.Os;
import com.badlogic.gdx.utils.SharedLibraryLoader;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(GdxTestExtension.class)
class WndSettingsAudioTabTest {

	private static final float NARROW = 122f;
	private static final float WIDE = 223f;
	private static final float GAP = 1f;

	private Os previousOs;
	private int previousZoom;
	private int previousWidth;
	private int previousHeight;
	private PlatformSupport previousPlatform;

	@BeforeEach
	void rememberPlatform() {
		previousOs = SharedLibraryLoader.os;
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
		SharedLibraryLoader.os = previousOs;
		PixelScene.defaultZoom = previousZoom;
		Game.width = previousWidth;
		Game.height = previousHeight;
		Game.platform = previousPlatform;
	}

	@Test
	@DisplayName("narrow audio tab shows only SFX controls flush under the separator")
	void narrowAudioTabHasNoMusicControls() {
		assertSfxFlushUnderSeparator(Os.Android, NARROW, false);
	}

	@Test
	@DisplayName("wide desktop audio tab shows only SFX controls flush under the separator")
	void wideDesktopAudioTabHasNoMusicControls() {
		assertSfxFlushUnderSeparator(Os.Linux, WIDE, false);
	}

	@Test
	@DisplayName("iOS audio tab keeps ignore-silent and drops music controls")
	void iosAudioTabKeepsIgnoreSilentOnly() {
		assertSfxFlushUnderSeparator(Os.IOS, NARROW, true);
	}

	private void assertSfxFlushUnderSeparator(Os os, float width, boolean expectIgnoreSilent) {
		SharedLibraryLoader.os = os;
		Component tab = newAudioTab();
		tab.setRect(0, 0, width, 0);

		List<String> labels = controlLabels(tab);
		Assertions.assertThat(labels)
				.doesNotContain("Music Volume", "Mute Music", "Play Music in Background");
		Assertions.assertThat(labels).contains("SFX Volume", "Mute SFX");

		OptionSlider sfx = onlySlider(tab);
		CheckBox mute = checkBox(tab, "Mute SFX");
		ColorBlock separator = topSeparator(tab);

		Assertions.assertThat(sfx.top()).isEqualTo(separator.y + separator.height + GAP);
		Assertions.assertThat(sfx.width()).isEqualTo(width);
		Assertions.assertThat(sfx.left()).isEqualTo(0f);
		Assertions.assertThat(mute.top()).isEqualTo(sfx.bottom() + GAP);
		Assertions.assertThat(mute.width()).isEqualTo(width);
		Assertions.assertThat(mute.left()).isEqualTo(0f);

		if (expectIgnoreSilent) {
			CheckBox ignore = checkBox(tab, "Ignore Silent Mode");
			ColorBlock lower = lowerSeparator(tab);
			Assertions.assertThat(lower.y).isEqualTo(mute.bottom() + GAP);
			Assertions.assertThat(ignore.top()).isEqualTo(lower.y + lower.height + GAP);
			Assertions.assertThat(ignore.width()).isEqualTo(width);
			Assertions.assertThat(tab.height()).isEqualTo(ignore.bottom());
			Assertions.assertThat(checkBoxes(tab)).hasSize(2);
		} else {
			Assertions.assertThat(tab.height()).isEqualTo(mute.bottom());
			Assertions.assertThat(checkBoxes(tab)).hasSize(1);
		}
		Assertions.assertThat(sliders(tab)).hasSize(1);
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

	private static List<Gizmo> directMembers(Group group) {
		try {
			Field members = Group.class.getDeclaredField("members");
			members.setAccessible(true);
			@SuppressWarnings("unchecked")
			ArrayList<Gizmo> raw = (ArrayList<Gizmo>) members.get(group);
			ArrayList<Gizmo> live = new ArrayList<>();
			for (int i = 0; i < raw.size(); i++) {
				Gizmo gizmo = raw.get(i);
				if (gizmo != null) {
					live.add(gizmo);
				}
			}
			return live;
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static List<String> controlLabels(Component tab) {
		ArrayList<String> labels = new ArrayList<>();
		for (OptionSlider slider : sliders(tab)) {
			labels.add(slider.titleText());
		}
		for (CheckBox box : checkBoxes(tab)) {
			labels.add(box.text());
		}
		return labels;
	}

	private static List<OptionSlider> sliders(Component tab) {
		ArrayList<OptionSlider> found = new ArrayList<>();
		for (Gizmo gizmo : directMembers(tab)) {
			if (gizmo instanceof OptionSlider) {
				found.add((OptionSlider) gizmo);
			}
		}
		return found;
	}

	private static List<CheckBox> checkBoxes(Component tab) {
		ArrayList<CheckBox> found = new ArrayList<>();
		for (Gizmo gizmo : directMembers(tab)) {
			if (gizmo instanceof CheckBox) {
				found.add((CheckBox) gizmo);
			}
		}
		return found;
	}

	private static OptionSlider onlySlider(Component tab) {
		List<OptionSlider> sliders = sliders(tab);
		Assertions.assertThat(sliders).hasSize(1);
		return sliders.get(0);
	}

	private static CheckBox checkBox(Component tab, String label) {
		for (CheckBox box : checkBoxes(tab)) {
			if (label.equals(box.text())) {
				return box;
			}
		}
		throw new AssertionError("missing checkbox " + label);
	}

	private static ColorBlock topSeparator(Component tab) {
		ColorBlock top = null;
		for (Gizmo gizmo : directMembers(tab)) {
			if (gizmo instanceof ColorBlock) {
				ColorBlock block = (ColorBlock) gizmo;
				if (top == null || block.y < top.y) {
					top = block;
				}
			}
		}
		Assertions.assertThat(top).isNotNull();
		return top;
	}

	private static ColorBlock lowerSeparator(Component tab) {
		ColorBlock top = topSeparator(tab);
		ColorBlock lower = null;
		for (Gizmo gizmo : directMembers(tab)) {
			if (gizmo instanceof ColorBlock && gizmo != top) {
				ColorBlock block = (ColorBlock) gizmo;
				if (lower == null || block.y > lower.y) {
					lower = block;
				}
			}
		}
		Assertions.assertThat(lower).isNotNull();
		return lower;
	}

}
