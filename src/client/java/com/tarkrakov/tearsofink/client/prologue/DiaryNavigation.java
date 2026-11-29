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
	private final Map<String, Integer> parts = new HashMap<>();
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

	void validate(DiaryCatalog catalog) {
		if (mode == Mode.ENTRY && !catalog.contains(entry)) backToIndex();
	}

	int part() {
		return switch (mode) {
			case FATE -> fatePart;
			case ENTRY -> parts.getOrDefault(entry, 0);
			case INDEX -> 0;
		};
	}

	void setPart(int part, int count) {
		int clamped = Math.clamp(part, 0, Math.max(0, count - 1));
		if (mode == Mode.FATE) fatePart = clamped;
		else if (mode == Mode.ENTRY) parts.put(entry, clamped);
	}
}
