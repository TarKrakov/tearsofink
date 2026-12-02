package com.tarkrakov.tearsofink.prologue;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;

final class DiarySeen {
	static final int MAX_ID_LENGTH = 256;

	static boolean accepts(List<String> unlocked, String id) {
		return validId(id) && id.length() <= MAX_ID_LENGTH && unlocked.contains(id);
	}

	private static boolean validId(String id) {
		return id != null && !id.isBlank() && id.indexOf('#') < 0;
	}

	static List<String> migrate(List<String> unlocked, List<String> legacy, List<String> seen) {
		var open = new HashSet<>(unlocked);
		var result = new LinkedHashSet<>(seen);
		for (String key : legacy) {
			int separator = key.indexOf('#');
			if (separator <= 0) continue;
			String id = key.substring(0, separator);
			String part = key.substring(separator + 1);
			if (part.isEmpty() || part.length() > 2 || !validId(id) || !open.contains(id)) continue;
			int first = part.charAt(0) - '0';
			if (first < 0 || first > 9) continue;
			if (part.length() == 2) {
				int second = part.charAt(1) - '0';
				if (first == 0 || second < 0 || second > 9 || first * 10 + second > 63) continue;
			}
			result.add(id);
		}
		return List.copyOf(result);
	}
}
