package com.tarkrakov.tearsofink.client.prologue;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static org.lwjgl.glfw.GLFW.*;

/** Scrollable titles drawn in GUI pixels, with the same clipped viewport for drawing and input. */
final class DiaryIndexList extends AbstractWidget {
	private static final int PADDING = 2, MARK_WIDTH = 9;
	private static final int INK = 0x2A1E2C, FADED = 0x6E5E62;
	private final Font font;
	private final int lineHeight;
	private final DiaryLayout.Bounds viewport;
	private final DiaryNavigation.IndexPosition position;
	private final Consumer<String> open;
	private List<Row> rows = List.of();
	private List<FormattedCharSequence> empty = List.of();
	private int contentHeight;

	private record Row(DiaryCatalog.Entry entry, List<FormattedCharSequence> lines, boolean fresh, int top, int bottom) {}

	DiaryIndexList(Font font, DiaryLayout.Bounds viewport, Component label, DiaryNavigation.IndexPosition position,
			Consumer<String> open) {
		super(viewport.left(), viewport.top(), viewport.width(), viewport.height(), label);
		this.font = font;
		this.lineHeight = DiaryReader.BODY_STEP;
		this.viewport = viewport;
		this.position = position;
		this.open = open;
	}

	void update(List<DiaryCatalog.Entry> entries, Set<String> fresh, Component emptyMessage) {
		List<Row> result = new ArrayList<>();
		int top = 0;
		for (var entry : entries) {
			var lines = font.split(Component.literal(entry.title()), DiaryScreen.textWidth(getWidth() - 2 * PADDING - MARK_WIDTH));
			int bottom = top + Math.max(1, lines.size()) * lineHeight + 2 * PADDING;
			result.add(new Row(entry, lines, fresh.contains(entry.id()), top, bottom));
			top = bottom;
		}
		rows = List.copyOf(result);
		empty = rows.isEmpty() ? font.split(emptyMessage, DiaryScreen.textWidth(getWidth() - 2 * PADDING)) : List.of();
		contentHeight = empty.isEmpty() ? top : empty.size() * lineHeight + 2 * PADDING;
		scrollTo(position.scroll);
		if (selectedIndex() < 0) position.selected = null;
	}

	private void scrollTo(double offset) {
		position.scroll = DiaryLayout.clampScroll(offset, contentHeight, viewport.height());
	}

	private int offset() { return (int) position.scroll; }

	private int selectedIndex() {
		for (int i = 0; i < rows.size(); i++) {
			if (rows.get(i).entry().id().equals(position.selected)) return i;
		}
		return -1;
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int x = viewport.left(), top = viewport.top(), right = viewport.right(), bottom = viewport.bottom();
		g.fill(x, top, right, bottom, 0x38C39669);
		if (isFocused()) g.renderOutline(x, top, viewport.width(), viewport.height(), 0xFF855342);
		g.enableScissor(x, top, right, bottom);
		int y = top + PADDING - offset();
		for (var line : empty) {
			DiaryScreen.drawText(g, font, line, x + PADDING, y, FADED);
			y += lineHeight;
		}
		boolean hover = viewport.contains(mouseX, mouseY);
		for (Row row : rows) {
			y = top + row.top() - offset();
			int end = top + row.bottom() - offset();
			if (end <= top) continue;
			if (y >= bottom) break;
			boolean selected = isFocused() && row.entry().id().equals(position.selected);
			if (selected || (hover && mouseY >= y && mouseY < end)) g.fill(x, y, right, end, 0x80B48058);
			g.hLine(x + PADDING, right - PADDING, end - 1, 0x407B5036);
			for (int i = 0; i < row.lines().size(); i++) {
				DiaryScreen.drawText(g, font, row.lines().get(i), x + PADDING, y + PADDING + i * lineHeight, INK);
			}
			if (row.fresh()) DiaryScreen.dot(g, right - MARK_WIDTH / 2, y + PADDING + font.lineHeight / 2);
		}
		if (contentHeight > viewport.height() && viewport.height() > 1) {
			int thumb = Math.min(viewport.height() - 1, Math.max(5, viewport.height() * viewport.height() / contentHeight));
			int thumbY = top + (int) (position.scroll * (viewport.height() - thumb) / (contentHeight - viewport.height()));
			g.fill(right - 2, thumbY, right, thumbY + thumb, 0xFF986B51);
		}
		g.disableScissor();
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (!viewport.contains(x, y) || vertical == 0 || contentHeight <= viewport.height()) return false;
		scrollTo(position.scroll - vertical * 3 * lineHeight);
		return true;
	}

	@Override
	public void onClick(double x, double y) {
		if (!viewport.contains(x, y)) return;
		double rowY = y - viewport.top() + offset();
		for (Row row : rows) {
			if (rowY >= row.top() && rowY < row.bottom()) {
				position.selected = row.entry().id();
				open.accept(position.selected);
				return;
			}
		}
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
		// The screen plays the diary turn sound when a row is opened.
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (rows.isEmpty()) return false;
		int current = selectedIndex();
		if (key == GLFW_KEY_UP || key == GLFW_KEY_DOWN) {
			int next = current < 0 ? (key == GLFW_KEY_UP ? rows.size() - 1 : 0)
					: Math.clamp(current + (key == GLFW_KEY_UP ? -1 : 1), 0, rows.size() - 1);
			Row row = rows.get(next);
			position.selected = row.entry().id();
			if (row.top() < offset() || row.bottom() - row.top() > viewport.height()) scrollTo(row.top());
			else if (row.bottom() > offset() + viewport.height()) scrollTo(row.bottom() - viewport.height());
			return true;
		}
		if (key == GLFW_KEY_ENTER || key == GLFW_KEY_KP_ENTER) {
			position.selected = rows.get(Math.max(0, current)).entry().id();
			open.accept(position.selected);
			return true;
		}
		return false;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
		int selected = selectedIndex();
		if (selected >= 0) output.add(NarratedElementType.HINT, rows.get(selected).entry().title());
	}
}
