package com.tarkrakov.tearsofink.client.prologue;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.client.hud.FateHud;
import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import com.tarkrakov.tearsofink.prologue.FateProgress;
import com.tarkrakov.tearsofink.sound.ModSounds;
import com.tarkrakov.tearsofink.vow.Vow;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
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
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.tarkrakov.tearsofink.client.prologue.DiaryPagination.*;
import static com.tarkrakov.tearsofink.client.prologue.DiaryNavigation.Mode.*;
import static org.lwjgl.glfw.GLFW.*;

/** Historian's Diary with an index, a single-entry reader, and the personal Fate overview. */
public class DiaryScreen extends Screen {
	private static final int AW = 18, AH = 12;
	private static final float FOOTER_SCALE = .5f;
	private static final int TEXT = 0x2A1E2C, TITLE = DiaryReader.TITLE, FADED = 0x6E5E62, NUMBER = 0x5A4A40;

	private static List<String> entries = List.of();
	/** -1 until the personal snapshot arrives. Also used by FateHud. */
	public static int fateMask = -1;
	private static final DiaryFamiliarity familiarity = new DiaryFamiliarity();
	private static DiaryNavigation session;

	public static void receiveEntries(List<String> unlocked) {
		entries = List.copyOf(unlocked);
	}

	public static void receiveSeen(List<String> seen) {
		familiarity.confirm(seen);
	}

	public static void resetConnection() {
		entries = List.of();
		fateMask = -1;
		familiarity.resetConnection();
		session = null;
	}

	private record Sheet(List<Row<FormattedCharSequence>> rows, int height) {}
	private record ReaderKey(String entry, int width, int height, int rightHeight, boolean spread, boolean scroll) {}

	private final DiaryNavigation navigation;
	private final long openedAt = System.nanoTime();
	private ReaderKey readerKey;
	private DiaryContent content;
	private DiaryReader.Book reader;
	private int readerPage;
	private double readerScroll;
	private String visibleEntry;
	private List<Sheet> fateSheets = List.of();
	private int fateWidth;
	private int fateRows, fateRightRows;
	private double fateScroll;
	private List<String> builtFrom;
	private static volatile int resourceRevision;
	private int builtResourceRevision = -1;
	private Language builtLanguage;

	public static void registerResourceReload() {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
				.registerReloadListener(new SimpleSynchronousResourceReloadListener() {
					@Override
					public ResourceLocation getFabricId() {
						return TearsOfInk.id("diary_content");
					}

					@Override
					public void onResourceManagerReload(ResourceManager resources) {
						resourceRevision++;
					}
				});
	}
	private DiaryCatalog catalog;
	private int builtSeenRevision = -1;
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
		int revision = resourceRevision;
		if (languageChanged || revision != builtResourceRevision) {
			builtLanguage = language;
			builtResourceRevision = revision;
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
		boolean freshnessChanged = catalogChanged || builtSeenRevision != familiarity.revision();
		if (freshnessChanged) {
			builtSeenRevision = familiarity.revision();
			Set<String> unread = new HashSet<>();
			Set<DiarySection> tabs = new HashSet<>();
			for (DiarySection section : DiarySection.values()) {
				for (var entry : catalog.entries(section)) {
					if (familiarity.isNew(entry.id())) {
						unread.add(entry.id());
						tabs.add(section.physicalTab());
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

	private void updateLayout() {
		layout = DiaryLayout.fit(width, height, navigation.mode() == ENTRY);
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
		}
		readerKey = key;
		reader = DiaryReader.layout(font, content, textWidth(width), inkCapacity(column.height()), inkCapacity(rightHeight));
		int row = locate(reader.rows(), navigation.anchor());
		readerPage = firstPage(pageAt(reader.pages(), row), columns());
		readerScroll = DiaryLayout.clampScroll(reader.tops()[row], reader.height(), column.height());
		resetReading();
	}

	@Override
	public void tick() {
		super.tick();
		refresh();
		String id = navigation.entry();
		if (tooSmall() || navigation.mode() != ENTRY || !minecraft.isWindowActive()
				|| minecraft.screen != this || minecraft.getOverlay() != null
				|| !ClientPlayNetworking.canSend(DiaryEntries.SeenEntry.TYPE)) {
			resetReading();
			return;
		}
		if (familiarity.observe(id, visibleEntry != null && visibleEntry.equals(id) && entries.contains(id))) {
			ClientPlayNetworking.send(new DiaryEntries.SeenEntry(id));
		}
	}

	@Override
	public void removed() {
		resetReading();
		super.removed();
	}

	private void refreshFate() {
		var column = layout.column(0);
		int rows = !layout.spread() ? Integer.MAX_VALUE : inkCapacity(column.height());
		int rightRows = layout.spread() ? inkCapacity(layout.column(1).height()) : rows;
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
		return fateSheets.get(navigation.fatePart()).height();
	}

	/** Overview, then one independent quest chain per chapter. */
	private void buildFate(List<Sheet> result) {
		String prefix = "diary.tears-of-ink.fate.";
		List<Row<FormattedCharSequence>> rows = new ArrayList<>();
		if (fateMask < 0) {
			fateBlock(rows, 0, sectionTitle(DiarySection.FATE).copy().withStyle(style -> style.withColor(TITLE)),
					Component.translatable(prefix + "sync"));
			appendSheets(result, rows);
			return;
		}
		fateBlock(rows, 0, sectionTitle(DiarySection.FATE).copy().withStyle(style -> style.withColor(TITLE)),
				Component.translatable(prefix + "overview"));
		for (var track : FateProgress.Track.values()) {
			var active = FateProgress.active(track, fateMask, builtVow);
			var detail = active != null ? DiaryRecipeLinks.decorate(Component.translatable(
					prefix + active.textId(builtVow) + ".title")) : fateTrackStatus(prefix, track);
			fateBlock(rows, 4, Component.translatable(prefix + "track." + track.id)
					.withStyle(style -> style.withColor(TITLE).withBold(true)), detail);
		}
		fateBlock(rows, 4, Component.translatable(prefix + "hud_toggle",
				Component.translatable(prefix + (builtHud ? "hud_on" : "hud_off")),
				FateHud.keyLabel()).withStyle(style -> style.withColor(FADED)));
		appendSheets(result, rows);
		for (var track : FateProgress.Track.values()) buildTrack(result, prefix, track);
	}

	private Component fateTrackStatus(String prefix, FateProgress.Track track) {
		boolean finished = track.goalsFor(builtVow).stream()
				.allMatch(goal -> goal.done(fateMask) || FateProgress.skipped(goal, fateMask));
		return Component.translatable(prefix + (finished ? "track_done" : "track_wait"))
				.withStyle(style -> style.withColor(FADED));
	}

	private void buildTrack(List<Sheet> result, String prefix, FateProgress.Track track) {
		var goals = track.goalsFor(builtVow);
		var active = FateProgress.active(track, fateMask, builtVow);
		var title = Component.translatable(prefix + "track." + track.id).withStyle(style -> style.withColor(TITLE));
		long done = goals.stream().filter(goal -> goal.done(fateMask)).count();
		long skipped = goals.stream().filter(goal -> FateProgress.skipped(goal, fateMask)).count();
		var summary = Component.translatable(prefix + "summary", done, goals.size() - skipped);
		List<Row<FormattedCharSequence>> rows = new ArrayList<>();
		if (active != null) {
			fateBlock(rows, 0, title, summary,
					Component.translatable(prefix + "next").withStyle(style -> style.withColor(TITLE)),
					DiaryRecipeLinks.decorate(Component.translatable(prefix + active.textId(builtVow) + ".title")
							.withStyle(ChatFormatting.BOLD)),
					DiaryRecipeLinks.decorate(Component.translatable(prefix + active.textId(builtVow) + ".hint")));
		} else {
			fateBlock(rows, 0, title, summary, fateTrackStatus(prefix, track));
		}
		List<Component> checklist = new ArrayList<>();
		for (var goal : goals) {
			boolean complete = goal.done(fateMask);
			boolean skippedGoal = FateProgress.skipped(goal, fateMask);
			String state = complete ? "done" : skippedGoal ? "skipped" : goal == active ? "active"
					: FateProgress.optional(goal) ? "optional" : "pending";
			checklist.add(Component.translatable(prefix + "state." + state).append(" ")
					.append(DiaryRecipeLinks.decorate(Component.translatable(prefix + goal.textId(builtVow) + ".title")))
					.withStyle(style -> style.withColor(complete || skippedGoal ? FADED : goal == active ? TITLE : TEXT)
							.withStrikethrough(complete).withBold(goal == active)));
		}
		if (track == FateProgress.Track.CRAFT) {
			checklist.add(Component.translatable(prefix + "side_hint").withStyle(style -> style.withColor(FADED)));
		}
		fateBlock(rows, 5, checklist.toArray(Component[]::new));
		appendSheets(result, rows);
	}

	private void fateBlock(List<Row<FormattedCharSequence>> rows, int gap, Component... components) {
		String id = Integer.toString(rows.size());
		for (Component component : components) {
			var lines = font.split(component, fateWidth);
			for (int i = 0; i < lines.size(); i++) {
				rows.add(new Row<>(new Anchor(id, rows.size()), 0, lines.get(i), DiaryReader.BODY_STEP, gap,
						false, i == lines.size() - 1, true, i < lines.size() - 1));
				gap = 0;
			}
		}
	}

	private void appendSheets(List<Sheet> result, List<Row<FormattedCharSequence>> rows) {
		boolean left = result.size() % 2 == 0;
		for (var page : pages(rows, left ? fateRows : fateRightRows, left ? fateRightRows : fateRows)) {
			var slice = List.copyOf(rows.subList(page.from(), page.to()));
			int height = slice.stream().mapToInt(row -> row.height() + row.gap()).sum() - (slice.isEmpty() ? 0 : slice.getFirst().gap());
			result.add(new Sheet(slice, height));
		}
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
		boolean prestige = section == DiarySection.COLLECTION;
		Component switchLabel = prestige ? Component.translatable("diary.tears-of-ink.prestige.menu")
				: next == null ? null : sectionTitle(next);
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
			addRenderableWidget(new LabelButton(index.switchSection(), switchLabel, () -> {
				if (prestige) minecraft.setScreen(new DiaryPrestigeScreen(this, entries));
				else selectSection(next);
			}));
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

	private int inkCapacity(int height) {
		return height + Math.max(0, DiaryReader.BODY_STEP - (int) Math.ceil(font.lineHeight * DiaryReader.TEXT_SCALE));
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
		boolean mayCount = content.hasTranslatedBody() && minecraft.isWindowActive() && minecraft.getOverlay() == null;
		if (!mayCount) familiarity.resetView();
		boolean eligible = false;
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
				var panel = reader.panels().get(row.start());
				if (panel != null) {
					drawPanel(g, col, y, row.height(), panel);
					for (var run : panel.runs()) {
						int x = col.left() + run.x(), top = y + run.y();
						drawText(g, font, run.glyphs(), x, top, run.color());
						if (recipe == null && col.contains(mx, my)) recipe = hitText(run.glyphs(), x, top, mx, my);
						if (mayCount && !eligible && panel.tone() != DiaryReader.Tone.TABLE_HEADER) {
							eligible = readable(run.glyphs(), col, run.x(), top);
						}
					}
					if (mayCount && content.titleOnly() && panel.height() > 0) {
						eligible |= DiaryFamiliarity.fullyVisible(y, panel.height(), col.top(), col.bottom(),
								panel.width(), col.width());
					}
				} else if (row.text() == null) {
					g.hLine(col.left() + col.width() / 4, col.right() - col.width() / 4, y + 5, 0xFFAA8163);
				} else {
					drawText(g, font, row.text(), col.left(), y, row.heading() ? TITLE : TEXT);
					if (recipe == null && col.contains(mx, my)) {
						recipe = hitText(row.text(), col.left(), y, mx, my);
					}
				}
				boolean legacyTitle = content.titleOnly() && !content.structured()
						&& DiaryContent.TITLE_ID.equals(row.start().block());
				if (mayCount && !eligible && row.text() != null && (!row.heading() || legacyTitle)) {
					eligible = readable(row.text(), col, 0, y);
				}
			}
			g.disableScissor();
			if (layout.scroll()) drawScrollbar(g, col, readerScroll, reader.height());
		}
		visibleEntry = eligible ? content.id() : null;
		return recipe;
	}

	private boolean readable(FormattedCharSequence text, DiaryLayout.Bounds col, int inset, int y) {
		return DiaryFamiliarity.fullyVisible(y, font.lineHeight * DiaryReader.TEXT_SCALE, col.top(),
				col.bottom(), font.width(text) * DiaryReader.TEXT_SCALE, col.width() - inset)
				&& !text.accept((offset, style, codePoint) -> Character.isWhitespace(codePoint));
	}

	private static void drawPanel(GuiGraphics g, DiaryLayout.Bounds col, int y, int height, DiaryReader.Panel panel) {
		switch (panel.tone()) {
			case QUOTE -> g.fill(col.left() + 1, y, col.left() + 2, y + height, 0xFFA78365);
			case INFO -> {
				g.fill(col.left(), y, col.right(), y + height, 0x20A77855);
				g.fill(col.left(), y, col.left() + 1, y + height, 0xFF986551);
			}
			case TABLE_HEADER -> g.fill(col.left(), y, col.right(), y + height, 0x42A77855);
			case TABLE_ROW -> g.fill(col.left(), y, col.right(), y + height, 0x1AA77855);
			case NONE -> {}
		}
		int x = col.left() + (col.width() - panel.width()) / 2;
		if (panel.art() != null) blitArt(g, panel.art(), x, y, panel.width(), panel.height());
		if (panel.grid() != null) {
			var grid = panel.grid();
			int tile = panel.height() / grid.rows().size();
			for (int z = 0; z < grid.rows().size(); z++) {
				String cells = grid.rows().get(z);
				for (int column = 0; column < cells.length(); column++) {
					var entry = grid.palette().get(cells.charAt(column));
					int left = x + column * tile, top = y + z * tile;
					int size = tile > 3 ? tile - 1 : tile;
					g.fill(left, top, left + size, top + size, entry == null ? 0x2399795E : entry.color());
					if (entry != null && entry.sprite() != null) blitArt(g, entry.sprite(), left, top, size, size);
				}
			}
		}
	}

	private static void blitArt(GuiGraphics g, DiaryContent.Art art, int x, int y, int width, int height) {
		g.blit(art.resource(), x, y, width, height, 0, 0, art.width(), art.height(), art.width(), art.height());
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
		for (int i = 0; i < sheet.rows().size(); i++) {
			var row = sheet.rows().get(i);
			if (i > 0) y += row.gap();
			if (y >= col.bottom()) break;
			drawText(g, font, row.text(), col.left(), y, TEXT);
			if (recipe == null && col.contains(mx, my)) recipe = hitText(row.text(), col.left(), y, mx, my);
			y += row.height();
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
		if (font.width(label) * FOOTER_SCALE > textWidth) label = Component.literal((page + 1) + "/" + total);
		if (font.width(label) * FOOTER_SCALE > textWidth) label = Component.literal(Integer.toString(page + 1));
		g.pose().pushPose();
		g.pose().translate((footer.left() + footer.right() - font.width(label) * FOOTER_SCALE) / 2,
				footer.top() + 2, 0);
		g.pose().scale(FOOTER_SCALE, FOOTER_SCALE, 1);
		g.drawString(font, label, 0, 0, NUMBER, false);
		g.pose().popPose();
		for (int direction : new int[]{-1, 1}) {
			if (!canTurn(direction)) continue;
			var b = arrowBounds(direction);
			String name = direction < 0 ? "diary_prev" : "diary_next";
			boolean hover = b.contains(mx, my);
			g.blit(TearsOfInk.id("textures/gui/" + name + (hover ? "_hover" : "") + ".png"),
					b.left() + (b.width() - AW / 2) / 2, b.top() + 1,
					AW / 2, AH / 2, 0f, 0f, AW, AH, AW, AH);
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
		visibleEntry = null;
		familiarity.resetView();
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
