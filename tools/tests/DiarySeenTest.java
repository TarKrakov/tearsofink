package com.tarkrakov.tearsofink.prologue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class DiarySeenTest {
	public static void main(String[] args) {
		var open = List.of("intro", "collection_invitation", "unknown", "bad", " x ", "empty");
		var read = List.of("intro#63", "intro#0", "collection_invitation#0", "unknown#7", "bad#64",
				"bad#-1", "bad#01", "bad#+1", "bad#1#0", "empty#", "#0", "closed#2", "bad#١", "bad");
		var seen = List.of(" x ", " x ");
		var expected = List.of(" x ", "intro", "collection_invitation", "unknown");
		check(DiarySeen.migrate(open, read, seen).equals(expected), "merge and canonical legacy parts");
		check(DiarySeen.migrate(open, read, expected).equals(expected), "stable across reconnect");
		check(DiarySeen.migrate(open, List.of(), expected).equals(expected), "absent READ");
		check(DiarySeen.migrate(List.of(), read, List.of()).isEmpty(), "empty DATA");
		check(DiarySeen.migrate(List.of("intro"), List.of("intro#36"), List.of()).equals(List.of("intro")), "one page");
		check(open.size() == 6 && read.size() == 14 && seen.size() == 2, "migration preserves input");
		check(DiarySeen.accepts(open, "unknown") && !DiarySeen.accepts(open, "closed"), "sender owns entry");
		for (String id : List.of("", " ", "#", "a".repeat(257))) {
			check(!DiarySeen.accepts(List.of(id), id), "invalid wire ID");
		}
		check(DiaryNotices.additions(open, List.of("intro", "a", "a", "b")).equals(List.of("a", "b")),
				"only new unique IDs");
		var queue = new DiaryNotices();
		var a = UUID.randomUUID();
		var b = UUID.randomUUID();
		var delivered = new ArrayList<String>();
		java.util.function.BiConsumer<UUID, Integer> deliver = (id, count) -> delivered.add(id + ":" + count);
		queue.add(a, 100, 1, deliver);
		queue.add(a, 149, 2, deliver);
		queue.add(b, 149, 1, deliver);
		queue.flush(149, deliver);
		check(delivered.isEmpty(), "no early delivery");
		queue.add(a, 150, 4, deliver);
		check(delivered.equals(List.of(a + ":3")), "fixed window and player isolation");
		queue.discard(b);
		queue.flush(200, deliver);
		check(delivered.equals(List.of(a + ":3", a + ":4")), "next batch and disconnected player");
		queue.add(b, 201, 0, deliver);
		queue.add(b, 202, 1, deliver);
		queue.flush(252, deliver);
		check(delivered.getLast().equals(b + ":1"), "fresh batch after rejoin");
		System.out.println("Diary migration, validation and notification checks passed");
	}

	private static void check(boolean value, String test) {
		if (!value) throw new AssertionError(test);
	}
}
