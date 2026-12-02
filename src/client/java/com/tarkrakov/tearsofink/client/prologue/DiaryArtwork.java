package com.tarkrakov.tearsofink.client.prologue;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class DiaryArtwork {
	private static final int COVER = 0xFF49303A, EDGE = 0xFF80605A, SEAM = 0xFFB88C68;
	private static final int PAPER_TOP = 0xFFF4E4C4, PAPER_BOTTOM = 0xFFE4D2AA;
	private static final int FIELD = 0xFFF0DABC, FOCUS = 0xFF792E37;
	private static final int ATLAS_WIDTH = 512, ATLAS_HEIGHT = 256;
	private static final ResourceLocation ATLAS =
			TearsOfInk.id("textures/gui/diary_stage_b_paper.png");
	private static final ResourceLocation FEATHER =
			TearsOfInk.id("textures/gui/diary_feather.png");

	private static final ResourceLocation ORIGINAL = TearsOfInk.id("textures/gui/diary_base.png");

	static boolean hasPaper(ResourceManager resources) {
		return resources.getResource(ATLAS).isPresent();
	}

	static void book(GuiGraphics g, DiaryLayout layout, boolean customPaper, boolean feather, double seconds) {
		var b = layout.book();
		int x = b.left(), y = b.top(), r = b.right(), bottom = b.bottom();
		g.fill(x + 2, y + 3, r + 2, bottom + 3, 0x880C0810);
		g.fill(x, y, r, bottom, COVER);
		g.renderOutline(x, y, b.width(), b.height(), EDGE);
		int middle = (x + r) / 2;
		if (layout.spread()) {
			paper(g, x + 3, y + 3, middle, bottom - 4, customPaper, 0);
			paper(g, middle, y + 3, r - 3, bottom - 4, customPaper, 256);
			g.fillGradient(middle - 7, y + 30, middle + 7, bottom - 24, 0x20A1694E, 0x489A654B);
			g.vLine(middle, y + 29, bottom - 25, SEAM);
		} else {
			paper(g, x + 3, y + 3, r - 3, bottom - 4, customPaper, 0);
		}
		g.hLine(x + 4, r - 5, bottom - 4, SEAM);
		if (feather && !customPaper && b.width() >= 260) {
			// The authored wax seal, sampled in its original paper color.
			g.blit(ORIGINAL, r - 65, bottom - 24, 197, 217, 22, 20, 256, 256);
		}
		if (feather && b.width() >= 150) {
			g.pose().pushPose();
			g.pose().translate(r - 26, y + 3, 0);
			float scale = b.height() < 150 ? .17f : .19f;
			g.pose().scale(scale, scale, 1);
			PaperMotion.layer(g, FEATHER, 0, 0, 60, 150, 1.5f, 1.5f,
					PaperMotion.sway(seconds, 4.8, 1.25, 0.0, 0.10));
			g.pose().popPose();
		}
	}

	private static void paper(GuiGraphics g, int x, int y, int r, int b, boolean custom, int u) {
		if (custom) g.blit(ATLAS, x, y, r - x, b - y, (float) u, 0, 256, 256, ATLAS_WIDTH, ATLAS_HEIGHT);
		else {
			int end = Math.max(y, b - 22);
			g.fillGradient(x, y, r, end, PAPER_TOP, PAPER_BOTTOM);
			g.fill(x, end, r, b, PAPER_BOTTOM);
		}
	}

	static void search(GuiGraphics g, DiaryLayout.Bounds b, boolean focused) {
		g.fill(b.left(), b.top(), b.right(), b.bottom(), FIELD);
		g.renderOutline(b.left(), b.top(), b.width(), b.height(), focused ? FOCUS : SEAM);
	}
}
