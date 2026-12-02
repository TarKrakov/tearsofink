package com.tarkrakov.tearsofink.prologue;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

final class DiaryNotices {
	static final int WINDOW = 50;
	private record Batch(int started, int count) {}
	private final Map<UUID, Batch> batches = new HashMap<>();

	static List<String> additions(Collection<String> known, Collection<String> offered) {
		var added = new LinkedHashSet<>(offered);
		added.removeAll(known);
		return List.copyOf(added);
	}

	void add(UUID player, int tick, int count, BiConsumer<UUID, Integer> deliver) {
		if (count <= 0) return;
		var batch = batches.get(player);
		if (batch != null && tick - batch.started() >= WINDOW) {
			batches.remove(player);
			deliver.accept(player, batch.count());
			batch = null;
		}
		batches.put(player, batch == null ? new Batch(tick, count) : new Batch(batch.started(), batch.count() + count));
	}

	void flush(int tick, BiConsumer<UUID, Integer> deliver) {
		var pending = batches.entrySet().iterator();
		while (pending.hasNext()) {
			var entry = pending.next();
			var batch = entry.getValue();
			if (tick - batch.started() < WINDOW) continue;
			pending.remove();
			deliver.accept(entry.getKey(), batch.count());
		}
	}

	void discard(UUID player) { batches.remove(player); }
}
