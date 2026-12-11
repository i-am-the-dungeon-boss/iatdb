package com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SummonsLinkTest {

	@Test
	@DisplayName("a Summons Link yields the Dungeon Code after dungeon/")
	void linkYieldsCode() {
		Assertions.assertThat(SummonsLink.codeFrom("iatdb://dungeon/AB12CD34"))
				.isEqualTo("AB12CD34");
		Assertions.assertThat(SummonsLink.codeFrom("IATDB://Dungeon/ab12cd34/"))
				.isEqualTo("AB12CD34");
		Assertions.assertThat(SummonsLink.codeFrom("https://play.example/dungeon/ZX98YU76?ref=1"))
				.isEqualTo("ZX98YU76");
	}

	@Test
	@DisplayName("a typed Dungeon Code ignores case and separators")
	void typedCodeIsNormalized() {
		Assertions.assertThat(SummonsLink.normalizeCode("ab12-cd34")).isEqualTo("AB12CD34");
		Assertions.assertThat(SummonsLink.codeFrom("k7q9 3a2b")).isEqualTo("K7Q93A2B");
	}

	@Test
	@DisplayName("text that is not a code is ignored")
	void junkIsIgnored() {
		Assertions.assertThat(SummonsLink.codeFrom("")).isEmpty();
		Assertions.assertThat(SummonsLink.codeFrom("hi")).isEmpty();
		Assertions.assertThat(SummonsLink.codeFrom(null)).isEmpty();
	}

	@Test
	@DisplayName("the inbox keeps the latest code until it is taken")
	void inboxHoldsOneCode() {
		SummonsInbox.resetForTests();
		SummonsInbox.offer("this is a sentence, not a code");
		Assertions.assertThat(SummonsInbox.peek()).isEmpty();
		SummonsInbox.offer("iatdb://dungeon/AB12CD34");
		Assertions.assertThat(SummonsInbox.peek()).isEqualTo("AB12CD34");
		Assertions.assertThat(SummonsInbox.take()).isEqualTo("AB12CD34");
		Assertions.assertThat(SummonsInbox.peek()).isEmpty();
	}
}
