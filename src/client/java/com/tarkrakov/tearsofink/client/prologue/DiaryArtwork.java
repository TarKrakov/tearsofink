package com.tarkrakov.tearsofink.client.prologue;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class DiaryArtwork {
	private static final ResourceLocation BOOK = TearsOfInk.id("textures/gui/diary_double_without_feather.png");
	private static final ResourceLocation FEATHER = TearsOfInk.id("textures/gui/diary_feather.png");
	private static final int FIELD = 0xFFEAD8B5, FOCUS = 0xFF792E37, EDGE = 0xFFB88C68;

	static void book(GuiGraphics g, DiaryLayout layout, double seconds) {
		var uv = layout.source();
		g.pose().pushPose();
		g.pose().translate(layout.x(), layout.y(), 0);
		g.pose().scale(layout.scale(), layout.scale(), 1);
		g.pose().translate(-uv.left(), -uv.top(), 0);
		int sourceWidth = layout.spread() ? uv.width() : 260 - uv.left();
		g.blit(BOOK, uv.left(), uv.top(), uv.left(), uv.top(), sourceWidth, uv.height(), 512, 256);
		if (!layout.spread()) g.blit(BOOK, 260, 0, 455, 0, 7, uv.height(), 512, 256);
		if (layout.spread()) {
			PaperMotion.layer(g, FEATHER, 428, 2, 60, 150, 429.5f, 3.5f,
					PaperMotion.sway(seconds, 4.8, 1.25, 0.0, 0.10));
		}
		g.pose().popPose();
	}

	static void tab(GuiGraphics g, int x, int y, int w, int h, boolean hover, boolean pressed) {
		if (pressed) {
			g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x300F0309);
			g.hLine(x + 2, x + w - 3, y + 2, 0xB5180812);
			g.vLine(x + 2, y + 2, y + h - 3, 0xB5180812);
			g.hLine(x + 2, x + w - 3, y + h - 3, 0x80DF9BAB);
			g.vLine(x + w - 3, y + 2, y + h - 3, 0x80DF9BAB);
		} else if (hover) {
			g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x36F6AFCB);
		}
	}

	static void search(GuiGraphics g, DiaryLayout.Bounds b, boolean focused) {
		g.fill(b.left(), b.top(), b.right(), b.bottom(), FIELD);
		g.renderOutline(b.left(), b.top(), b.width(), b.height(), focused ? FOCUS : EDGE);
	}
}
