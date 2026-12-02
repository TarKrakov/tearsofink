package com.tarkrakov.tearsofink.client.prologue;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Reading positions and index controls for one client connection. */
final class DiaryNavigation {
	enum Mode { INDEX, ENTRY, FATE }

	static final class IndexPosition {
		String query = "";
		boolean onlyNew;
		double scroll;
		String selected;
	}

	private final Map<DiarySection, IndexPosition> indices = new EnumMap<>(DiarySection.class);
	private final Map<String, DiaryPagination.Anchor> anchors = new HashMap<>();
	private final Map<String, DiaryReadCoverage> coverage = new HashMap<>();
	private Object coverageLanguage;
	private DiarySection section = DiarySection.CHRONICLES;
	private Mode mode = Mode.INDEX;
	private String entry;
	private int fatePart;
	private boolean openedAfterArrival;

	DiaryNavigation(boolean arrived) {
		onOpen(arrived);
	}

	void onOpen(boolean arrived) {
		if (arrived && !openedAfterArrival) {
			openedAfterArrival = true;
			select(DiarySection.FATE);
		}
	}

	Mode mode() { return mode; }
	DiarySection indexSection() { return section; }
	String entry() { return entry; }
	IndexPosition index() { return indices.computeIfAbsent(section, ignored -> new IndexPosition()); }

	void select(DiarySection next) {
		if (next == DiarySection.FATE) mode = Mode.FATE;
		else {
			section = next;
			mode = Mode.INDEX;
		}
		entry = null;
	}

	void open(String id) {
		entry = id;
		mode = Mode.ENTRY;
	}

	void backToIndex() { select(section); }

	/** One level up, or false if already at a top-level index. */
	boolean back() {
		if (mode != Mode.INDEX) backToIndex();
		else if (section == DiarySection.LEGENDS) select(DiarySection.CHRONICLES);
		else return false;
		return true;
	}

	void validate(DiaryCatalog catalog) {
		if (mode == Mode.ENTRY && !catalog.contains(entry)) backToIndex();
	}

	DiaryPagination.Anchor anchor() {
		return anchors.getOrDefault(entry, new DiaryPagination.Anchor("@title", 0));
	}

	void setAnchor(DiaryPagination.Anchor anchor) { anchors.put(entry, anchor); }

	DiaryReadCoverage coverage(Object language) {
		if (language != coverageLanguage) {
			coverage.clear();
			coverageLanguage = language;
		}
		return coverage.computeIfAbsent(entry, ignored -> new DiaryReadCoverage());
	}

	int fatePart() { return fatePart; }

	void setFatePart(int part, int count) {
		fatePart = Math.clamp(part, 0, Math.max(0, count - 1));
	}
}
