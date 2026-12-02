package com.tarkrakov.tearsofink.client.prologue;

import java.util.BitSet;

/** Connection-local proof of visible text for the old page keys. */
final class DiaryReadCoverage {
	record Part(BitSet title, BitSet body) {}

	private final BitSet title = new BitSet(), body = new BitSet();

	void see(boolean heading, int start, int end) {
		(heading ? title : body).set(start, end);
	}

	boolean covers(Part part) {
		if (part.title().isEmpty() && part.body().isEmpty()) return false;
		return contains(title, part.title()) && contains(body, part.body());
	}

	private static boolean contains(BitSet seen, BitSet required) {
		for (int i = required.nextSetBit(0); i >= 0; i = required.nextSetBit(i + 1)) {
			if (!seen.get(i)) return false;
		}
		return true;
	}

	static BitSet glyphs(String text, int start, int end) {
		BitSet mask = new BitSet();
		for (int i = start; i < end; i++) {
			if (!Character.isWhitespace(text.charAt(i))) mask.set(i);
		}
		return mask;
	}
}
