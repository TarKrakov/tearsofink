package com.tarkrakov.tearsofink.client.prologue;

import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.List;

import static com.tarkrakov.tearsofink.client.prologue.DiaryPagination.*;

final class DiaryReader {
	static final int TITLE = 0x5A1018;
	static final float TEXT_SCALE = .9f;
	static final int BODY_STEP = 10;

	record Line(FormattedCharSequence glyphs, int start, int end) {}
	record Run(FormattedCharSequence glyphs, int x, int y, int color) {}
	enum Tone { NONE, QUOTE, INFO, TABLE_HEADER, TABLE_ROW }
	record Panel(Tone tone, List<Run> runs, DiaryContent.Art art, DiaryContent.Grid grid, int width, int height) {}
	record Book(List<Row<FormattedCharSequence>> rows, List<Page> pages, int[] tops, int height,
				Map<Anchor, Panel> panels) {
		int rowAt(int y) {
			int index = java.util.Arrays.binarySearch(tops, y);
			return index >= 0 ? index : Math.max(0, -index - 2);
		}
	}

	/** Minecraft measures the styled runs. Recover logical ranges before visual/bidi ordering. */
	static List<Line> wrap(Font font, Component component, int width) {
		return wrap(font, component, width, 0);
	}

	private static List<Line> wrap(Font font, FormattedText component, int width, int origin) {
		String source = component.getString();
		List<Line> lines = new ArrayList<>();
		int cursor = 0;
		for (var line : font.getSplitter().splitLines(component, Math.max(1, width), Style.EMPTY)) {
			String text = line.getString();
			int start = source.indexOf(text, cursor);
			if (start < 0) throw new IllegalStateException("Diary font splitter changed logical text");
			cursor = start + text.length();
			lines.add(new Line(Language.getInstance().getVisualOrder(line), origin + start, origin + cursor));
		}
		return lines;
	}

	static Book layout(Font font, DiaryContent content, int width, int leftHeight, int rightHeight) {
		Map<Anchor, Panel> panels = new HashMap<>();
		int capacity = Math.max(12, Math.min(leftHeight, rightHeight) - 2);
		var rows = rows(font, content, width, capacity, Map.of(), panels);
		var pages = pages(rows, leftHeight, rightHeight);
		var cuts = sentenceCuts(content, rows, pages);
		if (!cuts.isEmpty()) {
			panels.clear();
			rows = rows(font, content, width, capacity, cuts, panels);
			pages = pages(rows, leftHeight, rightHeight);
		}
		int[] tops = new int[rows.size()];
		int y = 0;
		for (int i = 0; i < rows.size(); i++) {
			var row = rows.get(i);
			if (i > 0) y += row.gap();
			tops[i] = y;
			y += row.height();
		}
		return new Book(List.copyOf(rows), pages, tops, y, Map.copyOf(panels));
	}

	private static List<Row<FormattedCharSequence>> rows(Font font, DiaryContent content, int width, int capacity,
														  Map<String, Integer> cuts, Map<Anchor, Panel> panels) {
		List<Row<FormattedCharSequence>> rows = new ArrayList<>();
		add(font, rows, DiaryContent.TITLE_ID, content.title(), width, true, 0, 0);
		var rich = new DiaryRichLayout(font, width, capacity, rows, panels);
		for (var block : content.blocks()) {
			switch (block.kind()) {
				case DIVIDER -> rows.add(new Row<>(new Anchor(block.id(), 0), 0, null, BODY_STEP, 5, false));
				case PARAGRAPH, HEADING -> {
					int gap = content.structured() && content.presentation() == DiaryContent.Presentation.DOCUMENT
							&& block.kind() == DiaryContent.Kind.PARAGRAPH ? 8 : 5;
					add(font, rows, block.id(), block.text(), width, block.kind() == DiaryContent.Kind.HEADING, gap,
							cuts.getOrDefault(block.id(), 0));
				}
				case QUOTE, INFO -> rich.callout(block, content.presentation());
				case IMAGE, SCHEMATIC -> rich.visual(block, content.presentation());
				case TABLE -> rich.table(block);
			}
		}
		return rows;
	}

	/** If a promising sentence boundary falls inside a wrapped line, rewrap that paragraph at the boundary. */
	private static Map<String, Integer> sentenceCuts(DiaryContent content, List<Row<FormattedCharSequence>> rows,
													 List<Page> pages) {
		var paragraphs = new HashMap<String, String>();
		for (var block : content.blocks()) {
			if (block.kind() == DiaryContent.Kind.PARAGRAPH) paragraphs.put(block.id(), block.text().getString());
		}
		var cuts = new HashMap<String, Integer>();
		for (var page : pages) {
			int next = page.to();
			if (next - page.from() < 5 || next >= rows.size() || rows.get(next - 1).breakAfter()) continue;
			var anchor = rows.get(next).start();
			String plain = paragraphs.get(anchor.block());
			if (plain == null || !rows.get(next - 1).start().block().equals(anchor.block())) continue;
			var sentences = sentences(plain);
			int cut = sentences.preceding(Math.min(plain.length(), anchor.offset() + 1));
			for (int i = next - 1; i >= Math.max(page.from() + 2, next - 3); i--) {
				var row = rows.get(i);
				if (!row.start().block().equals(anchor.block())) break;
				if (cut > row.start().offset() && cut < row.end()) {
					cuts.putIfAbsent(anchor.block(), cut);
					break;
				}
			}
		}
		return cuts;
	}

	private static FormattedText slice(Component text, int start, int end) {
		List<FormattedText> parts = new ArrayList<>();
		int[] cursor = {0};
		text.visit((style, run) -> {
			int from = Math.max(start, cursor[0]) - cursor[0];
			int to = Math.min(end, cursor[0] + run.length()) - cursor[0];
			if (from < to) parts.add(FormattedText.of(run.substring(from, to), style));
			cursor[0] += run.length();
			return Optional.empty();
		}, Style.EMPTY);
		return FormattedText.composite(parts);
	}

	private static void add(Font font, List<Row<FormattedCharSequence>> into, String id,
							Component text, int width, boolean heading, int gap, int cut) {
		if (heading) text = text.copy().withStyle(style -> style.withBold(true).withColor(TITLE));
		String plain = text.getString();
		var lines = wrap(font, text, width);
		if (cut > 0) {
			int leftEnd = cut;
			while (leftEnd > 0 && Character.isWhitespace(plain.charAt(leftEnd - 1))) leftEnd--;
			lines = wrap(font, slice(text, 0, leftEnd), width, 0);
			lines.addAll(wrap(font, slice(text, cut, plain.length()), width, cut));
		}
		var sentences = sentences(plain);
		var linkedOffsets = linkedOffsets(text);
		int step = BODY_STEP + (heading ? 1 : 0);
		if (lines.isEmpty()) {
			into.add(new Row<>(new Anchor(id, 0), 0, FormattedCharSequence.EMPTY, step, gap, heading));
		}
		for (Line line : lines) {
			into.add(new Row<>(new Anchor(id, line.start()), line.end(), line.glyphs(), step, gap, heading,
					!heading && sentenceEnd(plain, line.end(), sentences), false, linkedOffsets.get(line.end())));
			gap = 0;
		}
	}

	static java.util.BitSet linkedOffsets(Component text) {
		var linkedOffsets = new java.util.BitSet();
		int[] cursor = {0};
		text.visit((style, run) -> {
			if (style.getInsertion() != null && run.length() > 1) {
				linkedOffsets.set(cursor[0] + 1, cursor[0] + run.length());
			}
			cursor[0] += run.length();
			return java.util.Optional.empty();
		}, Style.EMPTY);
		return linkedOffsets;
	}

	private static BreakIterator sentences(String text) {
		var sentences = BreakIterator.getSentenceInstance(java.util.Locale.forLanguageTag(
				net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-')));
		sentences.setText(text);
		return sentences;
	}

	private static boolean sentenceEnd(String text, int end, BreakIterator sentences) {
		while (end < text.length() && Character.isWhitespace(text.charAt(end))) end++;
		return sentences.isBoundary(end);
	}

}
