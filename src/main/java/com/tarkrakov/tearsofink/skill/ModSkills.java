package com.tarkrakov.tearsofink.skill;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.vow.Vow;

import static com.tarkrakov.tearsofink.skill.BookSkill.Action.*;

/** Все навыки мода. */
public final class ModSkills {
	/** Рывок: бесплатный, базовая перезарядка 18 тиков (0,9 с). */
	public static final DashSkill DASH = Skills.register(new DashSkill(TearsOfInk.id("dash"), com.tarkrakov.tearsofink.ink.InkTuning.DASH_COST, 0, com.tarkrakov.tearsofink.ink.InkTuning.DASH_COOLDOWN));

	/** Могучая поступь (белая книга, Путь Души; зеркало Рывка, та же клавиша): бесплатно, 30 тиков КД. */
	public static final MightyStrideSkill STRIDE = Skills.register(new MightyStrideSkill(TearsOfInk.id("mighty_stride"), 0, 0, 30));
	/** Чернильный прыжок (чёрная книга): второй прыжок в воздухе, 5 Чернил. */
	public static final InkJumpSkill INK_JUMP = Skills.register(new InkJumpSkill(TearsOfInk.id("ink_jump"), 5, 0, 8));
	/** Вознесение духа (белая книга): зажать прыжок — дух поднимает выше, 5 Души. */
	public static final SpiritAscensionSkill ASCENSION = Skills.register(new SpiritAscensionSkill(TearsOfInk.id("spirit_ascension"), 0, 5, 20));

	public static final BookSkill INK_GRASP = book("ink_grasp", Vow.INK, 12, 180, GRASP);
	public static final BookSkill PREDATOR_TRAIL = book("predator_trail", Vow.INK, 0, 100, PASSIVE);
	public static final BookSkill WEIGHTLESSNESS = book("weightlessness", Vow.INK, 0, 0, PASSIVE);
	public static final BookSkill AGONY = book("agony", Vow.INK, 0, 1200, PASSIVE);
	public static final BookSkill CLEANSING = book("cleansing", Vow.SOUL, 15, 400, CLEANSE);
	public static final BookSkill GRACE = book("grace", Vow.SOUL, 20, 500, BookSkill.Action.GRACE);
	public static final BookSkill REPULSION = book("repulsion", Vow.SOUL, 12, 240, REPULSE);
	public static final BookSkill TEMPERED_SPIRIT = book("tempered_spirit", Vow.SOUL, 0, 0, PASSIVE);
	public static final BookSkill LAST_BASTION = book("last_bastion", Vow.SOUL, 0, 1200, PASSIVE);

	private static BookSkill book(String id, Vow path, int cost, int cooldown, BookSkill.Action action) {
		return Skills.register(new BookSkill(id, path, cost, cooldown, action));
	}

	private ModSkills() {}

	static void init() {
		DASH.init();
		STRIDE.init();
		INK_JUMP.init();
		ASCENSION.init();
		BookSkillPassives.init();
	}
}
