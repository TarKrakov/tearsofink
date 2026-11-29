package com.tarkrakov.tearsofink.client.prologue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;
import java.util.regex.Pattern;

/** The client catalog is built from the personal discovery snapshot and the current language. */
final class DiaryCatalog {
	static final Pattern RECIPE_LINK = Pattern.compile("\\[\\[([a-z0-9_./-]+)\\|([^\\]\\r\\n]+)\\]\\]");
	private static final String PREFIX = "diary.tears-of-ink.entry.";

	record Entry(String id, String title) {}

	private final Map<DiarySection, List<Entry>> sections = new EnumMap<>(DiarySection.class);
	private final Set<String> available = new LinkedHashSet<>();

	DiaryCatalog(List<String> unlocked, Function<String, String> translation) {
		var open = new LinkedHashSet<>(unlocked);
		for (DiarySection section : DiarySection.values()) {
			var ordered = new LinkedHashSet<>(section.entries());
			for (String id : open) {
				if (DiarySection.of(id) == section) ordered.add(id);
			}
			List<Entry> entries = new ArrayList<>();
			for (String id : ordered) {
				if (!open.contains(id) || DiarySection.of(id) != section) continue;
				String title = translation.apply(titleKey(id));
				if (title == null || title.isBlank()) continue;
				entries.add(new Entry(id, RECIPE_LINK.matcher(title).replaceAll("$2")));
				available.add(id);
			}
			sections.put(section, List.copyOf(entries));
		}
	}

	static String titleKey(String id) { return PREFIX + id + ".title"; }
	static String textKey(String id) { return PREFIX + id + ".text"; }

	List<Entry> entries(DiarySection section) { return sections.get(section); }
	boolean contains(String id) { return available.contains(id); }

	List<Entry> filtered(DiarySection section, String input, boolean onlyNew, Set<String> fresh) {
		String query = input.strip().toLowerCase(Locale.ROOT);
		return entries(section).stream()
				.filter(entry -> !onlyNew || fresh.contains(entry.id()))
				.filter(entry -> entry.title().toLowerCase(Locale.ROOT).contains(query))
				.toList();
	}

	static boolean isNew(boolean ready, IntPredicate hasRead, IntSupplier countParts) {
		if (!ready) return false;
		if (!hasRead.test(0)) return true;
		int parts = countParts.getAsInt();
		for (int part = 1; part < parts; part++) {
			if (!hasRead.test(part)) return true;
		}
		return false;
	}
}
