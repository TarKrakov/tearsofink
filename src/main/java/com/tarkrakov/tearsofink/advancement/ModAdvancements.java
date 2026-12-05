package com.tarkrakov.tearsofink.advancement;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Достижения мода (вкладка «Tears of Ink»). Сами достижения — JSON в {@code data/tears-of-ink/advancement/},
 * тексты — в языковом файле ({@code advancements.tears-of-ink.<имя>.title / .description}).
 * Выдаются кодом в нужный момент.
 */
public final class ModAdvancements {
	/** Вошёл в Чернильные Земли. */
	public static final String INK_LANDS = "ink_lands";
	/** Зажёг первый фонарь. */
	public static final String FIRST_FLAME = "first_flame";
	/** Испил из фонтана. */
	public static final String CURSED_VESSEL = "cursed_vessel";
	/** Продал часть души. */
	public static final String CURSE_ESSENCE = "curse_essence";
	/** Очистил часть души. */
	public static final String ATONEMENT = "atonement";

	private ModAdvancements() {}

	/** The durable Sanctuary ledger is authoritative, including offline and earlier victories. */
	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 != 0) return;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (PantheonCombat.firstAscensionVictory(server, player.getUUID(), TearsOfInk.id("orion_trial")).isPresent())
					grant(player, "orion_ascension_3");
				if (PantheonCombat.firstAscensionVictory(server, player.getUUID(), TearsOfInk.id("berengar_trial")).isPresent())
					grant(player, "berengar_ascension_3");
				if (PantheonCombat.firstAscensionVictory(server, player.getUUID(), TearsOfInk.id("azatoth_trial")).isPresent())
					grant(player, "azatoth_ascension_3");
			}
		});
	}

	public static void grant(ServerPlayer player, String name) {
		AdvancementHolder holder = player.server.getAdvancements().get(TearsOfInk.id(name));
		if (holder == null) return;
		if (player.getAdvancements().getOrStartProgress(holder).isDone()) return;
		player.getAdvancements().award(holder, "done");
	}
}
