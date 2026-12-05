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
        var lines = IntStream.range(0, 40)
                .mapToObj(i -> new DiaryPagination.Row<>(new DiaryPagination.Anchor("row" + i, 0), 1, "x", 10, 0, false))
                .toList();
        var alternating = DiaryPagination.pages(lines, 100, 120);
        check(alternating.get(0).to() == 10 && alternating.get(1).to() == 22,
                "right leaf uses its own text height");
        var semantic = IntStream.range(0, 16)
                .mapToObj(i -> new DiaryPagination.Row<>(new DiaryPagination.Anchor("paragraph", i), i + 1,
                        "line", 10, 0, false, i == 6, false, i == 9))
                .toList();
        check(DiaryPagination.pages(semantic, 100).getFirst().to() == 7,
                "sentence ending takes precedence over a split phrase");
        var linked = IntStream.range(0, 12)
                .mapToObj(i -> new DiaryPagination.Row<>(new DiaryPagination.Anchor("paragraph", i), i + 1,
                        "line", 10, 0, false, false, false, i == 5))
                .toList();
        check(DiaryPagination.pages(linked, 60).getFirst().to() == 5, "a wrapped recipe moves intact");
        var checklist = IntStream.range(0, 11)
                .mapToObj(i -> new DiaryPagination.Row<>(new DiaryPagination.Anchor(i < 6 ? "hint" : "goals", i),
                        i + 1, "line", 10, 0, false, false, true, false))
                .toList();
        check(DiaryPagination.pages(checklist, 100).getFirst().to() == 6, "a short checklist stays together");
        richContentPagination();
        viewportAndScroll();
        longReadingAndLegacyCoverage();
        System.out.println("Diary catalog, navigation and layout checks passed");
    }

    private static void richContentPagination() {
        var title = new DiaryPagination.Row<>(new DiaryPagination.Anchor("title", 0), 5, "title", 12, 0, true);
        var prose = new DiaryPagination.Row<>(new DiaryPagination.Anchor("prose", 0), 5, "prose", 20, 5, false);
        var heading = new DiaryPagination.Row<>(new DiaryPagination.Anchor("heading", 0), 7, "heading", 12, 5, true);
        var picture = new DiaryPagination.Row<String>(new DiaryPagination.Anchor("picture", 0), 14, null, 46, 6, false, true, true, false);
        var rows = new ArrayList<>(List.of(title, prose, heading, picture));
        for (int i = 0; i < 180; i++) {
            var anchor = new DiaryPagination.Anchor("table", i * 1_000_000);
            rows.add(new DiaryPagination.Row<>(anchor, anchor.offset() + 1, null, 17, 1, false, true, true, false));
        }
        var pages = DiaryPagination.pages(rows, 64, 86);
        check(pages.getFirst().to() == 2, "heading moves with the measured illustration and caption");
        int next = 0;
        for (int i = 0; i < pages.size(); i++) {
            var page = pages.get(i);
            check(page.from() == next && page.to() > next, "rich rows appear once and preserve order");
            int height = rows.get(next).height();
            for (int j = next + 1; j < page.to(); j++) height += rows.get(j).height() + rows.get(j).gap();
            check(height <= (i % 2 == 0 ? 64 : 86), "rich rows respect both leaf capacities");
            next = page.to();
        }
        check(next == rows.size() && DiaryPagination.locate(rows, new DiaryPagination.Anchor("table", 78_000_000)) == 82,
                "table row anchor survives reflow");
    }

    private static void catalogSizesAndOrdering() {
        var known = DiarySection.TABS.stream().flatMap(section -> section.entries().stream()).toList();
        check(known.size() == 57 && Set.copyOf(known).size() == 57, "49 legacy entries, five shards and three trophies");
        check(DiarySection.COLLECTION.entries().equals(List.of("collection_invitation",
                "collection_howling_shard_1", "collection_howling_shard_2", "collection_howling_shard_3",
                "collection_howling_shard_4", "collection_howling_shard_5",
                "collection_orion_ascension_trophy", "collection_berengar_ascension_trophy",
                "collection_azatoth_ascension_trophy")), "authored shard and trophy order");
        check(DiarySection.TABS.equals(List.of(DiarySection.FATE, DiarySection.CHRONICLES, DiarySection.WORLD,
                DiarySection.BESTIARY, DiarySection.CRAFT, DiarySection.TRIALS, DiarySection.VOWS,
                DiarySection.COLLECTION)), "authored physical tab order");
        check(DiarySection.LEGENDS.physicalTab() == DiarySection.COLLECTION
                && DiarySection.COLLECTION.relatedIndex() == DiarySection.LEGENDS
                && DiarySection.LEGENDS.relatedIndex() == DiarySection.COLLECTION
                && DiarySection.CHRONICLES.relatedIndex() == null, "Legends parent and transition");
        for (int size : List.of(0, 1, 49, 54, 100, 300)) {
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
        var legends = new DiaryCatalog(List.of("legend_open", "legend_untranslated", "collection_legend"),
                key -> key.equals(DiaryCatalog.titleKey("legend_untranslated")) ? null : key);
        check(legends.entries(DiarySection.LEGENDS).stream().map(DiaryCatalog.Entry::id).toList().equals(List.of("legend_open")),
                "only personally open, translated legend appears in Legends");
        check(legends.entries(DiarySection.COLLECTION).getFirst().id().equals("collection_legend")
                && !legends.contains("legend_closed"), "collection ordering and hidden unopened legend");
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
        check(!DiaryCatalog.isNew(false, "intro", Set.of()), "unknown read state");
        check(DiaryCatalog.isNew(true, "intro", Set.of("another")), "unfamiliar entry");
        check(!DiaryCatalog.isNew(true, "intro", Set.of("intro")), "stable seen ID");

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
        var anchor = new DiaryPagination.Anchor("2", 347);
        resume.setAnchor(anchor);
        resume.onOpen(false);
        check(resume.mode() == DiaryNavigation.Mode.ENTRY && resume.anchor().equals(anchor), "book reopens at the reader");
        resume.validate(new DiaryCatalog(List.of("ink_anvil", "intro"), key -> key));
        check(resume.mode() == DiaryNavigation.Mode.ENTRY && resume.anchor().equals(anchor), "snapshot preserves reader");
        resume.backToIndex();
        check(resume.index() == index && index.query.equals("anvil") && index.onlyNew && index.scroll == 70,
                "index restored");
        resume.open("draft_armor");
        check(resume.anchor().offset() == 0, "independent entry anchors");
        resume.open("ink_anvil");
        check(resume.anchor().equals(anchor), "anchor restored on reentry");
        resume.validate(new DiaryCatalog(List.of("intro"), key -> key));
        check(resume.mode() == DiaryNavigation.Mode.INDEX && resume.index() == index, "lost entry returns to its index");
        resume.onOpen(true);
        check(resume.mode() == DiaryNavigation.Mode.FATE, "first reopening after arrival");
        resume.setFatePart(4, 6);
        resume.setFatePart(resume.fatePart(), 2);
        check(resume.fatePart() == 1, "Fate update clamps own part");
        resume.backToIndex();
        check(resume.index() == index, "contents remembers index from Fate");
        resume.onOpen(true);
        check(resume.mode() == DiaryNavigation.Mode.INDEX, "later reopens resume the remembered view");
        resume.select(DiarySection.LEGENDS);
        check(resume.index() != index && resume.index().query.isEmpty(), "independent section filters");
        check(new DiaryNavigation(false).index() != index, "new connection");
        resume.open("example");
        check(resume.back() && resume.indexSection() == DiarySection.LEGENDS && resume.mode() == DiaryNavigation.Mode.INDEX, "back from entry to Legends");
        check(resume.back() && resume.indexSection() == DiarySection.COLLECTION, "back from Legends to Collection");
        check(!resume.back(), "top-level index closes");
        resume.select(DiarySection.FATE);
        check(resume.back() && resume.mode() == DiaryNavigation.Mode.INDEX, "back from Fate to previous index");
    }

    private static void viewportAndScroll() {
        var compact = DiaryLayout.fit(480, 255, true);
        check(compact.spread(), "compact spread at typical GUI scale");
        for (boolean reader : new boolean[]{true, false}) {
            var fit = DiaryLayout.fit(480, 255, reader);
            check(fit.book().width() <= Math.round(480 * .84f), "compact width includes tabs");
            check(fit.book().height() <= Math.round(255 * .82f), "compact height");
            check(fit.tab(7).bottom() <= fit.book().bottom(), "last tab stays beside book");
        }
        check(DiaryLayout.fit(410, 205, true).scroll(), "small GUI keeps scroll fallback");
        for (int[] screen : List.of(new int[]{1280, 720}, new int[]{1920, 1080}, new int[]{2560, 1440},
                new int[]{853, 479}, new int[]{200, 150})) {
            int maximum = Math.max(1, Math.min(screen[0] / 320, screen[1] / 240));
            for (int scale = 1; scale <= maximum; scale++) {
                int width = Math.ceilDiv(screen[0], scale), height = Math.ceilDiv(screen[1], scale);
                var book = DiaryLayout.fit(width, height, true);
                var art = book.book();
                check(art.left() >= 0 && art.top() >= 0 && art.right() <= width && art.bottom() <= height,
                        "book fits GUI");
                for (int slot = 0; slot < 8; slot++) {
                    var tab = book.tab(slot);
                    check(tab.contains(tab.left(), tab.top()) && !tab.contains(tab.right(), tab.top())
                            && !tab.contains(tab.left(), tab.bottom()), "tab hover and click edges");
                    if (slot > 0) check(book.tab(slot - 1).bottom() <= tab.top(), "tabs do not overlap");
                    check(tab.width() > 0 && tab.height() > 0 && tab.left() >= 0 && tab.top() >= 0
                            && tab.right() <= width && tab.bottom() <= height, "all tabs fit");
                }
                var first = book.column(0);
                check(first.top() > book.back().bottom() && (book.spread() || first.bottom() < book.footer().top()), "reader controls clear");
                check(Math.abs(art.width() - book.source().width() * book.scale()) <= 1
                        && Math.abs(art.height() - book.source().height() * book.scale()) <= 1,
                        "one scale preserves authored proportions");
                check(first.bottom() <= book.map(new DiaryLayout.Bounds(0, 0, 0, 218)).bottom(),
                        "text stays above seals");
                if (book.spread()) {
                    var right = book.column(1);
                    check(right.width() >= 103 && first.right() < right.left() && right.bottom() < book.footer().top(), "spread gutter");
                }
                var paper = DiaryLayout.fit(width, height, false).indexPaper();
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

    private static void longReadingAndLegacyCoverage() {
        for (String phrase : List.of("A lamp burns beside the northern window. ",
                "Лампа горит рядом с северным окном. ")) {
            String block = phrase.repeat(80);
            var rows = new ArrayList<DiaryPagination.Row<String>>();
            rows.add(new DiaryPagination.Row<>(new DiaryPagination.Anchor("@title", 0), 0, "", 13, 0, true));
            rows.add(new DiaryPagination.Row<>(new DiaryPagination.Anchor("blank", 0), 0, "", 12, 6, false));
            // 2,400–2,800 words overall, across five stable blocks and a blank paragraph.
            for (int paragraph = 0; paragraph < 5; paragraph++) {
                for (int from = 0; from < block.length(); from += 24) {
                    int to = Math.min(from + 24, block.length());
                    rows.add(new DiaryPagination.Row<>(new DiaryPagination.Anchor("p" + paragraph, from),
                            to, block.substring(from, to), 12, from == 0 ? 6 : 0, false));
                }
            }
            for (int height : List.of(1, 84, 220, 360)) {
                var pages = DiaryPagination.pages(rows, height);
                int next = 0;
                for (var page : pages) {
                    check(page.from() == next && page.to() > next, "pagination covers logical ranges exactly once");
                    next = page.to();
                }
                check(next == rows.size(), "last source range is present");
                if (height == 84) check(pages.size() > 64, "physical pages can exceed the server limit");
                int row = DiaryPagination.locate(rows, new DiaryPagination.Anchor("p2", 753));
                check(rows.get(row).start().offset() == 744, "semantic anchor after wrapping");
                check(rows.get(DiaryPagination.locate(rows, new DiaryPagination.Anchor("p2", Integer.MAX_VALUE)))
                        .start().block().equals("p2"), "shorter translation clamps inside block");
                int first = DiaryPagination.firstPage(DiaryPagination.pageAt(pages, row), 2);
                check(first % 2 == 0 && pages.get(first).from() <= row, "anchor visible on its spread");
            }
        }
        check(DiaryPagination.pages(List.of(), 200).size() == 1, "empty reader");
        check(DiaryPagination.lastPage(2, 2, 3) == 2, "odd last leaf stands alone");
        check(DiaryPagination.lastPage(2, 2, 4) == 3, "even last spread contains both leaves");
        var view = new DiaryFamiliarity();
        for (int i = 0; i < 12; i++) check(!view.observe("entry", true), "wait for initial snapshot");
        view.confirm(List.of());
        for (int i = 0; i < 9; i++) check(!view.observe("entry", true), "below dwell threshold");
        check(!view.observe("entry", false), "obscured or clipped");
        for (int i = 0; i < 9; i++) check(!view.observe("entry", true), "dwell restarted");
        check(!view.observe("letter", true), "switch resets dwell");
        for (int i = 0; i < 9; i++) check(!view.observe("entry", true), "new visit");
        check(view.observe("entry", true), "tenth visible tick yields an ACK");
        check(view.isNew("entry") && !view.observe("entry", true), "pending stays NEW without duplicates");
        view.confirm(List.of("entry"));
        view.confirm(List.of("letter"));
        view.confirm(List.of());
        check(!view.isNew("entry") && !view.isNew("letter"), "monotone shared snapshot and deltas");
        view.resetConnection();
        check(!view.isNew("entry"), "new connection waits for its own snapshot");
        view.confirm(List.of());
        check(view.isNew("entry"), "new connection has no prior marks");
        check(DiaryFamiliarity.fullyVisible(10, 8.1f, 10, 19, 50.4f, 51), "scaled row fits");
        check(!DiaryFamiliarity.fullyVisible(9, 8.1f, 10, 19, 50, 51), "clipped above");
        check(!DiaryFamiliarity.fullyVisible(11, 8.1f, 10, 19, 50, 51), "clipped below");
        check(!DiaryFamiliarity.fullyVisible(10, 8.1f, 10, 19, 51.1f, 51), "clipped horizontally");

    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
