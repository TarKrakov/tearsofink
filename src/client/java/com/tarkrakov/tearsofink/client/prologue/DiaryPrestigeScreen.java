package com.tarkrakov.tearsofink.client.prologue;

import com.tarkrakov.tearsofink.client.pantheon.PrestigeClient;
import com.tarkrakov.tearsofink.pantheon.PrestigeReward;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

final class DiaryPrestigeScreen extends Screen {
    private static final String LANG = "diary.tears-of-ink.prestige.";
    private static final int PAPER = 0xFFEAD8B5;
    private static final int INK = 0xFF44262A;
    private final DiaryScreen diary;
    private final List<String> options;
    private Button titleButton;
    private Button effectButton;

    DiaryPrestigeScreen(DiaryScreen diary, List<String> pages) {
        super(Component.translatable(LANG + "menu"));
        this.diary = diary;
        var available = new ArrayList<String>();
        available.add("");
        PrestigeReward.ALL.stream().filter(reward -> pages.contains(reward.page()))
                .map(PrestigeReward::id).forEach(available::add);
        options = List.copyOf(available);
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(290, width - 18);
        int x = (width - buttonWidth) / 2;
        int y = height / 2 - 28;
        titleButton = addRenderableWidget(Button.builder(label(false), button -> cycle(false)).bounds(x, y, buttonWidth, 20).build());
        effectButton = addRenderableWidget(Button.builder(label(true), button -> cycle(true)).bounds(x, y + 24, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 50, y + 53, 100, 20).build());
        updateControls();
    }

    @Override
    public void tick() {
        updateControls();
    }

    private void updateControls() {
        boolean enabled = options.size() > 1 && minecraft.level != null && ModDimensions.hasLandsRules(minecraft.level);
        titleButton.active = enabled;
        effectButton.active = enabled;
        titleButton.setMessage(label(false));
        effectButton.setMessage(label(true));
    }

    private Component label(boolean cosmetic) {
        var reward = PrestigeReward.find(PrestigeClient.selected(cosmetic));
        Component value = Component.translatable(reward == null ? LANG + (cosmetic ? "no_effect" : "no_title")
                : cosmetic ? reward.effectKey() : reward.titleKey());
        return Component.translatable(LANG + (cosmetic ? "effect" : "title"), value);
    }

    private void cycle(boolean cosmetic) {
        int current = options.indexOf(PrestigeClient.selected(cosmetic));
        PrestigeClient.select(cosmetic, options.get((current + 1) % options.size()));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        int half = Math.min(153, width / 2 - 2);
        int middle = height / 2;
        graphics.fill(width / 2 - half, middle - 60, width / 2 + half, middle + 55, PAPER);
        graphics.drawCenteredString(font, this.title.copy().withStyle(style -> style.withColor(INK)),
                width / 2, middle - 48, INK);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(diary);
    }
}
