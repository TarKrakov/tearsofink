package com.tarkrakov.tearsofink.weapon.forge;

import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.item.OrdinaryArmorItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Окно Проклятого алтаря: оружие + реагент (сгустки крови / чернила) + усилитель (Кристалл крови / Чернильный отголосок).
 * Кнопки: 0–2 — выбрать слот, 3 — пробудить (и перебросить), 4 — оставить выпавшее, 5 — усилить свойство слота на уровень.
 * Выпавшее не записано, пока не нажато «Оставить»; ушёл — старое остаётся, ресурсы потрачены.
 */
public class CursedAltarMenu extends AbstractContainerMenu {
	public static final int BTN_AWAKEN = 3, BTN_KEEP = 4, BTN_EMPOWER = 5;
	/** Выпавшее: -2 — ничего не бросали, -1 — «ничего не пробудилось», 0+ — номер свойства. */
	public static final int D_SLOT = 0, D_PENDING = 1, D_LEVEL = 2, D_COUNT = 3;
	private static final int WEAPON = 0, REAGENT = 1, CATALYST = 2, INV_START = 3, INV_END = 39;

	private final SimpleContainer items = new SimpleContainer(3);
	private final ContainerData data;
	private final ContainerLevelAccess access;
	private ItemStack observedEquipment = ItemStack.EMPTY;

	private static boolean accepts(ItemStack stack) {
		return !stack.isEmpty() && (Gear.ours(stack) || stack.getItem() instanceof OrdinaryArmorItem);
	}

	public CursedAltarMenu(int id, Inventory inventory) {
		this(id, inventory, ContainerLevelAccess.NULL);
	}

	public CursedAltarMenu(int id, Inventory inventory, ContainerLevelAccess access) {
		super(ModForge.ALTAR_MENU, id);
		this.access = access;
		this.data = new SimpleContainerData(D_COUNT);
		data.set(D_PENDING, -2);
		if (!inventory.player.level().isClientSide) items.addListener(container -> checkEquipment());
		addDataSlots(data);
		addSlot(new Slot(items, WEAPON, 12, 20) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return accepts(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		addSlot(new Slot(items, REAGENT, 12, 44) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return Awakening.reagentIsBlood(stack) != null;
			}
		});
		addSlot(new Slot(items, CATALYST, 12, 68) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return Awakening.catalystIsBlood(stack) != null;
			}
		});
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			addSlot(new Slot(inventory, col, 8 + col * 18, 162));
		}
	}

	// ===== Для окна =====
	public ItemStack weapon() {
		return items.getItem(WEAPON);
	}

	public boolean canAwaken() {
		ItemStack gear = weapon();
		ItemStack reagent = items.getItem(REAGENT);
		return selected() >= 0 && selected() < Awakening.slots(gear)
				&& Awakening.reagentIsBlood(reagent) != null && reagent.getCount() >= Awakening.cost(gear);
	}

	public boolean canEmpower() {
		ItemStack gear = weapon();
		if (selected() < 0 || selected() >= Awakening.slots(gear)) return false;
		Awakening.Slot property = Awakening.get(gear, selected());
		Boolean blood = Awakening.catalystIsBlood(items.getItem(CATALYST));
		return property != null && Awakening.allowedOn(gear, property.awakening())
				&& property.level() < Awakening.MAX_LEVEL && blood != null && blood == property.awakening().blood;
	}

	public int selected() {
		return data.get(D_SLOT);
	}

	public int pending() {
		return data.get(D_PENDING);
	}

	public int pendingLevel() {
		return data.get(D_LEVEL);
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (!(player instanceof ServerPlayer sp) || !sp.isAlive() || sp.isSpectator() || !stillValid(sp)) return false;
		checkEquipment();
		ItemStack weapon = items.getItem(WEAPON);
		if (id >= 0 && id < 3) {
			if (weapon.isEmpty() || id >= Awakening.slots(weapon)) return false;
			if (id != data.get(D_SLOT)) clearPending();
			data.set(D_SLOT, id);
			return true;
		}
		if (data.get(D_SLOT) < 0 || data.get(D_SLOT) >= Awakening.slots(weapon)) return false;
		switch (id) {
			case BTN_AWAKEN -> {
				ItemStack reagent = items.getItem(REAGENT);
				Boolean blood = Awakening.reagentIsBlood(reagent);
				int cost = Awakening.cost(weapon);
				if (!canAwaken() || blood == null) return false;
				var random = sp.getRandom();
				Awakening candidate = Awakening.random(blood, weapon, random);
				if (candidate == null) return false;
				reagent.shrink(cost);
				Awakening.addRoll(weapon);
				if (random.nextFloat() < Awakening.NOTHING_CHANCE) {
					data.set(D_PENDING, -1);
					data.set(D_LEVEL, 0);
				} else {
					data.set(D_PENDING, candidate.ordinal());
					data.set(D_LEVEL, random.nextFloat() < Awakening.LEVEL_TWO_CHANCE ? 2 : 1);
				}
				sound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.9f);
			}
			case BTN_KEEP -> {
				int index = data.get(D_PENDING);
				int level = data.get(D_LEVEL);
				if (index < 0 || index >= Awakening.values().length || level < 1 || level > 2) return false;
				Awakening candidate = Awakening.values()[index];
				if (!Awakening.allowedOn(weapon, candidate)) return false;
				Awakening.set(weapon, data.get(D_SLOT),
						new Awakening.Slot(candidate, level));
				com.tarkrakov.tearsofink.prologue.FateProgress.mark(sp, com.tarkrakov.tearsofink.prologue.FateProgress.Goal.ALTAR);
				if (Gear.ours(weapon)) com.tarkrakov.tearsofink.prologue.FateProgress.mark(sp,
						com.tarkrakov.tearsofink.prologue.FateProgress.Goal.AWAKENING);
				clearPending();
				sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f);
			}
			case BTN_EMPOWER -> {
				if (!canEmpower()) return false;
				Awakening.Slot property = Awakening.get(weapon, selected());
				ItemStack cat = items.getItem(CATALYST);
				cat.shrink(1);
				Awakening.set(weapon, selected(), new Awakening.Slot(property.awakening(), property.level() + 1));
				sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.3f);
			}
			default -> {
				return false;
			}
		}
		items.setChanged();
		broadcastChanges();
		return true;
	}

	private void checkEquipment() {
		if (observedEquipment == weapon()) return;
		observedEquipment = weapon();
		data.set(D_SLOT, 0);
		clearPending();
	}

	private void clearPending() {
		data.set(D_PENDING, -2);
		data.set(D_LEVEL, 0);
	}

	private void sound(net.minecraft.sounds.SoundEvent e, float pitch) {
		access.execute((level, pos) -> level.playSound(null, pos, e, SoundSource.BLOCKS, 0.8f, pitch));
	}

	@Override
	public void removed(Player player) {
		clearPending();
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, items));
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, ModBlocks.CURSED_ALTAR);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (index < INV_START) {
			if (!moveItemStackTo(stack, INV_START, INV_END, true)) return ItemStack.EMPTY;
		} else if (accepts(stack)) {
			if (!moveItemStackTo(stack, WEAPON, WEAPON + 1, false)) return ItemStack.EMPTY;
		} else if (Awakening.reagentIsBlood(stack) != null) {
			if (!moveItemStackTo(stack, REAGENT, REAGENT + 1, false)) return ItemStack.EMPTY;
		} else if (Awakening.catalystIsBlood(stack) != null) {
			if (!moveItemStackTo(stack, CATALYST, CATALYST + 1, false)) return ItemStack.EMPTY;
		} else {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		return copy;
	}
}
