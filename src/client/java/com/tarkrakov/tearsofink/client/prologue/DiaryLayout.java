package com.tarkrakov.tearsofink.client.prologue;

/** One uniform transformation from authored pixels to GUI widget coordinates. */
record DiaryLayout(DiaryLayout.Bounds source, float x, float y, float scale, boolean spread, boolean scroll) {
	static final int MIN_WIDTH = 160, MIN_HEIGHT = 128;
	static final Bounds FULL = new Bounds(8, 0, 489, 252);
	static final Bounds COMPACT = new Bounds(8, 0, 267, 252);
	private static final Bounds LEFT = new Bounds(83, 18, 232, 217);
	private static final Bounds RIGHT = new Bounds(298, 22, 442, 217);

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
		float fullScale = fitScale(FULL, width, height);
		boolean spread = fullScale * RIGHT.width() >= 104;
		Bounds source = spread ? FULL : COMPACT;
		float scale = spread ? fullScale : fitScale(source, width, height);
		float x = (width - source.width() * scale) / 2;
		float y = (height - source.height() * scale) / 2;
		return new DiaryLayout(source, x, y, scale, spread, reader && !spread && scale * LEFT.height() < 166);
	}

	private static float fitScale(Bounds source, int width, int height) {
		return Math.min(440f / FULL.width(), Math.min(width * .84f / source.width(), height * .82f / source.height()));
	}

	Bounds map(Bounds uv) {
		return new Bounds(Math.round(x + (uv.left() - source.left()) * scale),
				Math.round(y + (uv.top() - source.top()) * scale),
				Math.round(x + (uv.right() - source.left()) * scale),
				Math.round(y + (uv.bottom() - source.top()) * scale));
	}

	Bounds book() { return map(source); }

	Bounds tab(int slot) {
		return map(new Bounds(11, 6 + slot * 30, 40, 35 + slot * 30));
	}

	Bounds paper(int side) { return map(side == 0 ? LEFT : RIGHT); }

	Bounds back() {
		var paper = paper(0);
		return paper.atY(paper.top(), 14);
	}

	Bounds column(int side) {
		var paper = paper(side);
		return new Bounds(paper.left(), paper.top() + (side == 0 ? 18 : 0), paper.right(), paper.bottom() - (side == 0 && spread ? 0 : 15));
	}

	Bounds footer() {
		var paper = paper(spread ? 1 : 0);
		return paper.atY(paper.bottom() - 13, 12);
	}

	Bounds indexPaper() { return paper(0); }

	static Index index(Bounds paper, int headingHeight, int filterHeight, int switchHeight, int footerHeight, int lineHeight) {
		int gap = 2, inputHeight = 14;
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
