package com.tarkrakov.tearsofink.client.prologue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class DiaryFamiliarity {
	private static final int VIEW_TICKS = 10;
	private final Set<String> seen = new HashSet<>(), pending = new HashSet<>();
	private boolean ready;
	private int revision, ticks;
	private String viewing;

	int revision() { return revision; }

	boolean isNew(String id) { return DiaryCatalog.isNew(ready, id, seen); }

	void confirm(List<String> confirmed) {
		boolean changed = seen.addAll(confirmed);
		pending.removeAll(confirmed);
		if (!ready || changed) revision++;
		ready = true;
	}

	boolean observe(String id, boolean eligible) {
		if (!eligible || id == null || !isNew(id) || pending.contains(id)) {
			resetView();
			return false;
		}
		if (!id.equals(viewing)) {
			viewing = id;
			ticks = 0;
		}
		if (++ticks < VIEW_TICKS) return false;
		pending.add(id);
		return true;
	}

	static boolean fullyVisible(int y, float height, int top, int bottom, float width, int availableWidth) {
		return y >= top && y + height <= bottom && width <= availableWidth;
	}

	void resetView() {
		viewing = null;
		ticks = 0;
	}

	void resetConnection() {
		resetView();
		seen.clear();
		pending.clear();
		ready = false;
		revision++;
	}
}
