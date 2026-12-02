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
		var rows = rows(font, content, width, Map.of());
		var pages = pages(rows, leftHeight, rightHeight);
		var cuts = sentenceCuts(content, rows, pages);
		if (!cuts.isEmpty()) {
			rows = rows(font, content, width, cuts);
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
		return new Book(List.copyOf(rows), pages, tops, y);
	}

	private static List<Row<FormattedCharSequence>> rows(Font font, DiaryContent content, int width, Map<String, Integer> cuts) {
		List<Row<FormattedCharSequence>> rows = new ArrayList<>();
		add(font, rows, DiaryContent.TITLE_ID, content.title(), width, true, 0, 0);
		for (var block : content.blocks()) {
			if (block.kind() == DiaryContent.Kind.DIVIDER) {
				rows.add(new Row<>(new Anchor(block.id(), 0), 0, null, BODY_STEP, 5, false));
			} else {
				add(font, rows, block.id(), block.text(), width, block.kind() == DiaryContent.Kind.HEADING, 5,
						cuts.getOrDefault(block.id(), 0));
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
		var linkedOffsets = new java.util.BitSet();
		int[] cursor = {0};
		text.visit((style, run) -> {
			if (style.getInsertion() != null && run.length() > 1) {
				linkedOffsets.set(cursor[0] + 1, cursor[0] + run.length());
			}
			cursor[0] += run.length();
			return java.util.Optional.empty();
		}, Style.EMPTY);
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
