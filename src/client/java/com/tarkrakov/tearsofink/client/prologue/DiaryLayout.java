package com.tarkrakov.tearsofink.client.prologue;

/** The book keeps its original art coordinates. Index text and controls use GUI pixels. */
record DiaryLayout(float left, float top, float scale) {
	static final int BOOK = 256, LEFT_EXTRA = 22;

	record Bounds(int left, int top, int right, int bottom) {
		int width() { return right - left; }
		int height() { return bottom - top; }

		boolean contains(double x, double y) {
			return x >= left && x < right && y >= top && y < bottom;
		}

		Bounds atY(int y, int height) { return new Bounds(left, y, right, y + height); }
	}

	record Index(Bounds search, Bounds clear, Bounds filter, Bounds switchSection, Bounds rows, int footerY) {}

	static DiaryLayout fit(int width, int height) {
		float scale = Math.min(1f, Math.min(Math.max(1, width - 8) / (float) (BOOK + LEFT_EXTRA),
				Math.max(1, height - 8) / (float) BOOK));
		return new DiaryLayout((width - (BOOK + LEFT_EXTRA) * scale) * 0.5f + LEFT_EXTRA * scale,
				(height - BOOK * scale) * 0.5f, scale);
	}

	Bounds bounds(int x, int y, int right, int bottom) {
		return new Bounds(Math.round(left + x * scale), Math.round(top + y * scale),
				Math.round(left + right * scale), Math.round(top + bottom * scale));
	}

	double localX(double x) { return (x - left) / scale; }
	double localY(double y) { return (y - top) / scale; }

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
