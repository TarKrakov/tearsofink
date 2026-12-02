package com.tarkrakov.tearsofink.client.prologue;

import java.util.ArrayList;
import java.util.List;

/** Font-independent pagination and positions. Offsets refer to styled logical text before bidi reordering. */
final class DiaryPagination {
	record Anchor(String block, int offset) {}
	record Row<T>(Anchor start, int end, T text, int height, int gap, boolean heading, boolean breakAfter,
				  boolean keepTogether, boolean keepWithNext) {
		Row(Anchor start, int end, T text, int height, int gap, boolean heading) {
			this(start, end, text, height, gap, heading, false, false, false);
		}
	}
	record Page(int from, int to) {}

	static <T> List<Page> pages(List<Row<T>> rows, int height) {
		return pages(rows, height, height);
	}

	static <T> List<Page> pages(List<Row<T>> rows, int leftHeight, int rightHeight) {
		List<Page> pages = new ArrayList<>();
		int from = 0;
		while (from < rows.size()) {
			int height = pages.size() % 2 == 0 ? leftHeight : rightHeight;
			int to = from, used = 0;
			while (to < rows.size()) {
				var row = rows.get(to);
				int cost = row.height() + (to == from ? 0 : row.gap());
				if (to > from && used + cost > height) break;
				used += cost;
				to++;
			}
			if (to < rows.size()) {
				int nextHeight = pages.size() % 2 == 0 ? rightHeight : leftHeight;
				to = breakAt(rows, from, to, nextHeight);
			}
			pages.add(new Page(from, to));
			from = to;
		}
		if (pages.isEmpty()) pages.add(new Page(0, 0));
		return List.copyOf(pages);
	}

	private static int breakAt(List<? extends Row<?>> rows, int from, int limit, int nextHeight) {
		if (!sameBlock(rows, limit - 1, limit) && !rows.get(limit - 1).heading()) return limit;
		int start = limit;
		while (start > from && sameBlock(rows, start - 1, limit)) start--;
		int end = limit;
		long blockHeight = 0;
		while (end < rows.size() && sameBlock(rows, end, limit) && blockHeight <= nextHeight) {
			var row = rows.get(end++);
			blockHeight += row.height() + row.gap();
		}
		for (int i = start; i < limit; i++) {
			var row = rows.get(i);
			blockHeight += row.height() + (i == start ? 0 : row.gap());
		}
		int blockStart = start;
		while (blockStart > from && rows.get(blockStart - 1).heading()) blockStart--;
		if (blockStart > from && (rows.get(limit).keepTogether() && blockHeight <= nextHeight
				|| limit - blockStart <= 3)) return blockStart;

		// Prefer a sentence ending (or a whole checklist item) within a few lines of the edge.
		for (int split = limit; split >= Math.max(from + 2, limit - 4); split--) {
			if (!rows.get(split - 1).keepWithNext() && rows.get(split - 1).breakAfter() && (split == end || end - split >= 3)
					&& (split == start || split - start >= 2)) return split;
		}
		// Borrow lines from this page for the end of a long paragraph.
		int tail = end - limit;
		int split = limit;
		if (tail > 0 && tail < 3 && limit - Math.max(start, from) >= 5) split -= 3 - tail;
		while (split > from + 1 && rows.get(split - 1).keepWithNext()) split--;
		return rows.get(split - 1).keepWithNext() ? limit : split;
	}

	private static boolean sameBlock(List<? extends Row<?>> rows, int a, int b) {
		return rows.get(a).start().block().equals(rows.get(b).start().block());
	}

	static int locate(List<? extends Row<?>> rows, Anchor anchor) {
		int match = -1;
		for (int i = 0; i < rows.size(); i++) {
			var row = rows.get(i);
			if (!row.start().block().equals(anchor.block())) continue;
			if (match >= 0 && row.start().offset() > anchor.offset()) break;
			match = i;
		}
		return Math.max(0, match);
	}

	static int pageAt(List<Page> pages, int row) {
		int low = 0, high = pages.size() - 1;
		while (low < high) {
			int mid = (low + high) >>> 1;
			if (row < pages.get(mid).to()) high = mid;
			else low = mid + 1;
		}
		return low;
	}

	static int firstPage(int page, int columns) {
		return page - page % columns;
	}

	static int lastPage(int first, int columns, int total) {
		return Math.min(first + columns - 1, total - 1);
	}
}
