package com.tarkrakov.tearsofink.client.prologue;

import java.util.ArrayList;
import java.util.List;

/** Font-independent pagination and positions. Offsets refer to styled logical text before bidi reordering. */
final class DiaryPagination {
	record Anchor(String block, int offset) {}
	record Row<T>(Anchor start, int end, T text, int height, int gap, boolean heading) {}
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
				int boundary = to;
				while (boundary > from && rows.get(boundary - 1).heading()) boundary--;
				if (boundary > from && boundary < to) to = boundary;
				else if (to - from >= 5 && sameBlock(rows, to - 1, to)) {
					int tail = 1;
					while (tail < 3 && to + tail < rows.size() && sameBlock(rows, to, to + tail)) tail++;
					if (tail <= 2 && sameBlock(rows, to - 4, to)) to -= 3 - tail;
				}
				// Move one or two stranded opening lines, including any preceding heading.
				int following = to;
				while (following > from && to - following < 3 && sameBlock(rows, following - 1, to)) following--;
				if (to - following <= 2 && following > from) {
					int heading = following;
					while (heading > from && rows.get(heading - 1).heading()) heading--;
					if (heading > from) to = heading;
				}
			}
			pages.add(new Page(from, to));
			from = to;
		}
		if (pages.isEmpty()) pages.add(new Page(0, 0));
		return List.copyOf(pages);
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
