package com.tarkrakov.tearsofink.client.pantheon;

import com.tarkrakov.tearsofink.pantheon.PantheonAltarMenu;
import com.tarkrakov.tearsofink.pantheon.PantheonMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Uses the vanilla inventory panel and widgets. */
public final class PantheonAltarScreen extends AbstractContainerScreen<PantheonAltarMenu> {
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final String LANG = "gui.tears-of-ink.pantheon.ritual.";
    private static final int TEXT = 0x404040, LOCKED_TEXT = 0x842424;
    private Button start, stop, difficulty;
    private PantheonMode tooltipMode;
    private boolean tooltipLocked, tooltipPractice;

    public PantheonAltarScreen(PantheonAltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = PantheonAltarMenu.INVENTORY_TOP + 96;
        inventoryLabelY = PantheonAltarMenu.INVENTORY_TOP + 2;
    }

    @Override protected void init() {
        super.init();
        tooltipMode = null;
        difficulty = addRenderableWidget(Button.builder(Component.empty(),
                button -> click(PantheonAltarMenu.NEXT_MODE)).bounds(leftPos + 77, topPos + 20, 91, 20).build());
        start = addRenderableWidget(Button.builder(Component.translatable(LANG + "start_short"),
                button -> click(PantheonAltarMenu.START)).bounds(leftPos + 8, topPos + 85, 78, 20).build());
        stop = addRenderableWidget(Button.builder(Component.translatable(LANG + "stop_short"),
                button -> click(PantheonAltarMenu.STOP)).bounds(leftPos + 90, topPos + 85, 78, 20).build());
        refresh();
    }

    private void click(int button) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private void refresh() {
        start.active = menu.canStart();
        stop.active = menu.canStop();
        difficulty.active = menu.canSelectMode();
        PantheonMode mode = menu.mode();
        if (mode == tooltipMode && menu.lockedMode() == tooltipLocked && menu.practice() == tooltipPractice) return;
        tooltipMode = mode;
        tooltipLocked = menu.lockedMode();
        tooltipPractice = menu.practice();
        difficulty.setMessage(Component.translatable(mode.translationKey()));
        var details = Component.translatable(LANG + "mode_hint", PantheonMode.HEALTH_CAP);
        if (tooltipLocked) details.append("\n").append(unlockCondition(mode));
        if (tooltipPractice) details.append("\n").append(Component.translatable(LANG + "practice_hint"));
        difficulty.setTooltip(Tooltip.create(details));
    }

    private static Component unlockCondition(PantheonMode mode) {
        PantheonMode prerequisite = mode.prerequisite();
        return prerequisite == null ? Component.empty()
                : Component.translatable(LANG + "unlock", Component.translatable(prerequisite.translationKey()));
    }

    private static Component reward(PantheonMode mode) {
        return switch (mode) {
            case NORMAL -> Component.translatable(LANG + "reward_normal");
            case BLOODLUST -> Component.translatable(LANG + "reward_blood", mode.bloodPercent());
            case FRENZY -> Component.translatable(LANG + "reward_ink", mode.inkPercent());
            case ASCENSION_1, ASCENSION_2, ASCENSION_3 ->
                    Component.translatable(LANG + "reward_ascension", mode.resourcePercent(), mode.pigmentPercent());
        };
    }

    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(font, Component.translatable(LANG + "relic"), 8, 26, TEXT, false);
        PantheonMode mode = menu.mode();
        g.drawString(font, Component.translatable(LANG + "modifiers", mode.healthPercent(), mode.damagePercent(),
                mode.cooldownPercent()), 8, 45, TEXT, false);
        g.drawString(font, reward(mode), 8, 57, TEXT, false);
        Component status = menu.lockedMode() ? unlockCondition(mode)
                : Component.translatable(LANG + (menu.sceneRetained() ? "retained" : menu.ritualActive() ? "active_short"
                : menu.practice() && menu.canStart() ? "practice" : menu.canStart() ? "ready"
                : menu.canEditRelic() ? "empty" : "unavailable"));
        g.drawString(font, status, 8, 72, menu.lockedMode() ? LOCKED_TEXT : TEXT, false);
    }

    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos, inventoryTop = y + PantheonAltarMenu.INVENTORY_TOP;
        g.blit(CHEST, x, y, 0, 0, imageWidth, 17);
        g.fill(x, y + 17, x + imageWidth, inventoryTop, 0xff373737);
        g.fill(x + 1, y + 17, x + imageWidth - 1, inventoryTop, 0xffc6c6c6);
        g.fill(x + 1, y + 17, x + 3, inventoryTop, 0xffffffff);
        g.fill(x + imageWidth - 3, y + 17, x + imageWidth - 1, inventoryTop, 0xff555555);
        g.blit(CHEST, x, inventoryTop, 0, 126, imageWidth, 96);
        int sx = x + PantheonAltarMenu.RELIC_X, sy = y + PantheonAltarMenu.RELIC_Y;
        g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xffffffff);
        g.fill(sx - 1, sy - 1, sx + 16, sy + 16, 0xff555555);
        g.fill(sx, sy, sx + 16, sy + 16, menu.canEditRelic() ? 0xff8b8b8b : 0xff666666);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        refresh();
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
