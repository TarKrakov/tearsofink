package com.tarkrakov.tearsofink.client.prologue;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.client.hud.FateHud;
import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import com.tarkrakov.tearsofink.prologue.FateProgress;
import com.tarkrakov.tearsofink.sound.ModSounds;
import com.tarkrakov.tearsofink.vow.Vow;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tarkrakov.tearsofink.client.prologue.DiaryPagination.*;
import static com.tarkrakov.tearsofink.client.prologue.DiaryNavigation.Mode.*;
import static org.lwjgl.glfw.GLFW.*;

/** Historian's Diary with an index, a single-entry reader, and the personal Fate overview. */
public class DiaryScreen extends Screen {
	private static final int AW = 18, AH = 12;
	private static final int TEXT = 0x2A1E2C, TITLE = DiaryReader.TITLE, FADED = 0x6E5E62, NUMBER = 0x5A4A40;
	private static final int READ_TICKS = 10;

	private static List<String> entries = List.of();
	/** -1 until the personal snapshot arrives. Also used by FateHud. */
	public static int fateMask = -1;
	private static final Set<String> readPages = new HashSet<>();
	private static boolean readReady;
	private static int readRevision;
	private static DiaryNavigation session;

	public static void receiveEntries(List<String> unlocked) {
		entries = List.copyOf(unlocked);
	}

	public static void receiveRead(List<String> pages) {
		readPages.clear();
		readPages.addAll(pages);
		readReady = true;
		readRevision++;
	}

	public static void resetConnection() {
		entries = List.of();
		fateMask = -1;
		readPages.clear();
		readReady = false;
		readRevision++;
		session = null;
	}

	private record Sheet(List<FormattedCharSequence> heading, List<FormattedCharSequence> lines) {}
	private record ReaderKey(String entry, int width, int height, int rightHeight, boolean spread, boolean scroll) {}
	private record VisibleRow(int index, int y, DiaryLayout.Bounds column) {}

	private final DiaryNavigation navigation;
	private final long openedAt = System.nanoTime();
	private final Map<String, List<DiaryReadCoverage.Part>> legacy = new HashMap<>();
	private ReaderKey readerKey;
	private DiaryContent content;
	private Map<String, Integer> legacyOffsets = Map.of();
	private DiaryReader.Book reader;
	private int readerPage;
	private double readerScroll;
	private List<VisibleRow> visible = List.of();
	private int[] dwell = new int[0];
	private List<Sheet> fateSheets = List.of();
	private int fateWidth;
	private int fateRows, fateRightRows;
	private double fateScroll;
	private List<String> builtFrom;
	private Language builtLanguage;
	private DiaryCatalog catalog;
	private int builtReadRevision = -1;
	private Set<String> fresh = Set.of();
	private Set<DiarySection> freshTabs = Set.of();
	private int builtFate = Integer.MIN_VALUE;
	private Vow builtVow;
	private boolean builtHud;

	private DiaryLayout layout;
	private boolean controlsDirty;
	private DiaryIndexList indexList;
	private ParchmentSearch search;
	private LabelButton filter;
	private List<FormattedCharSequence> indexHeading = List.of(), indexFooter = List.of();
	private int headingY, footerY;
	private ResourceLocation hoveredRecipe;

	public DiaryScreen() {
		super(Component.translatable("diary.tears-of-ink.title"));
		boolean arrived = entries.contains(DiaryEntries.FIRST_STEPS)
				|| (fateMask >= 0 && FateProgress.Goal.ARRIVAL.done(fateMask));
		if (session == null) session = new DiaryNavigation(arrived);
		else session.onOpen(arrived);
		navigation = session;
	}

	@Override
	protected void init() {
		resetReading();
		if (tooSmall()) {
			clearWidgets();
			return;
		}
		updateLayout();
		controlsDirty = true;
		refresh();
	}

	private boolean tooSmall() {
		return width < DiaryLayout.MIN_WIDTH || height < DiaryLayout.MIN_HEIGHT;
	}

	private void refresh() {
		if (tooSmall()) return;
		Language language = Language.getInstance();
		boolean languageChanged = language != builtLanguage;
		if (languageChanged) {
			builtLanguage = language;
			legacy.clear();
			readerKey = null;
			content = null;
			resetReading();
			builtFate = Integer.MIN_VALUE;
			controlsDirty = true;
		}
		boolean catalogChanged = languageChanged || entries != builtFrom;
		if (catalogChanged) {
			builtFrom = entries;
			catalog = new DiaryCatalog(builtFrom, key -> language.has(key) ? language.getOrDefault(key) : null);
			var mode = navigation.mode();
			navigation.validate(catalog);
			if (mode != navigation.mode()) {
				updateLayout();
				resetReading();
				controlsDirty = true;
			}
		}
		boolean freshnessChanged = catalogChanged || builtReadRevision != readRevision;
		if (freshnessChanged) {
			builtReadRevision = readRevision;
			Set<String> unread = new HashSet<>();
			Set<DiarySection> tabs = new HashSet<>();
			if (readReady) {
				for (DiarySection section : DiarySection.values()) {
					for (var entry : catalog.entries(section)) {
						String id = entry.id();
						if (DiaryCatalog.isNew(true, part -> !unreadPart(id, part), () -> legacyParts(id).size())) {
							unread.add(id);
							tabs.add(section.physicalTab());
						}
					}
				}
			}
			fresh = unread;
			freshTabs = tabs;
		}
		if (navigation.mode() == ENTRY) refreshReader();
		else if (navigation.mode() == FATE) refreshFate();
		if (controlsDirty) rebuildControls();
		else if (freshnessChanged) {
			if (indexList != null) updateIndexList();
			if (catalogChanged) updateTabTooltips();
		}
	}

	private boolean unreadPart(String id, int part) {
		return readReady && !readPages.contains(DiaryEntries.readKey(id, part));
	}

	private void updateLayout() {
		layout = DiaryLayout.fit(width, height, navigation.mode() == ENTRY);
	}

	private List<DiaryReadCoverage.Part> legacyParts(String id) {
		return legacy.computeIfAbsent(id, entry -> {
			var title = DiaryRecipeLinks.decorate(Component.translatable(DiaryCatalog.titleKey(entry)));
			String key = entry.equals(DiaryEntries.COLLECTION_INVITATION)
					? "letter.tears-of-ink.invitation" : DiaryCatalog.textKey(entry);
			return DiaryReader.legacyParts(font, title, Component.translatableWithFallback(key, "").getString());
		});
	}

	private void refreshReader() {
		var column = layout.column(0);
		// Equally sized columns use the smaller width if centering leaves an odd pixel.
		int width = layout.spread() ? Math.min(column.width(), layout.column(1).width()) : column.width();
		int rightHeight = layout.spread() ? layout.column(1).height() : column.height();
		var key = new ReaderKey(navigation.entry(), width, column.height(), rightHeight, layout.spread(), layout.scroll());
		if (key.equals(readerKey)) return;
		if (content == null || !content.id().equals(key.entry())) {
			content = DiaryContent.load(key.entry(), builtLanguage, minecraft.getResourceManager());
			var offsets = new HashMap<String, Integer>();
			for (var block : content.blocks()) offsets.put(block.id(), block.legacyOffset());
			legacyOffsets = Map.copyOf(offsets);
		}
		readerKey = key;
		reader = DiaryReader.layout(font, content, textWidth(width), column.height(), rightHeight);
		int row = locate(reader.rows(), navigation.anchor());
		readerPage = firstPage(pageAt(reader.pages(), row), columns());
		readerScroll = DiaryLayout.clampScroll(reader.tops()[row], reader.height(), column.height());
		resetReading();
		dwell = new int[reader.rows().size()];
	}

	@Override
	public void tick() {
		super.tick();
		refresh();
		if (tooSmall() || navigation.mode() != ENTRY || !content.legacy() || !readReady || visible.isEmpty()
				|| !minecraft.isWindowActive() || !ClientPlayNetworking.canSend(DiaryEntries.ReadPage.TYPE)) {
			resetReading();
			return;
		}
		var coverage = navigation.coverage(builtLanguage);
		var parts = legacyParts(content.id());
		boolean changed = false;
		for (var v : visible) {
			if (v.y() < v.column().top() || v.y() + font.lineHeight * DiaryReader.TEXT_SCALE > v.column().bottom()) continue;
			if (dwell[v.index()] >= READ_TICKS || ++dwell[v.index()] < READ_TICKS) continue;
			var row = reader.rows().get(v.index());
			String block = row.start().block();
			boolean title = DiaryContent.TITLE_ID.equals(block);
			int base = title ? 0 : legacyOffsets.get(block);
			coverage.see(title, base + row.start().offset(), base + row.end());
			changed = true;
		}
		if (!changed) return;
		for (int part = 0; part < Math.min(64, parts.size()); part++) {
			if (!unreadPart(content.id(), part) || !coverage.covers(parts.get(part))) continue;
			ClientPlayNetworking.send(new DiaryEntries.ReadPage(content.id(), part));
			readPages.add(DiaryEntries.readKey(content.id(), part));
			readRevision++;
		}
	}

	private void refreshFate() {
		var column = layout.column(0);
		int rows = !layout.spread() ? Integer.MAX_VALUE : column.height() / DiaryReader.BODY_STEP;
		int rightRows = layout.spread() ? layout.column(1).height() / DiaryReader.BODY_STEP : rows;
		int wrapWidth = textWidth(layout.spread() ? Math.min(column.width(), layout.column(1).width()) : column.width());
		if (builtFate == fateMask && builtVow == Vow.CLIENT && builtHud == FateHud.enabled()
				&& fateWidth == wrapWidth && fateRows == rows && fateRightRows == rightRows) return;
		builtFate = fateMask;
		builtVow = Vow.CLIENT;
		builtHud = FateHud.enabled();
		fateWidth = wrapWidth;
		fateRows = rows;
		fateRightRows = rightRows;
		List<Sheet> result = new ArrayList<>();
		buildFate(result);
		fateSheets = List.copyOf(result);
		navigation.setFatePart(firstPage(Math.min(navigation.fatePart(), fateSheets.size() - 1), columns()), fateSheets.size());
		fateScroll = layout.spread() ? 0 : DiaryLayout.clampScroll(fateScroll, fateHeight(), column.height());
	}

	private int fateHeight() {
		var sheet = fateSheets.get(navigation.fatePart());
		return DiaryReader.BODY_STEP * (sheet.heading().size() + sheet.lines().size()) + (sheet.heading().isEmpty() ? 0 : 5);
	}

	/** Overview, then one independent quest chain per chapter. No fictional future goals. */
	private void buildFate(List<Sheet> result) {
		String prefix = "diary.tears-of-ink.fate.";
		var heading = font.split(sectionTitle(DiarySection.FATE), fateWidth);
		List<FormattedCharSequence> body = new ArrayList<>();
		if (fateMask < 0) {
			body.addAll(font.split(Component.translatable(prefix + "sync"), fateWidth));
			result.add(new Sheet(heading, List.copyOf(body)));
			return;
		}
		body.addAll(font.split(Component.translatable(prefix + "overview"), fateWidth));
		for (var track : FateProgress.Track.values()) {
			body.add(FormattedCharSequence.EMPTY);
			body.addAll(font.split(Component.translatable(prefix + "track." + track.id)
					.withStyle(style -> style.withColor(TITLE).withBold(true)), fateWidth));
			var active = FateProgress.active(track, fateMask, builtVow);
			if (active != null) body.addAll(font.split(DiaryRecipeLinks.decorate(Component.translatable(
					prefix + active.textId(builtVow) + ".title")), fateWidth));
			else body.addAll(font.split(Component.translatable(prefix + (trackFinished(track) ? "track_done" : "track_wait"))
					.withStyle(style -> style.withColor(FADED)), fateWidth));
		}
		body.add(FormattedCharSequence.EMPTY);
		body.addAll(font.split(Component.translatable(prefix + "hud_toggle",
				Component.translatable(prefix + (builtHud ? "hud_on" : "hud_off")),
				FateHud.keyLabel()).withStyle(style -> style.withColor(FADED)), fateWidth));
		appendSheets(result, heading, body);
		for (var track : FateProgress.Track.values()) buildTrack(result, prefix, track);
	}

	private boolean trackFinished(FateProgress.Track track) {
		return track.goalsFor(builtVow).stream().allMatch(goal -> goal.done(fateMask) || FateProgress.skipped(goal, fateMask));
	}

	private void buildTrack(List<Sheet> result, String prefix, FateProgress.Track track) {
		var heading = font.split(Component.translatable(prefix + "track." + track.id), fateWidth);
		var active = FateProgress.active(track, fateMask, builtVow);
		List<FormattedCharSequence> body = new ArrayList<>();
		long done = track.goalsFor(builtVow).stream().filter(goal -> goal.done(fateMask)).count();
		long skipped = track.goalsFor(builtVow).stream().filter(goal -> FateProgress.skipped(goal, fateMask)).count();
		body.addAll(font.split(Component.translatable(prefix + "summary", done, track.goalsFor(builtVow).size() - skipped), fateWidth));
		if (active != null) {
			body.add(FormattedCharSequence.EMPTY);
			body.addAll(font.split(Component.translatable(prefix + "next").withStyle(style -> style.withColor(TITLE)), fateWidth));
			body.addAll(font.split(DiaryRecipeLinks.decorate(Component.translatable(prefix + active.textId(builtVow) + ".title")
					.withStyle(ChatFormatting.BOLD)), fateWidth));
			body.addAll(font.split(DiaryRecipeLinks.decorate(Component.translatable(prefix + active.textId(builtVow) + ".hint")), fateWidth));
		} else {
			body.addAll(font.split(Component.translatable(prefix + (trackFinished(track) ? "track_done" : "track_wait")), fateWidth));
		}
		body.add(FormattedCharSequence.EMPTY);
		for (var goal : track.goalsFor(builtVow)) {
			boolean complete = goal.done(fateMask);
			boolean skippedGoal = FateProgress.skipped(goal, fateMask);
			String state = complete ? "done" : skippedGoal ? "skipped" : goal == active ? "active"
					: FateProgress.optional(goal) ? "optional" : "pending";
			var label = Component.translatable(prefix + "state." + state).append(" ")
					.append(DiaryRecipeLinks.decorate(Component.translatable(prefix + goal.textId(builtVow) + ".title")))
					.withStyle(style -> style.withColor(complete || skippedGoal ? FADED : goal == active ? TITLE : TEXT)
							.withStrikethrough(complete).withBold(goal == active));
			body.addAll(font.split(label, fateWidth));
		}
		if (track == FateProgress.Track.CRAFT) {
			body.add(FormattedCharSequence.EMPTY);
			body.addAll(font.split(Component.translatable(prefix + "side_hint").withStyle(style -> style.withColor(FADED)), fateWidth));
		}
		appendSheets(result, heading, body);
	}

	private void appendSheets(List<Sheet> result, List<FormattedCharSequence> heading, List<FormattedCharSequence> body) {
		int offset = 0;
		// Reserve the heading gap on paginated Fate screens.
		int headingRows = Math.min(heading.size(), Math.max(1, fateRows - 2));
		if (headingRows < heading.size()) {
			var combined = new ArrayList<>(heading.subList(headingRows, heading.size()));
			combined.addAll(body);
			body = combined;
			heading = heading.subList(0, headingRows);
		}
		do {
			var title = offset == 0 ? heading : List.<FormattedCharSequence>of();
			int rows = result.size() % 2 == 0 ? fateRows : fateRightRows;
			int end = offset + Math.min(Math.max(1, rows - title.size() - (title.isEmpty() ? 0 : 1)), body.size() - offset);
			// Keep the last two lines of a paragraph together when a sheet must break.
			if (end - offset > 2 && end < body.size() && body.get(end) != FormattedCharSequence.EMPTY
					&& (end + 1 == body.size() || body.get(end + 1) == FormattedCharSequence.EMPTY)
					&& body.get(end - 1) != FormattedCharSequence.EMPTY) end--;
			result.add(new Sheet(title, List.copyOf(body.subList(offset, end))));
			offset = end;
		} while (offset < body.size());
	}

	private static Component sectionTitle(DiarySection section) {
		return Component.translatable("diary.tears-of-ink.section." + section.id);
	}

	private static Component indexText(String key) {
		return Component.translatable("diary.tears-of-ink.index." + key);
	}

	private void rebuildControls() {
		controlsDirty = false;
		DiarySection focusTab = getFocused() instanceof TabButton tab ? tab.section : null;
		setFocused((GuiEventListener) null);
		clearWidgets();
		indexList = null;
		search = null;
		filter = null;
		if (navigation.mode() == INDEX) buildIndexControls();
		else {
			addRenderableWidget(new LabelButton(layout.back(), indexText("contents"), this::backToIndex));
		}
		DiarySection active = activeTab();
		for (int slot = 0; slot < DiarySection.TABS.size(); slot++) {
			DiarySection tab = DiarySection.TABS.get(slot);
			var button = addRenderableWidget(new TabButton(tab, layout.tab(slot), tab == active));
			if (tab == focusTab) setFocused(button);
		}
		updateTabTooltips();
	}

	private void buildIndexControls() {
		DiarySection section = navigation.indexSection();
		var position = navigation.index();
		var paper = layout.indexPaper();
		int lineHeight = font.lineHeight + 2;
		indexHeading = font.split(sectionTitle(section), Math.max(1, paper.width()));
		headingY = paper.top();
		indexFooter = font.split(indexText("undiscovered"), Math.max(1, paper.width()));
		Component filterLabel = filterLabel();
		DiarySection next = section.relatedIndex();
		Component switchLabel = next == null ? null : sectionTitle(next);
		int filterHeight = Math.max(controlHeight(filterLabel(false), paper.width()), controlHeight(filterLabel(true), paper.width()));
		int switchHeight = switchLabel == null ? 0 : controlHeight(switchLabel, paper.width());
		var index = DiaryLayout.index(paper, indexHeading.size() * lineHeight, filterHeight, switchHeight,
				indexFooter.size() * lineHeight, lineHeight);
		footerY = index.footerY();
		if (footerY == paper.bottom()) indexFooter = List.of();

		var input = index.search();
		var searchHint = indexText("search");
		search = addRenderableWidget(new ParchmentSearch(input, searchHint));
		if (font.width(searchHint) <= search.getInnerWidth()) search.setPlaceholder(searchHint);
		else {
			search.setPlaceholder(indexText("search_short"));
			search.setTooltip(Tooltip.create(searchHint));
		}
		search.setMaxLength(128);
		search.setValue(position.query);
		search.setResponder(query -> {
			position.query = query;
			updateIndexList();
		});
		var clear = addRenderableWidget(new LabelButton(index.clear(), Component.literal("×"), () -> {
			position.onlyNew = false;
			position.scroll = 0;
			filter.setMessage(filterLabel());
			search.setValue("");
			updateIndexList();
		}));
		clear.setTooltip(Tooltip.create(indexText("reset")));
		filter = addRenderableWidget(new LabelButton(index.filter(), filterLabel, () -> {
			position.onlyNew = !position.onlyNew;
			filter.setMessage(filterLabel());
			updateIndexList();
		}));
		if (switchLabel != null) {
			addRenderableWidget(new LabelButton(index.switchSection(), switchLabel, () -> selectSection(next)));
		}
		indexList = addRenderableWidget(new DiaryIndexList(font, layout.spread() ? layout.paper(1) : index.rows(),
				sectionTitle(section), position, this::openEntry));
		updateIndexList();
	}

	private int controlHeight(Component label, int width) {
		return font.split(label, textWidth(width - 6)).size() * DiaryReader.BODY_STEP + 3;
	}

	private Component filterLabel() {
		return filterLabel(navigation.index().onlyNew);
	}

	private static Component filterLabel(boolean onlyNew) {
		return Component.literal(onlyNew ? "☑ " : "□ ").append(indexText("only_new"));
	}

	private void updateIndexList() {
		var section = navigation.indexSection();
		var position = navigation.index();
		var results = catalog.filtered(section, position.query, position.onlyNew, fresh);
		var empty = catalog.entries(section).isEmpty() ? Component.translatable("diary.tears-of-ink.section.empty")
				: indexText("no_matches");
		indexList.update(results, fresh, empty);
	}

	private DiarySection activeTab() {
		if (navigation.mode() == FATE) return DiarySection.FATE;
		return navigation.indexSection().physicalTab();
	}

	private void updateTabTooltips() {
		for (var child : children()) {
			if (child instanceof TabButton tab) tab.updateTooltip();
		}
	}

	private void selectSection(DiarySection next) {
		if ((navigation.mode() == INDEX && navigation.indexSection() == next)
				|| (navigation.mode() == FATE && next == DiarySection.FATE)) return;
		navigation.select(next);
		changedView();
	}

	private void openEntry(String id) {
		if (catalog.contains(id)) {
			navigation.open(id);
			changedView();
		}
	}

	private void backToIndex() {
		navigation.backToIndex();
		changedView();
	}

	private void changedView() {
		resetReading();
		updateLayout();
		controlsDirty = true;
		playTurn();
	}

	private abstract class DiaryButton extends AbstractButton {
		DiaryButton(DiaryLayout.Bounds bounds, Component label) {
			super(bounds.left(), bounds.top(), bounds.width(), bounds.height(), label);
		}

		@Override
		public void playDownSound(SoundManager soundManager) {
			// Navigation uses the original diary sound in changedView().
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}

	private final class LabelButton extends DiaryButton {
		private final Runnable action;
		private List<FormattedCharSequence> lines;

		LabelButton(DiaryLayout.Bounds bounds, Component label, Runnable action) {
			super(bounds, label);
			this.action = action;
			setMessage(label);
		}

		@Override
		public void setMessage(Component label) {
			super.setMessage(label);
			lines = font.split(label, textWidth(getWidth() - 6));
		}

		@Override
		public void onPress() { action.run(); }

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			g.fill(x, y, x + w, y + h, isHoveredOrFocused() ? 0xFFE8C79E : 0xFFD9BB90);
			g.renderOutline(x, y, w, h, isFocused() ? 0xFF682B2A : 0xFFAA8163);
			g.enableScissor(x, y, x + w, y + h);
			int firstY = y + Math.max(0, (h - lines.size() * DiaryReader.BODY_STEP + 1) / 2);
			drawLabels(g, lines, x, firstY, w, DiaryReader.BODY_STEP, TITLE);
			g.disableScissor();
		}
	}

	public final class ParchmentSearch extends EditBox {
		private final DiaryLayout.Bounds field;
		private Component placeholder;

		ParchmentSearch(DiaryLayout.Bounds field, Component hint) {
			super(font, field.left() + 4, field.top() + 3, field.width() - 8, field.height() - 4, hint);
			this.field = field;
			setBordered(false);
			setTextColor(TEXT);
			setTextColorUneditable(FADED);
		}

		@Override
		public boolean isMouseOver(double x, double y) {
			return visible && field.contains(x, y);
		}

		void setPlaceholder(Component hint) {
			placeholder = hint;
		}

		@Override
		public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
			DiaryArtwork.search(g, field, isFocused());
			super.renderWidget(g, mouseX, mouseY, delta);
			if (placeholder != null && getValue().isEmpty() && !isFocused()) {
				g.drawString(font, placeholder, getX(), getY(), FADED, false);
			}
		}
	}

	private final class TabButton extends DiaryButton {
		private final DiarySection section;
		private final boolean activeTab;

		TabButton(DiarySection section, DiaryLayout.Bounds bounds, boolean activeTab) {
			super(bounds, sectionTitle(section));
			this.section = section;
			this.activeTab = activeTab;
		}

		void updateTooltip() {
			setTooltip(Tooltip.create(section == DiarySection.FATE
					? Component.translatable("diary.tears-of-ink.fate.tooltip")
					: Component.translatable("diary.tears-of-ink.section.tooltip", getMessage(), catalog.entries(section).size()
							+ (section == DiarySection.COLLECTION ? catalog.entries(DiarySection.LEGENDS).size() : 0))));
		}

		@Override
		public void onPress() { selectSection(section); }

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			DiaryArtwork.tab(g, x, y, w, h, isHoveredOrFocused(), activeTab);
			if (freshTabs.contains(section)) dot(g, x + w + 2, y + 4);
			if (isFocused()) g.renderOutline(x, y, w, h, 0xFFDCC39B);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		refresh();
		super.render(g, mouseX, mouseY, partialTick);
		if (hoveredRecipe != null) DiaryRecipeLinks.render(g, font, minecraft, hoveredRecipe, mouseX, mouseY, width, height);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		renderTransparentBackground(g);
		if (tooSmall()) {
			hoveredRecipe = null;
			if (width >= 56 && height >= 24) {
				var label = Component.translatable("diary.tears-of-ink.reader.enlarge");
				drawLabels(g, font.split(label, width - 12), 6, 6, width - 12, 12, 0xFFEACFA6);
			}
			return;
		}
		double seconds = (System.nanoTime() - openedAt) / 1_000_000_000.0;
		DiaryArtwork.book(g, layout, seconds);
		hoveredRecipe = switch (navigation.mode()) {
			case INDEX -> null;
			case ENTRY -> drawReader(g, mouseX, mouseY);
			case FATE -> drawFate(g, mouseX, mouseY);
		};
		if (navigation.mode() != INDEX) drawNavigation(g, mouseX, mouseY);
		if (navigation.mode() == INDEX) {
			var paper = layout.indexPaper();
			drawLabels(g, indexHeading, paper.left(), headingY, paper.width(), font.lineHeight + 2, TITLE);
			drawLabels(g, indexFooter, paper.left(), footerY, paper.width(), font.lineHeight + 2, FADED);
		}
	}

	private void drawLabels(GuiGraphics g, List<FormattedCharSequence> lines, int x, int y, int width, int step, int color) {
		for (var line : lines) {
			drawText(g, font, line, x + (width - Math.round(font.width(line) * DiaryReader.TEXT_SCALE)) / 2, y, color);
			y += step;
		}
	}

	static int textWidth(int width) {
		return Math.max(1, (int) (width / DiaryReader.TEXT_SCALE));
	}

	static void drawText(GuiGraphics g, Font font, FormattedCharSequence line, int x, int y, int color) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(DiaryReader.TEXT_SCALE, DiaryReader.TEXT_SCALE, 1);
		g.drawString(font, line, 0, 0, color, false);
		g.pose().popPose();
	}

	private ResourceLocation hitText(FormattedCharSequence line, int x, int y, double mx, double my) {
		return DiaryRecipeLinks.hit(font, line, 0, 0,
				(mx - x) / DiaryReader.TEXT_SCALE, (my - y) / DiaryReader.TEXT_SCALE);
	}

	private int columns() { return layout.spread() ? 2 : 1; }

	private ResourceLocation drawReader(GuiGraphics g, double mx, double my) {
		List<VisibleRow> shown = new ArrayList<>();
		ResourceLocation recipe = null;
		int last = lastPage(readerPage, columns(), reader.pages().size());
		for (int page = readerPage; page <= last; page++) {
			var col = layout.column(page - readerPage);
			var range = reader.pages().get(page);
			int from = layout.scroll() ? reader.rowAt((int) readerScroll) : range.from();
			int to = layout.scroll() ? reader.rows().size() : range.to();
			int origin = col.top() - (layout.scroll() ? (int) readerScroll : reader.tops()[from]);
			g.enableScissor(col.left(), col.top(), col.right(), col.bottom());
			for (int index = from; index < to; index++) {
				var row = reader.rows().get(index);
				int y = origin + reader.tops()[index];
				if (y >= col.bottom()) break;
				if (row.text() == null) {
					g.hLine(col.left() + col.width() / 4, col.right() - col.width() / 4, y + 5, 0xFFAA8163);
				} else {
					drawText(g, font, row.text(), col.left(), y, row.heading() ? TITLE : TEXT);
					if (recipe == null && col.contains(mx, my)) {
						recipe = hitText(row.text(), col.left(), y, mx, my);
					}
				}
				shown.add(new VisibleRow(index, y, col));
			}
			g.disableScissor();
			if (layout.scroll()) drawScrollbar(g, col, readerScroll, reader.height());
		}
		visible = shown;
		return recipe;
	}

	private ResourceLocation drawFate(GuiGraphics g, double mx, double my) {
		int first = navigation.fatePart(), last = lastPage(first, columns(), fateSheets.size());
		ResourceLocation recipe = null;
		for (int page = first; page <= last; page++) {
			var hover = drawFateSheet(g, fateSheets.get(page), layout.column(page - first), mx, my);
			if (hover != null) recipe = hover;
		}
		return recipe;
	}

	private ResourceLocation drawFateSheet(GuiGraphics g, Sheet sheet, DiaryLayout.Bounds col, double mx, double my) {
		ResourceLocation recipe = null;
		int y = col.top() - (int) fateScroll;
		g.enableScissor(col.left(), col.top(), col.right(), col.bottom());
		for (var line : sheet.heading()) {
			drawText(g, font, line, col.left(), y, TITLE);
			if (recipe == null && col.contains(mx, my)) recipe = hitText(line, col.left(), y, mx, my);
			y += DiaryReader.BODY_STEP;
		}
		if (!sheet.heading().isEmpty()) y += 5;
		for (var line : sheet.lines()) {
			if (y >= col.bottom()) break;
			drawText(g, font, line, col.left(), y, TEXT);
			if (recipe == null && col.contains(mx, my)) recipe = hitText(line, col.left(), y, mx, my);
			y += DiaryReader.BODY_STEP;
		}
		g.disableScissor();
		if (!layout.spread()) drawScrollbar(g, col, fateScroll, fateHeight());
		return recipe;
	}

	private static void drawScrollbar(GuiGraphics g, DiaryLayout.Bounds col, double offset, int contentHeight) {
		int height = col.height();
		if (contentHeight <= height || height < 6) return;
		int thumb = Math.max(5, height * height / contentHeight);
		int y = col.top() + (int) (offset * (height - thumb) / (contentHeight - height));
		g.fill(col.right() + 2, y, col.right() + 4, y + thumb, 0xFF986B51);
	}

	static void dot(GuiGraphics g, int x, int y) {
		g.fill(x - 2, y - 1, x + 3, y + 2, 0xFF54242A);
		g.fill(x - 1, y - 2, x + 2, y + 3, 0xFF54242A);
		g.fill(x - 1, y - 1, x + 2, y + 2, 0xFFE3A34B);
	}

	private int currentPage() {
		return navigation.mode() == FATE ? navigation.fatePart() : readerPage;
	}

	private int pageCount() {
		return navigation.mode() == FATE ? fateSheets.size() : reader.pages().size();
	}

	private DiaryLayout.Bounds arrowBounds(int direction) {
		var footer = layout.footer();
		int x = direction < 0 ? footer.left() : footer.right() - AW;
		return new DiaryLayout.Bounds(x, footer.top(), x + AW, footer.bottom());
	}

	private boolean canTurn(int direction) {
		if (navigation.mode() == ENTRY && layout.scroll()) {
			return direction < 0 ? readerScroll > 0 : readerScroll < reader.height() - layout.column(0).height();
		}
		int target = currentPage() + direction * columns();
		return target >= 0 && target < pageCount();
	}

	private void drawNavigation(GuiGraphics g, double mx, double my) {
		int page = currentPage(), total = pageCount();
		int last = lastPage(page, columns(), total);
		if (navigation.mode() == ENTRY && layout.scroll()) {
			int top = (int) readerScroll;
			int bottom = top + Math.max(0, layout.column(0).height() - font.lineHeight);
			page = pageAt(reader.pages(), reader.rowAt(top));
			last = pageAt(reader.pages(), reader.rowAt(bottom));
		}
		Component label = last > page
				? Component.translatable("diary.tears-of-ink.reader.spread", page + 1, last + 1, total)
				: Component.translatable("diary.tears-of-ink.reader.page", page + 1, total);
		var footer = layout.footer();
		int textWidth = footer.width() - 2 * AW - 4;
		if (font.width(label) > textWidth) label = Component.literal((page + 1) + "/" + total);
		if (font.width(label) > textWidth) label = Component.literal(Integer.toString(page + 1));
		g.drawString(font, label, (footer.left() + footer.right() - font.width(label)) / 2,
				footer.top() + 2, NUMBER, false);
		for (int direction : new int[]{-1, 1}) {
			if (!canTurn(direction)) continue;
			var b = arrowBounds(direction);
			String name = direction < 0 ? "diary_prev" : "diary_next";
			boolean hover = b.contains(mx, my);
			g.blit(TearsOfInk.id("textures/gui/" + name + (hover ? "_hover" : "") + ".png"),
					b.left(), b.top(), 0, 0, AW, AH, AW, AH);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == GLFW_MOUSE_BUTTON_RIGHT) {
			if (!tooSmall()) refresh();
			if (navigation.back()) changedView();
			else onClose();
			return true;
		}
		if (tooSmall()) return false;
		refresh();
		if (super.mouseClicked(mx, my, button)) return true;
		if (button != 0 || navigation.mode() == INDEX) return false;
		if (arrowBounds(-1).contains(mx, my)) return turn(-1);
		if (arrowBounds(1).contains(mx, my)) return turn(1);
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		if (tooSmall()) return false;
		refresh();
		if (super.mouseScrolled(mx, my, horizontal, vertical)) return true;
		if (vertical == 0 || !layout.column(0).contains(mx, my)) return false;
		if (navigation.mode() == ENTRY && layout.scroll()) return scrollReader(-36 * vertical);
		if (navigation.mode() == FATE && !layout.spread()) {
			double next = DiaryLayout.clampScroll(fateScroll - 36 * vertical, fateHeight(), layout.column(0).height());
			if (next == fateScroll) return false;
			fateScroll = next;
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (tooSmall()) return super.keyPressed(key, scan, mods);
		refresh();
		if (search != null && getFocused() == search) {
			if (key == GLFW_KEY_ESCAPE) {
				setFocused((GuiEventListener) null);
				return true;
			}
			return super.keyPressed(key, scan, mods);
		}
		if (key == GLFW_KEY_ESCAPE && navigation.mode() == ENTRY) {
			backToIndex();
			return true;
		}
		if (FateHud.matches(key, scan)) {
			FateHud.toggle();
			return true;
		}
		if (indexList != null && (key == GLFW_KEY_UP || key == GLFW_KEY_DOWN)
				&& indexList.keyPressed(key, scan, mods)) {
			setFocused(indexList);
			return true;
		}
		if (navigation.mode() != INDEX) {
			if (key == GLFW_KEY_A || key == GLFW_KEY_LEFT || key == GLFW_KEY_PAGE_UP) return turn(-1);
			if (key == GLFW_KEY_D || key == GLFW_KEY_RIGHT || key == GLFW_KEY_PAGE_DOWN) return turn(1);
			if (navigation.mode() == ENTRY && layout.scroll()) {
				if (key == GLFW_KEY_UP) return scrollReader(-12);
				if (key == GLFW_KEY_DOWN) return scrollReader(12);
				if (key == GLFW_KEY_HOME) return scrollReader(-reader.height());
				if (key == GLFW_KEY_END) return scrollReader(reader.height());
			}
			if (navigation.mode() == FATE && !layout.spread() && (key == GLFW_KEY_UP || key == GLFW_KEY_DOWN)) {
				fateScroll = DiaryLayout.clampScroll(fateScroll + (key == GLFW_KEY_UP ? -12 : 12),
						fateHeight(), layout.column(0).height());
				return true;
			}
		}
		return super.keyPressed(key, scan, mods);
	}

	private void resetReading() {
		if (!visible.isEmpty()) {
			for (var v : visible) dwell[v.index()] = 0;
			visible = List.of();
		}
	}

	private boolean scrollReader(double amount) {
		double next = DiaryLayout.clampScroll(readerScroll + amount, reader.height(), layout.column(0).height());
		if (next == readerScroll) return false;
		readerScroll = next;
		navigation.setAnchor(reader.rows().get(reader.rowAt((int) next)).start());
		resetReading();
		return true;
	}

	private boolean turn(int direction) {
		if (!canTurn(direction)) return false;
		if (navigation.mode() == FATE) {
			navigation.setFatePart(navigation.fatePart() + direction * columns(), fateSheets.size());
			fateScroll = 0;
		} else if (layout.scroll()) {
			scrollReader(direction * Math.max(12, layout.column(0).height() - 12));
		} else {
			readerPage += direction * columns();
			navigation.setAnchor(reader.rows().get(reader.pages().get(readerPage).from()).start());
			resetReading();
		}
		playTurn();
		return true;
	}

	private void playTurn() {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.DIARY_PAGE_TURN, 1.0f));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
