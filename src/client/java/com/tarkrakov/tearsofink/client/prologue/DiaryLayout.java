package com.tarkrakov.tearsofink.client.prologue;

/** Layout in GUI pixels. Widgets, clipping and pointer input share these rectangles. */
record DiaryLayout(DiaryLayout.Bounds book, boolean horizontalTabs, boolean spread, boolean scroll) {
	static final int MIN_WIDTH = 160, MIN_HEIGHT = 128;
	static final int TAB = 24, TAB_STEP = 27, MARGIN = 6;
	static final int GUTTER = 24, INSET = 18, HEADER = 36, FOOTER = 26;

	record Bounds(int left, int top, int right, int bottom) {
		int width() { return right - left; }
		int height() { return bottom - top; }

		boolean contains(double x, double y) {
			return x >= left && x < right && y >= top && y < bottom;
		}

		Bounds atY(int y, int height) { return new Bounds(left, y, right, y + height); }
	}

	record Index(Bounds search, Bounds clear, Bounds filter, Bounds switchSection, Bounds rows, int footerY) {}

	static DiaryLayout fit(int width, int height, boolean reader) {
		boolean horizontalTabs = height < 8 * TAB_STEP + 2 * MARGIN;
		int side = horizontalTabs ? 0 : TAB + 3;
		int above = horizontalTabs ? TAB + 3 : 0;
		int availableWidth = Math.max(1, width - side - 2 * MARGIN);
		int availableHeight = Math.max(1, height - above - 2 * MARGIN);
		int bookHeight = Math.min(availableHeight, 420);
		boolean scroll = reader && (bookHeight - HEADER - FOOTER < 144
				|| availableWidth - 2 * INSET < 140);
		boolean spread = reader && !scroll && availableWidth >= 2 * 180 + GUTTER + 2 * INSET;
		int bookWidth = Math.min(availableWidth, reader ? (spread ? 480 : 316) : 560);
		int x = (width - bookWidth - side) / 2 + side;
		int y = (height - bookHeight - above) / 2 + above;
		return new DiaryLayout(new Bounds(x, y, x + bookWidth, y + bookHeight), horizontalTabs, spread, scroll);
	}

	Bounds tab(int slot) {
		if (horizontalTabs) {
			int step = Math.min(TAB_STEP, book.width() / 8);
			int size = Math.min(TAB, step);
			int x = book.left() + (book.width() - 8 * step) / 2 + slot * step;
			return new Bounds(x, book.top() - size, x + size, book.top());
		}
		int y = book.top() + slot * TAB_STEP;
		return new Bounds(book.left() - TAB, y, book.left(), y + TAB);
	}

	Bounds column(int side) {
		int inset = Math.min(INSET, book.width() / 8);
		int left = book.left() + inset, right = book.right() - inset;
		if (spread) {
			int mid = (book.left() + book.right()) / 2;
			if (side == 0) right = mid - GUTTER / 2;
			else left = mid + GUTTER / 2;
		}
		int header = book.height() < 150 ? 31 : HEADER;
		return new Bounds(left, book.top() + header, right, book.bottom() - FOOTER);
	}

	Bounds indexPaper() {
		int inset = Math.min(INSET, book.width() / 8);
		int top = book.top() + (book.height() < 150 ? 9 : 16);
		return new Bounds(book.left() + inset, top, book.right() - inset, book.bottom() - 8);
	}

	static Index index(Bounds paper, int headingHeight, int filterHeight, int switchHeight, int footerHeight, int lineHeight) {
		int gap = 2, inputHeight = 15;
		int y = paper.top() + headingHeight + gap;
		int clearWidth = Math.min(inputHeight, paper.width() / 3);
		int clearX = paper.right() - clearWidth;
		var search = new Bounds(paper.left(), y, clearX - gap, y + inputHeight);
		var clear = new Bounds(clearX, y, paper.right(), search.bottom());
		var filter = paper.atY(search.bottom() + gap, filterHeight);
		var switchSection = paper.atY(filter.bottom() + gap, switchHeight);
		int rowsY = switchHeight > 0 ? switchSection.bottom() + gap : filter.bottom() + gap;
		int footerY = paper.bottom() - footerHeight;
		if (footerY - rowsY < 2 * lineHeight) footerY = paper.bottom();
		var rows = paper.atY(rowsY, Math.max(1, footerY - rowsY - gap));
		return new Index(search, clear, filter, switchSection, rows, footerY);
	}

	static double clampScroll(double scroll, int contentHeight, int viewportHeight) {
		return Math.clamp(scroll, 0, Math.max(0, contentHeight - viewportHeight));
	}
}
