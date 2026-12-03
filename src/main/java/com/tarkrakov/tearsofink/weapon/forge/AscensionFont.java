package com.tarkrakov.tearsofink.weapon.forge;

import com.mojang.serialization.Codec;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.hunt.HunterType;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import com.tarkrakov.tearsofink.prologue.FateProgress;
import com.tarkrakov.tearsofink.hunt.HunterWeaponItem;
import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.item.OrdinaryArmorItem;
import com.tarkrakov.tearsofink.vow.Vow;
import com.tarkrakov.tearsofink.vow.Vows;
import com.tarkrakov.tearsofink.weapon.ArsenalWeaponItem;
import com.tarkrakov.tearsofink.weapon.SoulShieldItem;
import com.tarkrakov.tearsofink.weapon.shield.ShieldAscension;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Купель возвышения — постройка автора (structure/ascension_font.nbt). Мягкая проверка по материалам (поворот ступеней
 * и украшения не важны): вода 3×3, под ней кровавое дерево, вокруг воды бледное кольцо 5×5, по углам кольца —
 * кровавые столбы в 2 блока. Встал в центр — Купель оживает: вода чёрная (Путь Чернил) или белая (Путь Души) по обету
 * того, кто вошёл первым, пока в ней кто-то стоит. Shift+ПКМ оружием в центре — возвышение на ступень
 * (Пигмент + ресурс линии: Кровь — Багряный Цветок, Шпиль — Символ Доблести, Чернила — Частичка Души).
 * Собрано не до конца — Купель подсвечивает, чего не хватает.
 */
public final class AscensionFont {
	// ===== Настройки — крутить здесь =====
	/** Возвышение: Тусклое → Контрастное, Контрастное → Рубрики: Пигмент и ресурс линии. */
	public static final int[] PIGMENT_COST = {8, 16};
	public static final int[] RESOURCE_COST = {1, 2};
	public static final int ARMOR_CONTRAST_PIGMENT = 2, ARMOR_RUBRICS_PIGMENT = 4;
	public static final int ARMOR_RUBRICS_RESOURCE = 1;

	public static boolean accepts(ItemStack stack) {
		return !stack.isEmpty() && (stack.getItem() instanceof OrdinaryArmorItem || stack.getItem() instanceof SoulShieldItem || Gear.ours(stack));
	}

	/** Символ Доблести — очки за контракты: средний 1, сложный 2; Символ за каждые 8 очков. */
	public static final int[] SIGIL_POINTS = {0, 1, 2};
	public static final int POINTS_PER_SIGIL = 8;
	/** Подсказка «чего не хватает» — если собрано хотя бы столько долей; не чаще раза в столько тиков. */
	public static final float HINT_FROM = 0.4f;
	public static final int HINT_EVERY = 60;
	/** Цвет воды: 1 — чёрная (Чернила), 2 — белая (Душа). */
	public static final int INK = 1, SOUL = 2;

	private static final Map<BlockPos, Active> ACTIVE = new HashMap<>();
	/** Separate instance: identical coordinates in Ink Lands and the Pantheon must never collide. */
	private static final Map<BlockPos, Active> TEMPLE_ACTIVE = new HashMap<>();
	private static final Map<UUID, Long> LAST_HINT = new HashMap<>();
	/** Клиент: стоит ли свой игрок в живой Купели (чтобы Shift+ПКМ не делал удар эфесом). Ставит клиент. */
	public static Predicate<Player> clientInFont = p -> false;

	public static final AttachmentType<Integer> HARD_CONTRACTS = AttachmentRegistry.<Integer>builder()
			.persistent(Codec.INT).copyOnDeath().initializer(() -> 0).buildAndRegister(TearsOfInk.id("hard_contracts"));

	private static final class Active {
		final int color;
		long seen;

		Active(int color, long seen) {
			this.color = color;
			this.seen = seen;
		}
	}

	/** Сервер → клиент: Купель с центром в pos ожила (color 1/2) или уснула (0). */
	public record Sync(BlockPos pos, int color) implements CustomPacketPayload {
		public static final Type<Sync> TYPE = new Type<>(TearsOfInk.id("font_sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Sync::pos, ByteBufCodecs.VAR_INT, Sync::color, Sync::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private AscensionFont() {}

	public static void init() {
		PayloadTypeRegistry.playS2C().register(Sync.TYPE, Sync.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(AscensionFont::tick);
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !accepts(stack))
				return InteractionResultHolder.pass(stack);
			if (level.isClientSide) return clientInFont.test(player) ? InteractionResultHolder.success(stack) : InteractionResultHolder.pass(stack);
			if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.pass(stack);
			BlockPos c = sp.blockPosition();
			Map<BlockPos, Active> active = activeFor(sp.serverLevel());
			if (active == null || !active.containsKey(c) || Vows.vow(sp) == Vow.NONE
					|| !missing(sp.serverLevel(), c).isEmpty()) return InteractionResultHolder.pass(stack);
			ascend(sp, stack, c);
			return InteractionResultHolder.success(stack);
		});
	}

	// ===== Постройка =====
	private static boolean family(ServerLevel level, BlockPos pos, String prefix) {
		var key = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
		if (!TearsOfInk.MOD_ID.equals(key.getNamespace())) return false;
		String p = key.getPath();
		if (!p.contains(prefix)) return false;
		return p.contains("planks") || p.contains("log") || p.contains("wood") || p.contains("stairs") || p.contains("slab") || p.contains("fence");
	}

	private static boolean water(ServerLevel level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Чего не хватает (пустой список — Купель собрана). center — вода в центре, на уровне ног. */
	public static List<BlockPos> missing(ServerLevel level, BlockPos c) {
		List<BlockPos> out = new ArrayList<>();
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				int ring = Math.max(Math.abs(dx), Math.abs(dz));
				BlockPos p = c.offset(dx, 0, dz);
				if (ring <= 1) {
					if (!water(level, p)) out.add(p);
					if (!family(level, p.below(), "scarlet")) out.add(p.below());
				} else {
					if (!family(level, p, "pale")) out.add(p);
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
						if (!family(level, p.above(), "scarlet")) out.add(p.above());
						if (!family(level, p.above(2), "scarlet")) out.add(p.above(2));
					}
				}
			}
		}
		return out;
	}

	/** Всего проверяемых мест: 9 воды + 9 пола + 16 кольца + 8 столбов. */
	private static final int TOTAL = 42;

	// ===== Ход =====
	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % 10 != 0) return;
		ServerLevel lands = ModDimensions.lands(server);
		if (lands != null) tickLevel(server, lands, ACTIVE);
		ServerLevel temple = server.getLevel(PantheonTemple.DIMENSION);
		if (temple != null) tickLevel(server, temple, TEMPLE_ACTIVE);
	}

	private static Map<BlockPos, Active> activeFor(Level level) {
		if (ModDimensions.isLands(level)) return ACTIVE;
		if (level.dimension() == PantheonTemple.DIMENSION) return TEMPLE_ACTIVE;
		return null;
	}

	private static void tickLevel(MinecraftServer server, ServerLevel lands, Map<BlockPos, Active> active) {
		long now = lands.getGameTime();
		for (ServerPlayer p : lands.players()) {
			BlockPos feet = p.blockPosition();
			if (!water(lands, feet)) continue;
			// уже в живой Купели (в любой из 9 клеток воды) — продлить
			Active in = null;
			for (int dx = -1; dx <= 1 && in == null; dx++)
				for (int dz = -1; dz <= 1 && in == null; dz++) {
					Active a = active.get(feet.offset(dx, 0, dz));
					if (a != null) in = a;
				}
			if (in != null && (Vows.vow(p) == Vow.INK || Vows.vow(p) == Vow.SOUL)) {
				in.seen = now;
				com.tarkrakov.tearsofink.prologue.FateProgress.mark(p, com.tarkrakov.tearsofink.prologue.FateProgress.Goal.FONT);
				continue;
			}
			// встал в центр — проверить постройку
			if (!family(lands, feet.below(), "scarlet")) continue;
			List<BlockPos> miss = missing(lands, feet);
			if (miss.isEmpty()) {
				Vow v = Vows.vow(p);
				int color = v == Vow.INK ? INK : v == Vow.SOUL ? SOUL : 0;
				if (color == 0) continue;
				active.put(feet.immutable(), new Active(color, now));
				com.tarkrakov.tearsofink.prologue.FateProgress.mark(p, com.tarkrakov.tearsofink.prologue.FateProgress.Goal.FONT);
				broadcast(lands, feet.immutable(), color);
				lands.playSound(null, feet, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, color == INK ? 0.6f : 1.4f);
				p.displayClientMessage(Component.translatable("font.tears-of-ink.awake").withStyle(ChatFormatting.GRAY), true);
			} else if (TOTAL - miss.size() >= TOTAL * HINT_FROM) {
				hint(p, miss, now);
			}
		}
		for (Iterator<Map.Entry<BlockPos, Active>> it = active.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			if (now - e.getValue().seen > 15) {
				it.remove();
				broadcast(lands, e.getKey(), 0);
				continue;
			}
			BlockPos c = e.getKey();
			if (now % 20 == 0) {
				boolean ink = e.getValue().color == INK;
				lands.sendParticles(ink ? ParticleTypes.SQUID_INK : ParticleTypes.END_ROD,
						c.getX() + 0.5, c.getY() + 0.9, c.getZ() + 0.5, ink ? 4 : 2, 1.0, 0.1, 1.0, 0.01);
			}
		}
		// раз в 2 с — повторить живые Купели всем в Землях (вошедшим позже)
		if (server.getTickCount() % 40 == 0) for (var e : active.entrySet()) broadcast(lands, e.getKey(), e.getValue().color);
	}

	private static void broadcast(ServerLevel lands, BlockPos pos, int color) {
		Sync s = new Sync(pos, color);
		for (ServerPlayer p : lands.players()) ServerPlayNetworking.send(p, s);
	}

	private static void hint(ServerPlayer p, List<BlockPos> miss, long now) {
		Long last = LAST_HINT.get(p.getUUID());
		if (last != null && now - last < HINT_EVERY) return;
		LAST_HINT.put(p.getUUID(), now);
		p.displayClientMessage(Component.translatable("font.tears-of-ink.incomplete", miss.size()).withStyle(ChatFormatting.GOLD), true);
		var dust = new DustParticleOptions(new Vector3f(1f, 0.6f, 0.1f), 1.2f);
		for (BlockPos m : miss) {
			p.serverLevel().sendParticles(p, dust, true, m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0);
		}
	}

	// ===== Возвышение =====
	/** Ресурс линии: Кровь — Багряный Цветок, Чернила — Частичка Души, Шпиль — Символ Доблести. */
	public static Item resource(ItemStack weapon) {
		if (weapon.getItem() instanceof SoulShieldItem) return ModItems.VALOR_SIGIL;
		if (weapon.getItem() instanceof OrdinaryArmorItem armor) return armor.line().ascensionResource();
		HunterType line = HunterType.SPIRE;
		if (weapon.getItem() instanceof ArsenalWeaponItem a) line = a.line();
		else if (weapon.getItem() instanceof OrdinaryWeaponItem o) line = o.line();
		else if (weapon.getItem() instanceof HunterWeaponItem) line = HunterWeaponItem.line(weapon);
        else if (weapon.getItem() instanceof com.tarkrakov.tearsofink.weapon.ranged.RangedItem r) line=switch(r.kind){case DAGGER->HunterType.BLOOD;case CROSSBOW->HunterType.INK;case PISTOL->HunterType.SPIRE;};
		return switch (line) {
			case BLOOD -> ModItems.CRIMSON_FLOWER;
			case INK -> ModItems.HOPE_MOTE;
			default -> ModItems.VALOR_SIGIL;
		};
	}

	private record Price(Item material, int pigment, int count) {}

	private static Price price(ItemStack gear, int tier) {
		if (gear.getItem() instanceof SoulShieldItem) {
			var next = ShieldAscension.of(gear).next();
			return next == null ? null : new Price(resource(gear), next.pigment, next.sigils);
		}
		if (tier >= Gear.TIERS - 1) return null;
		if (gear.getItem() instanceof OrdinaryArmorItem) return new Price(resource(gear), tier == 0 ? ARMOR_CONTRAST_PIGMENT : ARMOR_RUBRICS_PIGMENT,
				tier == 0 ? 0 : ARMOR_RUBRICS_RESOURCE);
		return new Price(resource(gear), PIGMENT_COST[tier], RESOURCE_COST[tier]);
	}

	private static int tier(ItemStack gear) {
		if (gear.getItem() instanceof SoulShieldItem) return ShieldAscension.of(gear).ordinal();
		return gear.getItem() instanceof OrdinaryArmorItem armor ? armor.tier(gear).ordinal() : Gear.tier(gear);
	}

	/** The caller validates the font before attempting the inventory transaction. */
	static boolean tryUpgrade(ServerPlayer player, ItemStack gear) {
		if (gear != player.getMainHandItem() || !accepts(gear)) return false;
		int current = tier(gear);
		Price cost = price(gear, current);
		if (cost == null) return false;
		if (!player.getAbilities().instabuild) {
			if (count(player, ModItems.PIGMENT) < cost.pigment()
					|| (cost.count() > 0 && count(player, cost.material()) < cost.count())) return false;
			take(player, ModItems.PIGMENT, cost.pigment());
			take(player, cost.material(), cost.count());
		}
		if (gear.getItem() instanceof OrdinaryArmorItem armor) {
			armor.setTier(gear, OrdinaryArmorItem.Tier.values()[current + 1]);
		} else if (gear.getItem() instanceof SoulShieldItem) {
			ShieldAscension.of(gear).next().apply(gear);
		} else {
			Gear.setTier(gear, current + 1);
		}
		player.getInventory().setChanged();
		return true;
	}

	private static void ascend(ServerPlayer p, ItemStack weapon, BlockPos c) {
		int tier = tier(weapon);
		Price price = price(weapon, tier);
		if (price == null) {
			p.displayClientMessage(Component.translatable("font.tears-of-ink.max").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (!tryUpgrade(p, weapon)) {
			var cost = price.count() == 0 ? Component.translatable("font.tears-of-ink.pigment_cost", price.pigment())
					: Component.translatable("font.tears-of-ink.cost", price.pigment(), price.count(),
							new ItemStack(price.material()).getHoverName());
			p.displayClientMessage(cost.withStyle(ChatFormatting.RED), true);
			p.playNotifySound(SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.3f, 1.6f);
			return;
		}
		if (FateProgress.qualifyingTier(weapon, Vows.vow(p)) > 0) {
			FateProgress.mark(p, FateProgress.Goal.FONT, FateProgress.Goal.GEAR, FateProgress.Goal.CONTRAST);
			if (tier + 1 >= 2) FateProgress.mark(p, FateProgress.Goal.RUBRICS);
		} else {
			FateProgress.mark(p, FateProgress.Goal.FONT, FateProgress.Goal.GEAR);
		}
		ServerLevel level = p.serverLevel();
		boolean ink = activeFor(level).get(c).color == INK;
		level.sendParticles(ink ? ParticleTypes.SQUID_INK : ParticleTypes.END_ROD, c.getX() + 0.5, c.getY() + 1.2, c.getZ() + 0.5,
				40, 0.6, 0.8, 0.6, 0.05);
		level.playSound(null, c, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1f, ink ? 0.7f : 1.3f);
		p.displayClientMessage(Component.translatable("font.tears-of-ink.ascended", weapon.getHoverName(),
				Component.translatable("gear.tears-of-ink.tier." + (tier + 1))).withStyle(ChatFormatting.AQUA), false);
	}

	private static int count(ServerPlayer p, Item item) {
		int n = 0;
		for (ItemStack s : p.getInventory().items) if (s.is(item)) n += s.getCount();
		return n;
	}

	private static void take(ServerPlayer p, Item item, int amount) {
		for (ItemStack s : p.getInventory().items) {
			if (amount <= 0) return;
			if (!s.is(item)) continue;
			int t = Math.min(amount, s.getCount());
			s.shrink(t);
			amount -= t;
		}
	}

	/** Контракт выполнен: очки к Символу Доблести (средний 1, сложный 2), каждые POINTS_PER_SIGIL — Символ. */
	public static void onContract(ServerPlayer p, int rank) {
		int add = SIGIL_POINTS[Math.min(rank, SIGIL_POINTS.length - 1)];
		if (add <= 0) return;
		int before = p.getAttachedOrCreate(HARD_CONTRACTS), n = before + add;
		p.setAttached(HARD_CONTRACTS, n);
		if (n / POINTS_PER_SIGIL > before / POINTS_PER_SIGIL) {
			ItemStack s = new ItemStack(ModItems.VALOR_SIGIL);
			if (!p.getInventory().add(s)) p.drop(s, false);
			p.sendSystemMessage(Component.translatable("font.tears-of-ink.sigil").withStyle(ChatFormatting.GOLD));
		} else {
			p.sendSystemMessage(Component.translatable("font.tears-of-ink.sigil_progress", n % POINTS_PER_SIGIL,
					POINTS_PER_SIGIL).withStyle(ChatFormatting.GRAY));
		}
	}
}
