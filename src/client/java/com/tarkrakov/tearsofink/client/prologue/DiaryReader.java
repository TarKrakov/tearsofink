package com.tarkrakov.tearsofink.client.prologue;

import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

import static com.tarkrakov.tearsofink.client.prologue.DiaryPagination.*;

final class DiaryReader {
	static final int TITLE = 0x5A1018;
	static final float TEXT_SCALE = .9f;
	static final int BODY_STEP = 10;
	private static final int LEGACY_WIDTH = 130;

	record Line(FormattedCharSequence glyphs, int start, int end) {}
	record Book(List<Row<FormattedCharSequence>> rows, List<Page> pages, int[] tops, int height) {
		int rowAt(int y) {
			int index = java.util.Arrays.binarySearch(tops, y);
			return index >= 0 ? index : Math.max(0, -index - 2);
		}
	}

	/** Minecraft measures the styled runs. Recover logical ranges before visual/bidi ordering. */
	static List<Line> wrap(Font font, Component component, int width) {
		String source = component.getString();
		List<Line> lines = new ArrayList<>();
		int cursor = 0;
		for (var line : font.getSplitter().splitLines(component, Math.max(1, width), Style.EMPTY)) {
			String text = line.getString();
			int start = source.indexOf(text, cursor);
			if (start < 0) throw new IllegalStateException("Diary font splitter changed logical text");
			cursor = start + text.length();
			lines.add(new Line(Language.getInstance().getVisualOrder(line), start, cursor));
		}
		return lines;
	}

	static Book layout(Font font, DiaryContent content, int width, int leftHeight, int rightHeight) {
		List<Row<FormattedCharSequence>> rows = new ArrayList<>();
		add(font, rows, DiaryContent.TITLE_ID, content.title(), width, true, 0);
		for (var block : content.blocks()) {
			if (block.kind() == DiaryContent.Kind.DIVIDER) {
				rows.add(new Row<>(new Anchor(block.id(), 0), 0, null, BODY_STEP, 5, false));
			} else {
				add(font, rows, block.id(), block.text(), width, block.kind() == DiaryContent.Kind.HEADING, 5);
			}
		}
		int[] tops = new int[rows.size()];
		int y = 0;
		for (int i = 0; i < rows.size(); i++) {
			var row = rows.get(i);
			if (i > 0) y += row.gap();
			tops[i] = y;
			y += row.height();
		}
		return new Book(List.copyOf(rows), pages(rows, leftHeight, rightHeight), tops, y);
	}

	private static void add(Font font, List<Row<FormattedCharSequence>> into, String id,
							Component text, int width, boolean heading, int gap) {
		if (heading) text = text.copy().withStyle(style -> style.withBold(true).withColor(TITLE));
		var lines = wrap(font, text, width);
		int step = BODY_STEP + (heading ? 1 : 0);
		if (lines.isEmpty()) {
			into.add(new Row<>(new Anchor(id, 0), 0, FormattedCharSequence.EMPTY, step, gap, heading));
		}
		for (Line line : lines) {
			into.add(new Row<>(new Anchor(id, line.start()), line.end(), line.glyphs(), step, gap, heading));
			gap = 0;
		}
	}

	/** Exact A capacities and widow rule. Used exclusively by the existing entry#part protocol. */
	static List<DiaryReadCoverage.Part> legacyParts(Font font, Component title, String rawBody) {
		Component body = DiaryRecipeLinks.decorate(Component.literal(rawBody));
		var heading = wrap(font, title, LEGACY_WIDTH);
		var lines = wrap(font, body, LEGACY_WIDTH);
		String plainBody = body.getString();
		List<DiaryReadCoverage.Part> parts = new ArrayList<>();
		int offset = 0;
		do {
			int count = parts.isEmpty() ? heading.size() : 0;
			int textStart = count == 0 ? 27 : 23 + count * 12 + 8;
			int capacity = Math.max(1, (220 - 9 - textStart) / 11 + 1);
			int length = Math.min(capacity, lines.size() - offset);
			int tail = lines.size() - offset - length;
			if (tail > 0 && tail <= 2 && length >= 7) length -= 4 - tail;
			var requiredTitle = parts.isEmpty() ? DiaryReadCoverage.glyphs(title.getString(), 0, title.getString().length())
					: new java.util.BitSet();
			var requiredBody = new java.util.BitSet();
			for (var line : lines.subList(offset, offset + length)) {
				requiredBody.or(DiaryReadCoverage.glyphs(plainBody, line.start(), line.end()));
			}
			parts.add(new DiaryReadCoverage.Part(requiredTitle, requiredBody));
			offset += length;
		} while (offset < lines.size());
		return List.copyOf(parts);
	}
}
