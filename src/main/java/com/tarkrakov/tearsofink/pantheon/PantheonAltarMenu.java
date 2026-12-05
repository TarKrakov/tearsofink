package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.block.ModBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The slot mirrors the altar. Only server-side transfers can change its canonical contents. */
public final class PantheonAltarMenu extends AbstractContainerMenu {
    public static final int START = 0, STOP = 1, NEXT_MODE = 2;
    public static final int RELIC_X = 55, RELIC_Y = 22, INVENTORY_TOP = 113;
    private static final int INSERT = 1, EXTRACT = 2, BEGIN = 4, END = 8, ACTIVE = 16, RETAINED = 32,
            SELECT_MODE = 64, LOCKED = 128, PRACTICE = 256;

    private final ServerLevel level;
    private final ContainerLevelAccess access;
    private final SimpleContainer relic = new SimpleContainer(1);
    private final DataSlot flags = DataSlot.standalone();
    private final DataSlot modeView = DataSlot.standalone();
    private final Player owner;
    private PantheonTrial shownRelic;
    private long seenRelicRevision;
    private PantheonMode selectedMode = PantheonMode.NORMAL;

    public PantheonAltarMenu(int id, Inventory inventory) { this(id, inventory, null); }

    PantheonAltarMenu(int id, Inventory inventory, ServerLevel level) {
        super(PantheonAltar.MENU, id);
        this.level = level;
        this.owner = inventory.player;
        access = level == null ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(level, PantheonAltar.POS);
        addSlot(new Slot(relic, 0, RELIC_X, RELIC_Y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_TOP + 14 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_TOP + 72));
        updateView();
        addDataSlot(flags);
        addDataSlot(modeView);
    }

    private void updateView() {
        if (level == null || !(owner instanceof ServerPlayer player)) return;
        PantheonTrial current = PantheonAltar.placed(level);
        long revision = PantheonAltar.relicRevision();
        if (current != shownRelic || revision != seenRelicRevision) {
            shownRelic = current;
            seenRelicRevision = revision;
            selectedMode = PantheonMode.NORMAL;
        }
        relic.setItem(0, current == null ? ItemStack.EMPTY : current.relicStack());
        PantheonMode activeMode = PantheonCombat.activeMode();
        boolean canStart = PantheonCombat.canStart(level);
        boolean selectMode = canStart && current != null && current.difficultyModes();
        boolean locked = canStart && current != null && !PantheonCombat.unlocked(player, current, selectedMode);
        modeView.set(PantheonMode.MENU_ORDER.indexOf(activeMode == null ? selectedMode : activeMode));
        flags.set((PantheonAltar.canInsert(level) ? INSERT : 0) | (PantheonAltar.canExtract(level) ? EXTRACT : 0)
                | (canStart && !locked ? BEGIN : 0)
                | (PantheonCombat.canStop(player) ? END : 0)
                | (PantheonCombat.activeCombat() || PantheonArena.preparing() ? ACTIVE : 0)
                | (PantheonCombat.sceneOwned() && !PantheonCombat.activeCombat() ? RETAINED : 0)
                | (selectMode ? SELECT_MODE : 0) | (locked ? LOCKED : 0)
                | ((activeMode == null ? PantheonCombat.practice(player) : PantheonCombat.activePractice()) ? PRACTICE : 0));
    }

    public PantheonMode mode() {
        int position = modeView.get();
        return position >= 0 && position < PantheonMode.MENU_ORDER.size()
                ? PantheonMode.MENU_ORDER.get(position) : PantheonMode.NORMAL;
    }

    public boolean canSelectMode() { return (flags.get() & SELECT_MODE) != 0; }
    public boolean lockedMode() { return (flags.get() & LOCKED) != 0; }
    public boolean practice() { return (flags.get() & PRACTICE) != 0; }
    public boolean canEditRelic() { return (flags.get() & (INSERT | EXTRACT)) != 0; }
    public boolean canStart() { return (flags.get() & BEGIN) != 0; }
    public boolean canStop() { return (flags.get() & END) != 0; }
    public boolean ritualActive() { return (flags.get() & ACTIVE) != 0; }
    public boolean sceneRetained() { return (flags.get() & RETAINED) != 0; }

    @Override public void broadcastChanges() {
        updateView();
        super.broadcastChanges();
    }

    @Override public boolean stillValid(Player player) {
        return player.isAlive() && !player.isSpectator() && (level == null || player.level() == level)
                && stillValid(access, player, ModBlocks.PANTHEON_ALTAR);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer sp) || level == null
                || sp.containerMenu != this || !stillValid(sp)) return false;
        PantheonTrial previous = shownRelic;
        long revision = seenRelicRevision;
        updateView();
        if (button != STOP && (previous != shownRelic || revision != seenRelicRevision)) {
            super.broadcastChanges();
            return false;
        }
        boolean handled = switch (button) {
            case START -> canStart() && PantheonCombat.start(sp, level, shownRelic, selectedMode);
            case STOP -> PantheonCombat.stop(sp, level);
            case NEXT_MODE -> {
                if (!canSelectMode()) yield false;
                int next = (PantheonMode.MENU_ORDER.indexOf(selectedMode) + 1) % PantheonMode.MENU_ORDER.size();
                selectedMode = PantheonMode.MENU_ORDER.get(next);
                yield true;
            }
            default -> false;
        };
        if (handled) broadcastChanges();
        return handled;
    }

    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (level != null && (!stillValid(player) || player.containerMenu != this)) return;
        if (index != 0) {
            super.clicked(index, button, type, player);
            return;
        }
        if (level == null || !(player instanceof ServerPlayer sp)) return;
        if (type == ClickType.PICKUP && (button == 0 || button == 1)) {
            PantheonAltar.transfer(sp, level, getCarried(), this::setCarried);
        } else if (type == ClickType.SWAP && (button >= 0 && button < 9 || button == 40)) {
            Inventory inventory = player.getInventory();
            PantheonAltar.transfer(sp, level, inventory.getItem(button), stack -> inventory.setItem(button, stack));
        } else if (type == ClickType.QUICK_MOVE) {
            int free = player.getInventory().getFreeSlot();
            if (free >= 0) PantheonAltar.transfer(sp, level, ItemStack.EMPTY, stack -> player.getInventory().setItem(free, stack));
        }
        updateView();
        broadcastFullState();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (level == null || !(player instanceof ServerPlayer sp) || !stillValid(player) || player.containerMenu != this
                || index <= 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem() && slot.mayPickup(player) && PantheonAltar.isRelic(slot.getItem())) {
            PantheonAltar.transfer(sp, level, slot.getItem(), slot::setByPlayer);
            updateView();
            broadcastFullState();
        }
        // Vanilla repeats quickMove until the source stops changing. One request transfers one relic.
        return ItemStack.EMPTY;
    }
}
