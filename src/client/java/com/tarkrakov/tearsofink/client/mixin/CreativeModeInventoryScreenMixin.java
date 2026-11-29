package com.tarkrakov.tearsofink.client.mixin;

import com.tarkrakov.tearsofink.client.prologue.PersonalPanelBounds;
import com.tarkrakov.tearsofink.prologue.PersonalSlots;
import com.tarkrakov.tearsofink.prologue.PrologueItems;
import com.tarkrakov.tearsofink.weapon.combat.WeaponLoadouts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Creative's player inventory tab wraps the real InventoryMenu slots, but
 * vanilla assigns its own coordinates to every wrapper, including extra slots. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends EffectRenderingInventoryScreen<AbstractContainerMenu>
        implements PersonalPanelBounds {
    @Shadow public abstract boolean isInventoryOpen();
    @Shadow private Slot destroyItemSlot;
    @Shadow private boolean hasClickedOutside;

    protected CreativeModeInventoryScreenMixin(AbstractContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Unique
    private boolean tearsofink$showPanels() {
        return isInventoryOpen() && minecraft != null && minecraft.player != null
                && PersonalSlots.fullPanel(minecraft.player);
    }

    @Inject(method = "selectTab", at = @At("RETURN"))
    private void tearsofink$relocateExtraSlots(CreativeModeTab tab, CallbackInfo ci) {
        if (!isInventoryOpen() || minecraft == null || minecraft.player == null) return;
        var original = minecraft.player.inventoryMenu;
        int end = WeaponLoadouts.MENU_START + 2;
        if (original.slots.size() < end || menu.slots.size() < end) return;
        boolean visible = tearsofink$showPanels();
        for (int i = PersonalSlots.INVENTORY_MENU_START; i < end; i++) {
            Slot real = original.getSlot(i);
            Slot wrapper = menu.getSlot(i);
            // Do not change slot order or the vanilla wrapper identity.
            CreativeSlotPosition position = (CreativeSlotPosition) wrapper;
            position.tearsofink$setX(visible ? real.x : -10000);
            position.tearsofink$setY(visible ? real.y : -10000);
        }
    }

    @Override
    public Rect2i tearsofink$personalPanelBounds() {
        return tearsofink$showPanels()
                ? new Rect2i(leftPos + PersonalSlots.PANEL_X, topPos + PersonalSlots.PANEL_Y,
                        PersonalSlots.PANEL_WIDTH, PersonalSlots.PANEL_HEIGHT) : null;
    }

    @Override
    public Rect2i tearsofink$loadoutPanelBounds() {
        return tearsofink$showPanels()
                ? new Rect2i(leftPos, topPos + WeaponLoadouts.SLOT_Y - 5, imageWidth, 26) : null;
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void tearsofink$drawPanels(GuiGraphics graphics, float partial, int mouseX, int mouseY, CallbackInfo ci) {
        Rect2i panel = tearsofink$personalPanelBounds();
        if (panel == null) return;
        int x = panel.getX(), y = panel.getY(), bottom = y + panel.getHeight();
        graphics.fill(x, y, x + panel.getWidth(), bottom, 0xD927222C);
        graphics.fill(x, y, x + panel.getWidth(), y + 1, 0xFFAC9272);
        graphics.fill(x, bottom - 1, x + panel.getWidth(), bottom, 0xFFAC9272);
        graphics.drawString(font, Component.translatable("gui.tears-of-ink.personal"), x + 4, y + 3, 0xE5D6BF, false);
        for (int i = 0; i < PersonalSlots.COUNT; i++) {
            int sx = leftPos + PersonalSlots.SLOT_X;
            int sy = topPos + PersonalSlots.SLOT_Y + PersonalSlots.SLOT_STEP * i;
            tearsofink$slotFrame(graphics, sx, sy);
            graphics.drawString(font, Component.translatable("gui.tears-of-ink.personal." + i),
                    sx + 21, sy + 4, PersonalSlots.available(minecraft.player, i) ? 0xF2E1CD : 0x918581, false);
        }
        Rect2i loadout = tearsofink$loadoutPanelBounds();
        int sy = topPos + WeaponLoadouts.SLOT_Y;
        graphics.fill(leftPos, loadout.getY(), leftPos + imageWidth, loadout.getY() + loadout.getHeight(), 0xFF27222C);
        graphics.fill(leftPos, loadout.getY(), leftPos + imageWidth, loadout.getY() + 1, 0xFFAC9272);
        graphics.drawString(font, Component.translatable("gui.tears-of-ink.loadout.active_label"), leftPos + 7, sy, 0xB0A29F, false);
        graphics.drawString(font, Component.translatable("gui.tears-of-ink.loadout.reserve"), leftPos + 7, sy + 10, 0xE5D6BF, false);
        tearsofink$slotFrame(graphics, leftPos + WeaponLoadouts.MAIN_X, sy);
        tearsofink$slotFrame(graphics, leftPos + WeaponLoadouts.OFF_X, sy);
    }

    @Unique
    private static void tearsofink$slotFrame(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8A7967);
        graphics.fill(x, y, x + 16, y + 16, 0xFF433C44);
    }

    @Unique
    private static boolean tearsofink$inside(Rect2i bounds, double x, double y) {
        return bounds != null && x >= bounds.getX() && x < bounds.getX() + bounds.getWidth()
                && y >= bounds.getY() && y < bounds.getY() + bounds.getHeight();
    }

    @Inject(method = "hasClickedOutside", at = @At("RETURN"), cancellable = true)
    private void tearsofink$keepPanelInside(double x, double y, int left, int top, int button,
                                          CallbackInfoReturnable<Boolean> cir) {
        if (tearsofink$inside(tearsofink$personalPanelBounds(), x, y)
                || tearsofink$inside(tearsofink$loadoutPanelBounds(), x, y)) {
            hasClickedOutside = false;
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void tearsofink$protectExtraSlots(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
        if (!isInventoryOpen() || minecraft == null || minecraft.player == null || minecraft.gameMode == null) return;
        var realMenu = minecraft.player.inventoryMenu;
        // Vanilla shift-click trash would iterate through our additional slots as well.
        if (slot != null && slot == destroyItemSlot && type == ClickType.QUICK_MOVE) {
            for (int i = 0; i < PersonalSlots.INVENTORY_MENU_START; i++) {
                realMenu.getSlot(i).set(ItemStack.EMPTY);
                minecraft.gameMode.handleCreativeModeItemAdd(ItemStack.EMPTY, i);
            }
            realMenu.broadcastChanges();
            ci.cancel();
            return;
        }
        if (slot == null) return;
        int index = menu.slots.indexOf(slot);
        if (index < PersonalSlots.INVENTORY_MENU_START || index >= WeaponLoadouts.MENU_START + 2) return;
        Slot real = realMenu.getSlot(index);
        if (!tearsofink$showPanels() || !real.isActive()) { ci.cancel(); return; }
        if (index == PersonalSlots.INVENTORY_MENU_START + PersonalSlots.PANTHEON_KEY) {
            ci.cancel();
            if (button == 1 && type == ClickType.PICKUP && menu.getCarried().isEmpty())
                minecraft.gameMode.handleInventoryMouseClick(realMenu.containerId, index, button, type, minecraft.player);
            return;
        }
        if (index == PersonalSlots.INVENTORY_MENU_START + PersonalSlots.DIARY && button == 1
                && type == ClickType.PICKUP && menu.getCarried().isEmpty() && real.hasItem()) {
            PrologueItems.openDiary.accept(minecraft.player);
            ci.cancel();
            return;
        }
        // Keep native creative pickup/swap/quick-move on real slot wrappers, with
        // server-side validation of the creative updates. Never throw/clone a keepsake
        // through creative's special direct-removal path.
        if (type == ClickType.THROW || type == ClickType.CLONE || !real.mayPickup(minecraft.player)) ci.cancel();
    }
}
