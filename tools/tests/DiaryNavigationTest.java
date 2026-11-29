package com.tarkrakov.tearsofink.client.prologue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

public final class DiaryNavigationTest {
    public static void main(String[] args) {
        catalogSizesAndOrdering();
        searchAndNewFilter();
        connectionNavigation();
        viewportAndScroll();
        System.out.println("Diary catalog, navigation and layout checks passed");
    }

    private static void catalogSizesAndOrdering() {
        var known = DiarySection.TABS.stream().flatMap(section -> section.entries().stream()).toList();
        check(known.size() == 49 && Set.copyOf(known).size() == 49, "legacy entries");
        check(DiarySection.TABS.size() == 8 && !DiarySection.TABS.contains(DiarySection.LEGENDS), "physical tabs");
        for (int size : List.of(0, 1, 49, 100, 300)) {
            var open = new ArrayList<>(known.subList(0, Math.min(known.size(), size)));
            Collections.reverse(open);
            for (int i = open.size(); i < size; i++) open.add("extra_" + i);
            if (!open.isEmpty()) open.add(open.getFirst());
            var catalog = new DiaryCatalog(open, key -> key);
            int visible = DiarySection.TABS.stream().mapToInt(section -> catalog.entries(section).size()).sum();
            check(visible == size, "deduplicated catalog size " + size);
            for (var section : DiarySection.TABS) {
                var expected = section.entries().stream().filter(open::contains).toList();
                var actual = catalog.entries(section).stream().map(DiaryCatalog.Entry::id).toList();
                check(actual.subList(0, expected.size()).equals(expected), section + " thematic order");
                if (section == DiarySection.CHRONICLES && size > known.size()) {
                    var extra = IntStream.range(known.size(), size).mapToObj(i -> "extra_" + i).toList();
                    check(actual.subList(expected.size(), actual.size()).equals(extra), "fallback snapshot order");
                }
            }
            check(catalog.entries(DiarySection.LEGENDS).isEmpty(), "empty Legends");
        }

        var fallback = new DiaryCatalog(List.of("unknown", "collection_future", "untranslated", "unknown"),
                key -> key.equals(DiaryCatalog.titleKey("untranslated")) ? null : key);
        check(fallback.entries(DiarySection.CHRONICLES).getFirst().id().equals("unknown"), "Chronicles fallback");
        check(fallback.entries(DiarySection.COLLECTION).getFirst().id().equals("collection_future"), "Collection fallback");
        check(!fallback.contains("untranslated") && !fallback.contains("intro"), "untranslated and closed IDs");
    }

    private static void searchAndNewFilter() {
        var titlePairs = List.of(Map.of("intro", "THE [[ink_anvil|Anvil]] and [[pale_ingot|Metal]]",
                        "draft_ruins", "The Ruins", "draft_memory", "Secret Memory"),
                Map.of("intro", "[[ink_anvil|Чернильная наковальня]] и [[pale_ingot|металл]]",
                        "draft_ruins", "Первые руины", "draft_memory", "Тайное воспоминание"));
        var queries = List.of("  ANVIL  ", "  НАКОВАЛЬНЯ  ");
        var secrets = List.of("Secret", "Тайное");
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr"));
            for (int i = 0; i < queries.size(); i++) {
                var titles = titlePairs.get(i);
                var catalog = new DiaryCatalog(List.of("intro", "draft_ruins"), key ->
                        titles.entrySet().stream().filter(pair -> DiaryCatalog.titleKey(pair.getKey()).equals(key))
                                .findFirst().map(Map.Entry::getValue).orElse(null));
                var section = DiarySection.CHRONICLES;
                var found = catalog.filtered(section, queries.get(i), false, Set.of());
                check(found.size() == 1 && found.getFirst().id().equals("intro"), "localized case-insensitive title");
                check(!found.getFirst().title().contains("[["), "plain recipe label");
                check(catalog.filtered(section, "ink_anvil", false, Set.of()).isEmpty(), "technical ID hidden");
                check(catalog.filtered(section, secrets.get(i), false, Set.of()).isEmpty(), "closed title hidden");
                check(catalog.filtered(DiarySection.COLLECTION, "", false, Set.of()).isEmpty(), "filter within section");
                check(catalog.filtered(section, "", true, Set.of()).isEmpty(), "no marks before read snapshot");
                check(catalog.filtered(section, queries.get(i), true, Set.of("draft_ruins")).isEmpty(), "combined filters");
                check(catalog.filtered(section, "", true, Set.of("draft_ruins")).getFirst().id().equals("draft_ruins"),
                        "only new");
            }
        } finally {
            Locale.setDefault(previous);
        }
        check(!DiaryCatalog.isNew(false, part -> false, () -> 2), "unknown read state");
        check(DiaryCatalog.isNew(true, part -> false, () -> { throw new AssertionError("unneeded pagination"); }),
                "unread first sheet");
        check(DiaryCatalog.isNew(true, part -> part == 0, () -> 2), "unread continuation");
        check(!DiaryCatalog.isNew(true, part -> true, () -> 2), "all sheets read");
    }

    private static void connectionNavigation() {
        var resume = new DiaryNavigation(false);
        check(resume.mode() == DiaryNavigation.Mode.INDEX && resume.indexSection() == DiarySection.CHRONICLES,
                "before arrival");
        check(new DiaryNavigation(true).mode() == DiaryNavigation.Mode.FATE, "first open after arrival");
        resume.select(DiarySection.CRAFT);
        var index = resume.index();
        index.query = "anvil";
        index.onlyNew = true;
        index.scroll = 70;
        resume.open("ink_anvil");
        resume.setPart(2, 5);
        resume.onOpen(false);
        check(resume.mode() == DiaryNavigation.Mode.ENTRY && resume.part() == 2, "book reopens at the reader");
        resume.validate(new DiaryCatalog(List.of("ink_anvil", "intro"), key -> key));
        check(resume.mode() == DiaryNavigation.Mode.ENTRY && resume.part() == 2, "snapshot preserves reader");
        resume.setPart(resume.part(), 2);
        check(resume.part() == 1, "part clamped after repagination");
        resume.backToIndex();
        check(resume.index() == index && index.query.equals("anvil") && index.onlyNew && index.scroll == 70,
                "index restored");
        resume.open("draft_armor");
        check(resume.part() == 0, "independent entry parts");
        resume.open("ink_anvil");
        check(resume.part() == 1, "part restored on reentry");
        resume.validate(new DiaryCatalog(List.of("intro"), key -> key));
        check(resume.mode() == DiaryNavigation.Mode.INDEX && resume.index() == index, "lost entry returns to its index");
        resume.onOpen(true);
        check(resume.mode() == DiaryNavigation.Mode.FATE, "first reopening after arrival");
        resume.setPart(4, 6);
        resume.setPart(resume.part(), 2);
        check(resume.part() == 1, "Fate update clamps own part");
        resume.backToIndex();
        check(resume.index() == index, "contents remembers index from Fate");
        resume.onOpen(true);
        check(resume.mode() == DiaryNavigation.Mode.INDEX, "later reopens resume the remembered view");
        resume.select(DiarySection.LEGENDS);
        check(resume.index() != index && resume.index().query.isEmpty(), "independent section filters");
        check(new DiaryNavigation(false).index() != index, "new connection");
    }

    private static void viewportAndScroll() {
        for (int[] screen : List.of(new int[]{1280, 720}, new int[]{1920, 1080}, new int[]{2560, 1440},
                new int[]{853, 479}, new int[]{200, 150})) {
            int maximum = Math.max(1, Math.min(screen[0] / 320, screen[1] / 240));
            for (int scale = 1; scale <= maximum; scale++) {
                int width = Math.ceilDiv(screen[0], scale), height = Math.ceilDiv(screen[1], scale);
                var book = DiaryLayout.fit(width, height);
                var art = book.bounds(-DiaryLayout.LEFT_EXTRA, 0, DiaryLayout.BOOK, DiaryLayout.BOOK);
                check(art.left() >= 0 && art.top() >= 0 && art.right() <= width && art.bottom() <= height,
                        "book fits GUI");
                var paper = book.bounds(64, 23, 194, 237);
                var index = DiaryLayout.index(paper, 11, 24, 14, 33, 11);
                var rows = index.rows();
                check(index.search().width() > 0 && index.clear().left() > index.search().right(), "search and clear fit");
                check(index.search().bottom() < index.filter().top(), "filter below search");
                check(index.switchSection().bottom() < rows.top() && rows.height() >= 11
                        && rows.bottom() <= index.footerY() && index.footerY() <= paper.bottom(), "index stays in paper");
                check(rows.contains(rows.left(), rows.top()) && rows.contains(rows.right() - 0.5, rows.bottom() - 0.5),
                        "visible hit bounds");
                check(!rows.contains(rows.left(), rows.top() - 0.1) && !rows.contains(rows.right(), rows.top())
                        && !rows.contains(rows.left(), rows.bottom()), "clipped hits excluded");
                check(DiaryLayout.clampScroll(5000, 3000, rows.height()) == 3000 - rows.height(), "clamp bottom");
                check(DiaryLayout.clampScroll(5000, 5, rows.height()) == 0, "clamp after filtering");
                check(DiaryLayout.clampScroll(5000, 0, rows.height()) == 0, "clamp after reset");
                check(DiaryLayout.clampScroll(-1, 3000, rows.height()) == 0, "clamp top");
            }
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
