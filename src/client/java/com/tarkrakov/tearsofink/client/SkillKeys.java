package com.tarkrakov.tearsofink.client;

import com.tarkrakov.tearsofink.skill.ModSkills;
import com.tarkrakov.tearsofink.skill.Skill;
import com.tarkrakov.tearsofink.skill.SkillPayloads;
import com.tarkrakov.tearsofink.vow.Vow;
import com.tarkrakov.tearsofink.weapon.combat.WeaponLoadouts;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Клавиши навыков (переназначаются в Настройки → Управление → Tears of Ink).
 * Новый активный навык — ещё одна строка в {@link #init}.
 */
public final class SkillKeys {
	public static final String CATEGORY = "key.categories.tears-of-ink";
	private static final Map<KeyMapping, Skill> KEYS = new LinkedHashMap<>();
	/** Абилка оружия: R — правая рука, Shift+R — левая (щит). */
	private static KeyMapping WEAPON_KEY;
	private static KeyMapping loadoutKey;
	private static KeyMapping controlKey;
	private static KeyMapping graceKey;
	private static KeyMapping cleansingKey;
	private static boolean loadoutWasDown;
	private static boolean suppressHeldUse;
	private static boolean weaponWasDown;

	private SkillKeys() {}

	public static net.minecraft.network.chat.Component mobilityKeyLabel() {
		for (var e : KEYS.entrySet()) if (e.getValue() == ModSkills.DASH) return e.getKey().getTranslatedKeyMessage();
		return net.minecraft.network.chat.Component.literal("Alt");
	}
	public static net.minecraft.network.chat.Component weaponKeyLabel() {
		return WEAPON_KEY == null ? net.minecraft.network.chat.Component.literal("R") : WEAPON_KEY.getTranslatedKeyMessage();
	}

	public static Component loadoutKeyLabel() {
		return loadoutKey.getTranslatedKeyMessage();
	}

	public static String bookKeyLabel(Minecraft mc, String id) {
		return switch (id) {
			case "ink_jump" -> mc.options.keyJump.getTranslatedKeyMessage().getString();
			case "spirit_ascension" -> mc.options.keyShift.getTranslatedKeyMessage().getString()
					+ "+" + mc.options.keyJump.getTranslatedKeyMessage().getString();
			case "ink_grasp", "repulsion" -> controlKey.getTranslatedKeyMessage().getString();
			case "grace" -> graceKey.getTranslatedKeyMessage().getString();
			case "cleansing" -> cleansingKey.getTranslatedKeyMessage().getString();
			default -> "";
		};
	}

	public static void init() {
		bind(ModSkills.DASH, "key.tears-of-ink.dash", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT);
		controlKey = bind(ModSkills.INK_GRASP, "key.tears-of-ink.grasp_repulsion", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_5);
		graceKey = bind(ModSkills.GRACE, "key.tears-of-ink.grace", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G);
		cleansingKey = bind(ModSkills.CLEANSING, "key.tears-of-ink.cleansing", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H);
		WEAPON_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.tears-of-ink.weapon_ability", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
		loadoutKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.tears-of-ink.loadout",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY));
		ClientPlayNetworking.registerGlobalReceiver(WeaponLoadouts.Swapped.TYPE, (packet, context) ->
				context.client().execute(() -> {
                    suppressHeldUse = context.client().options.keyUse.isDown();
                    com.tarkrakov.tearsofink.client.combat.CombatClient.loadoutSwapped();
                }));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> suppressHeldUse = false);
		ClientTickEvents.END_CLIENT_TICK.register(SkillKeys::tick);
		RangedClient.init();
	}

	private static KeyMapping bind(Skill skill, String name, InputConstants.Type type, int defaultKey) {
		KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(name, type, defaultKey, CATEGORY));
		KEYS.put(key, skill);
		return key;
	}

	// прыжки путей: Чернильный прыжок (второй в воздухе) и Вознесение духа (Shift+пробел с земли)
	private static boolean jumpWas, airUsed, groundWas;

	private static void jumps(Minecraft mc, LocalPlayer player) {
		boolean jump = mc.options.keyJump.isDown();
		boolean ground = player.onGround() || player.isInWater() || player.onClimbable() || player.getAbilities().flying || player.isPassenger();
		boolean lands = mc.level != null && com.tarkrakov.tearsofink.world.ModDimensions.hasLandsRules(mc.level);
		com.tarkrakov.tearsofink.vow.Vow vow = com.tarkrakov.tearsofink.vow.Vow.CLIENT;
		// Путь Души: Shift+пробел с земли — Вознесение (игра уже подбросила в этом же тике — сервер видит отрыв)
		if (lands && mc.screen == null && vow == com.tarkrakov.tearsofink.vow.Vow.SOUL && jump && !jumpWas && groundWas && !ground
				&& mc.options.keyShift.isDown()) {
			ClientPlayNetworking.send(new SkillPayloads.Use(com.tarkrakov.tearsofink.skill.ModSkills.ASCENSION.id(), 0, 0, false));
		}
		if (ground) {
			airUsed = false;
		} else if (lands && mc.screen == null) {
			if (vow == com.tarkrakov.tearsofink.vow.Vow.INK && jump && !jumpWas && !airUsed && !player.isFallFlying()) {
				airUsed = true;
				ClientPlayNetworking.send(new SkillPayloads.Use(com.tarkrakov.tearsofink.skill.ModSkills.INK_JUMP.id(), 0, 0, false));
			}
		}
		jumpWas = jump;
		groundWas = ground;
	}

	/** A held block or charge must not start a new right-click action with the incoming weapon. */
	public static void suppressUseUntilRelease(Minecraft mc) { suppressHeldUse = mc.options.keyUse.isDown(); }

	public static boolean suppressHeldUse(Minecraft mc) {
		return suppressHeldUse && mc.options.keyUse.isDown();
	}

	private static void tick(Minecraft mc) {
		if (!mc.options.keyUse.isDown()) suppressHeldUse = false;
		LocalPlayer player = mc.player;
		if (player != null) jumps(mc, player);
		boolean pressed = loadoutKey.consumeClick();
		while (loadoutKey.consumeClick()) { /* Discard the excess repeats. */ }
		if (pressed && !loadoutWasDown && player != null && mc.screen == null
				&& ClientPlayNetworking.canSend(WeaponLoadouts.Swap.TYPE)) {
			ClientPlayNetworking.send(WeaponLoadouts.Swap.INSTANCE);
		}
		loadoutWasDown = loadoutKey.isDown();
		boolean sentParry = false;
		while (WEAPON_KEY.consumeClick()) {
			if (player == null || mc.screen != null) continue;
			boolean parry = player.isShiftKeyDown() && com.tarkrakov.tearsofink.weapon.combat.PaleGreatswordMoves.dual(player);
			if (parry && (weaponWasDown || sentParry)) continue;
			if (parry) sentParry = true;
			ClientPlayNetworking.send(new SkillPayloads.UseWeapon(player.isShiftKeyDown(),
					player.input.leftImpulse, player.input.forwardImpulse));
		}
		weaponWasDown = WEAPON_KEY.isDown();
		for (Map.Entry<KeyMapping, Skill> e : KEYS.entrySet()) {
			while (e.getKey().consumeClick()) {
				if (player == null || mc.screen != null) continue;
				Skill skill = e.getValue();
				if (skill == ModSkills.INK_GRASP && Vow.CLIENT == Vow.SOUL) skill = ModSkills.REPULSION;
				if (skill != ModSkills.DASH && skill.path() != Vow.CLIENT) continue;
				ClientPlayNetworking.send(new SkillPayloads.Use(skill.id(),
						player.input.leftImpulse, player.input.forwardImpulse, player.isShiftKeyDown()));
			}
		}
	}
}
