package com.tarkrakov.tearsofink.client.prologue;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.tarkrakov.tearsofink.client.prologue.DiaryPagination.*;
import static com.tarkrakov.tearsofink.client.prologue.DiaryReader.*;

final class DiaryRichLayout {
	private static final int INK = 0x2A1E2C;
	private static final int MUTED = 0x634D45;
	private static final int TABLE_ROW_OFFSET = 1_000_000;
	private final Font font;
	private final int width;
	private final int pixels;
	private final int capacity;
	private final int step;
	private final List<Row<FormattedCharSequence>> rows;
	private final Map<Anchor, Panel> panels;

	DiaryRichLayout(Font font, int width, int capacity, List<Row<FormattedCharSequence>> rows, Map<Anchor, Panel> panels) {
		this.font = font;
		this.width = width;
		this.pixels = Math.max(1, (int) (width * TEXT_SCALE));
		this.capacity = capacity;
		this.step = Math.max(BODY_STEP, (int) Math.ceil(font.lineHeight * TEXT_SCALE));
		this.rows = rows;
		this.panels = panels;
	}

	void callout(DiaryContent.Block block, DiaryContent.Presentation presentation) {
		boolean quote = block.kind() == DiaryContent.Kind.QUOTE;
		Tone tone = quote ? Tone.QUOTE : Tone.INFO;
		int inset = quote && presentation == DiaryContent.Presentation.NARRATIVE ? 9 : 6;
		int textWidth = DiaryScreen.textWidth(Math.max(1, pixels - inset - 4));
		var body = quote ? block.text().copy().withStyle(style -> style.withItalic(true)) : block.text();
		var lines = wrap(font, body, textWidth);
		var source = block.caption().getString().isBlank() ? List.<Line>of() : wrap(font, block.caption(), textWidth);
		var bodyLinks = linkedOffsets(body);
		var sourceLinks = linkedOffsets(block.caption());
		int count = lines.size() + source.size();
		for (int index = 0; index < count; index++) {
			boolean attribution = index >= lines.size();
			Line line = attribution ? source.get(index - lines.size()) : lines.get(index);
			int origin = attribution ? block.text().getString().length() + 1 : 0;
			int top = index == 0 ? 2 : 0;
			int bottom = index == count - 1 ? 2 : 0;
			boolean attach = attribution ? sourceLinks.get(line.end()) : bodyLinks.get(line.end())
					|| (index + 1 == lines.size() && !source.isEmpty());
			add(block.id(), origin + line.start(), origin + line.end(), step + top + bottom, index == 0 ? 6 : 0,
					true, attach,
					new Panel(tone, List.of(new Run(line.glyphs(), inset, top, attribution ? MUTED : INK)),
							null, null, 0, 0));
		}
	}

	void visual(DiaryContent.Block block, DiaryContent.Presentation presentation) {
		var caption = block.caption().getString().isBlank() ? List.<Line>of() : wrap(font, block.caption(), width);
		int shortCaption = caption.size() <= 2 && !caption.isEmpty() && capacity >= 3 * step + 6
				? 3 + step * caption.size() : 0;
		int maxHeight = Math.max(1, capacity - shortCaption - 2);
		int drawWidth, drawHeight;
		if (block.art() != null) {
			var art = block.art();
			double scale = Math.min((presentation == DiaryContent.Presentation.BESTIARY ? pixels * .76 : pixels * .90) / art.width(),
					Math.min(maxHeight, presentation == DiaryContent.Presentation.BESTIARY ? 74 : 92) / (double) art.height());
			drawWidth = Math.max(1, (int) (art.width() * scale));
			drawHeight = Math.max(1, (int) (art.height() * scale));
		} else {
			int columns = block.grid().rows().getFirst().length();
			int lines = block.grid().rows().size();
			int tile = Math.max(1, Math.min(9, Math.min(pixels / columns, maxHeight / lines)));
			drawWidth = columns * tile;
			drawHeight = lines * tile;
		}

		List<Run> runs = new ArrayList<>();
		if (shortCaption > 0) {
			for (int index = 0; index < caption.size(); index++) {
				var line = caption.get(index);
				runs.add(new Run(line.glyphs(), centered(line.glyphs()), drawHeight + 3 + index * step, MUTED));
			}
		}
		add(block.id(), 0, shortCaption > 0 ? block.caption().getString().length() + 1 : 1,
				drawHeight + shortCaption, 6, true, shortCaption == 0 && !caption.isEmpty(),
				new Panel(Tone.NONE, List.copyOf(runs), block.art(), block.grid(), drawWidth, drawHeight));
		if (shortCaption == 0) {
			var links = linkedOffsets(block.caption());
			for (Line line : caption) {
				add(block.id(), line.start() + 1, line.end() + 1, step, line == caption.getFirst() ? 3 : 0,
						true, links.get(line.end()), new Panel(Tone.NONE,
								List.of(new Run(line.glyphs(), centered(line.glyphs()), 0, MUTED)), null, null, 0, 0));
			}
		}
	}

	void table(DiaryContent.Block block) {
		var data = block.table();
		int columns = data.getFirst().size();
		int[] widths = columnWidths(data, columns);
		boolean vertical = widths == null || (pixels / columns < 62 && capacity < 140);
		for (int index = vertical ? 1 : 0; index < data.size(); index++) {
			var row = data.get(index);
			Tone tone = index == 0 ? Tone.TABLE_HEADER : Tone.TABLE_ROW;
			List<List<Run>> bands = new ArrayList<>();
			int x = 3;
			for (int col = 0; col < columns; col++) {
				Component text = row.get(col);
				if (vertical) {
					text = Component.empty().append(data.getFirst().get(col).copy().withStyle(style -> style.withBold(true)))
							.append(": ").append(text);
				} else if (index == 0) {
					text = text.copy().withStyle(style -> style.withBold(true));
				}
				int cell = vertical ? pixels : widths[col];
				var wrapped = wrap(font, text, DiaryScreen.textWidth(Math.max(1, cell - 6)));
				int start = vertical ? bands.size() : 0;
				for (int line = 0; line < wrapped.size(); line++) {
					int position = start + line;
					if (position == bands.size()) bands.add(new ArrayList<>());
					bands.get(position).add(new Run(wrapped.get(line).glyphs(), x, 0, index == 0 ? TITLE : INK));
				}
				if (!vertical) x += cell;
			}
			int chunkSize = Math.max(1, (capacity - 4) / step);
			for (int start = 0; start < bands.size(); start += chunkSize) {
				int end = Math.min(bands.size(), start + chunkSize);
				List<Run> chunk = new ArrayList<>();
				for (int line = start; line < end; line++) {
					int y = 2 + (line - start) * step;
					for (Run run : bands.get(line)) chunk.add(new Run(run.glyphs(), run.x(), y, run.color()));
				}
				int offset = index * TABLE_ROW_OFFSET + start;
				add(block.id(), offset, index * TABLE_ROW_OFFSET + end, 4 + (end - start) * step,
						index == (vertical ? 1 : 0) && start == 0 ? 6 : 1, true,
						index == 0 && end == bands.size(),
						new Panel(tone, List.copyOf(chunk), null, null, 0, 0));
			}
		}
	}

	/** Give long translated words room before sharing leftover width; labels replace columns if they would split. */
	private int[] columnWidths(List<List<Component>> data, int columns) {
		int[] widths = new int[columns];
		java.util.Arrays.fill(widths, 44);
		for (int row = 0; row < data.size(); row++) {
			for (int col = 0; col < columns; col++) {
				for (String word : data.get(row).get(col).getString().split("\\s+")) {
					Component text = Component.literal(word);
					if (row == 0) text = text.copy().withStyle(style -> style.withBold(true));
					widths[col] = Math.max(widths[col], 6 + (int) Math.ceil(font.width(text) * TEXT_SCALE));
				}
			}
		}
		int remaining = pixels - java.util.Arrays.stream(widths).sum();
		if (remaining < 0) return null;
		for (int col = 0; col < columns; col++) {
			int extra = remaining / (columns - col);
			widths[col] += extra;
			remaining -= extra;
		}
		return widths;
	}

	private int centered(FormattedCharSequence text) {
		return Math.max(0, (pixels - Math.round(font.width(text) * TEXT_SCALE)) / 2);
	}

	private void add(String block, int start, int end, int height, int gap, boolean keepTogether,
					 boolean keepWithNext, Panel panel) {
		var anchor = new Anchor(block, start);
		rows.add(new Row<>(anchor, end, null, height, gap, false, !keepWithNext, keepTogether, keepWithNext));
		panels.put(anchor, panel);
	}
}
