package com.tarkrakov.tearsofink.client.prologue;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.client.hud.FateHud;
import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import com.tarkrakov.tearsofink.prologue.FateProgress;
import com.tarkrakov.tearsofink.sound.ModSounds;
import com.tarkrakov.tearsofink.vow.Vow;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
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

import static com.tarkrakov.tearsofink.client.prologue.DiaryLayout.BOOK;
import static com.tarkrakov.tearsofink.client.prologue.DiaryNavigation.Mode.*;
import static org.lwjgl.glfw.GLFW.*;

/** Historian's Diary with an index, a single-entry reader, and the personal Fate overview. */
public class DiaryScreen extends Screen {
	private static final ResourceLocation PAGE = TearsOfInk.id("textures/gui/diary_base.png");
	private static final ResourceLocation FEATHER = TearsOfInk.id("textures/gui/diary_feather.png");
	private static final ResourceLocation TABS = TearsOfInk.id("textures/gui/diary_tabs.png");
	private static final ResourceLocation FATE_TAB = TearsOfInk.id("textures/gui/diary_fate_tab.png");
	private static final int TAB_W = 24, TAB_H = 24, TAB_X = -18, TAB_ACTIVE_X = -22;
	private static final int TAB_TOP = 22, TAB_STEP = 30;

	// Keep the original paper column and pagination so existing entry#part keys still match.
	private static final int TEXT_X = 64, TEXT_W = 130;
	private static final int TITLE_Y = 23, UNTITLED_Y = 27, TITLE_LINE = 12, AFTER_TITLE = 8;
	private static final int LINE = 11, LAST_TEXT_BOTTOM = 220, FONT_H = 9;
	private static final int AW = 18, AH = 12, PREV_X = 65, NEXT_X = 174, ARROW_Y = 225, NUMBER_Y = 227;
	private static final int TEXT = 0x2A1E2C, TITLE = 0x5A1018, FADED = 0x6E5E62, NUMBER = 0x5A4A40;
	private static final int PAGE_WINDOW = 5, PAGE_CELL = 14, ELLIPSIS_CELL = 8;
	private static final int NAV_LEFT = PREV_X + AW, NAV_RIGHT = NEXT_X;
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
	private record PageButton(int x, int width, int target, String label, boolean ellipsis, int from, int to) {}

	private final DiaryNavigation navigation;
	private final long openedAt = System.nanoTime();
	private final Map<String, List<Sheet>> entrySheets = new HashMap<>();
	private List<Sheet> fateSheets = List.of();
	private List<Sheet> sheets = List.of();
	private List<String> builtFrom;
	private Language builtLanguage;
	private DiaryCatalog catalog;
	private int builtReadRevision = -1;
	private Set<String> fresh = Set.of();
	private int builtFate = Integer.MIN_VALUE;
	private Vow builtVow;
	private boolean builtHud;
	private String readingKey;
	private int readingTicks;

	private DiaryLayout layout;
	private boolean controlsDirty;
	private DiaryIndexList indexList;
	private EditBox search;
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
		layout = DiaryLayout.fit(width, height);
		controlsDirty = true;
		refresh();
	}

	private void refresh() {
		Language language = Language.getInstance();
		boolean languageChanged = language != builtLanguage;
		if (languageChanged) {
			builtLanguage = language;
			entrySheets.clear();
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
				resetReading();
				controlsDirty = true;
			}
		}
		boolean freshnessChanged = catalogChanged || builtReadRevision != readRevision;
		if (freshnessChanged) {
			builtReadRevision = readRevision;
			Set<String> unread = new HashSet<>();
			if (readReady) {
				for (DiarySection section : DiarySection.values()) {
					for (var entry : catalog.entries(section)) {
						String id = entry.id();
						if (DiaryCatalog.isNew(true, part -> !unreadPart(id, part), () -> entrySheets(id).size())) {
							unread.add(id);
						}
					}
				}
			}
			fresh = unread;
		}
		List<Sheet> current = switch (navigation.mode()) {
			case INDEX -> List.of();
			case ENTRY -> entrySheets(navigation.entry());
			case FATE -> fateSheets();
		};
		if (sheets != current) {
			sheets = current;
			navigation.setPart(navigation.part(), sheets.size());
		}
		if (controlsDirty) rebuildControls();
		else if (freshnessChanged) {
			if (indexList != null) updateIndexList();
			if (catalogChanged) updateTabTooltips();
		}
	}

	private boolean unreadPart(String id, int part) {
		return readReady && !readPages.contains(DiaryEntries.readKey(id, part));
	}

	@Override
	public void tick() {
		super.tick();
		refresh();
		if (navigation.mode() != ENTRY || !unreadPart(navigation.entry(), navigation.part())) {
			resetReading();
			return;
		}
		String id = navigation.entry();
		int part = navigation.part();
		String key = DiaryEntries.readKey(id, part);
		if (!key.equals(readingKey)) {
			readingKey = key;
			readingTicks = 0;
		}
		if (++readingTicks >= READ_TICKS && part < 64 && ClientPlayNetworking.canSend(DiaryEntries.ReadPage.TYPE)) {
			ClientPlayNetworking.send(new DiaryEntries.ReadPage(id, part));
			readPages.add(key);
			readRevision++;
		}
	}

	private static int textStart(int headingLines) {
		return headingLines == 0 ? UNTITLED_Y : TITLE_Y + headingLines * TITLE_LINE + AFTER_TITLE;
	}

	private static int rows(int headingLines) {
		return Math.max(1, (LAST_TEXT_BOTTOM - FONT_H - textStart(headingLines)) / LINE + 1);
	}

	/** Avoid a continuation leaf containing only one or two wrapped lines. */
	private static int pageRows(int capacity, int remaining) {
		int count = Math.min(capacity, remaining);
		int tail = remaining - count;
		if (tail > 0 && tail <= 2 && count >= 7) count -= 4 - tail;
		return count;
	}

	private List<Sheet> entrySheets(String id) {
		return entrySheets.computeIfAbsent(id, entry -> {
			var heading = font.split(DiaryRecipeLinks.decorate(Component.translatable(DiaryCatalog.titleKey(entry))), TEXT_W);
			String key = entry.equals(DiaryEntries.COLLECTION_INVITATION) ? "letter.tears-of-ink.invitation"
					: DiaryCatalog.textKey(entry);
			var body = font.split(DiaryRecipeLinks.decorate(Component.translatableWithFallback(key, "")), TEXT_W);
			List<Sheet> result = new ArrayList<>();
			appendSheets(result, heading, body);
			return List.copyOf(result);
		});
	}

	private List<Sheet> fateSheets() {
		if (builtFate != fateMask || builtVow != Vow.CLIENT || builtHud != FateHud.enabled()) {
			builtFate = fateMask;
			builtVow = Vow.CLIENT;
			builtHud = FateHud.enabled();
			List<Sheet> result = new ArrayList<>();
			buildFate(result);
			fateSheets = List.copyOf(result);
		}
		return fateSheets;
	}

	/** Overview, then one independent quest chain per chapter. No fictional future goals. */
	private void buildFate(List<Sheet> result) {
		String prefix = "diary.tears-of-ink.fate.";
		var heading = font.split(sectionTitle(DiarySection.FATE), TEXT_W);
		List<FormattedCharSequence> body = new ArrayList<>();
		if (fateMask < 0) {
			body.addAll(font.split(Component.translatable(prefix + "sync"), TEXT_W));
			result.add(new Sheet(heading, List.copyOf(body)));
			return;
		}
		body.addAll(font.split(Component.translatable(prefix + "overview"), TEXT_W));
		for (var track : FateProgress.Track.values()) {
			body.add(FormattedCharSequence.EMPTY);
			body.addAll(font.split(Component.translatable(prefix + "track." + track.id)
					.withStyle(style -> style.withColor(TITLE).withBold(true)), TEXT_W));
			var active = FateProgress.active(track, fateMask, builtVow);
			if (active != null) body.addAll(font.split(DiaryRecipeLinks.decorate(Component.translatable(
					prefix + active.textId(builtVow) + ".title")), TEXT_W));
			else body.addAll(font.split(Component.translatable(prefix + (trackFinished(track) ? "track_done" : "track_wait"))
					.withStyle(style -> style.withColor(FADED)), TEXT_W));
		}
		body.add(FormattedCharSequence.EMPTY);
		body.addAll(font.split(Component.translatable(prefix + "hud_toggle",
				Component.translatable(prefix + (builtHud ? "hud_on" : "hud_off")),
				FateHud.keyLabel()).withStyle(style -> style.withColor(FADED)), TEXT_W));
		appendSheets(result, heading, body);
		for (var track : FateProgress.Track.values()) buildTrack(result, prefix, track);
	}

	private boolean trackFinished(FateProgress.Track track) {
		return track.goalsFor(builtVow).stream().allMatch(goal -> goal.done(fateMask) || FateProgress.skipped(goal, fateMask));
	}

	private void buildTrack(List<Sheet> result, String prefix, FateProgress.Track track) {
		var heading = font.split(Component.translatable(prefix + "track." + track.id), TEXT_W);
		var active = FateProgress.active(track, fateMask, builtVow);
		List<FormattedCharSequence> body = new ArrayList<>();
		long done = track.goalsFor(builtVow).stream().filter(goal -> goal.done(fateMask)).count();
		long skipped = track.goalsFor(builtVow).stream().filter(goal -> FateProgress.skipped(goal, fateMask)).count();
		body.addAll(font.split(Component.translatable(prefix + "summary", done, track.goalsFor(builtVow).size() - skipped), TEXT_W));
		if (active != null) {
			body.add(FormattedCharSequence.EMPTY);
			body.addAll(font.split(Component.translatable(prefix + "next").withStyle(style -> style.withColor(TITLE)), TEXT_W));
			body.addAll(font.split(DiaryRecipeLinks.decorate(Component.translatable(prefix + active.textId(builtVow) + ".title")
					.withStyle(ChatFormatting.BOLD)), TEXT_W));
			body.addAll(font.split(DiaryRecipeLinks.decorate(Component.translatable(prefix + active.textId(builtVow) + ".hint")), TEXT_W));
		} else {
			body.addAll(font.split(Component.translatable(prefix + (trackFinished(track) ? "track_done" : "track_wait")), TEXT_W));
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
			body.addAll(font.split(label, TEXT_W));
		}
		if (track == FateProgress.Track.CRAFT) {
			body.add(FormattedCharSequence.EMPTY);
			body.addAll(font.split(Component.translatable(prefix + "side_hint").withStyle(style -> style.withColor(FADED)), TEXT_W));
		}
		appendSheets(result, heading, body);
	}

	private static void appendSheets(List<Sheet> result, List<FormattedCharSequence> heading, List<FormattedCharSequence> body) {
		int offset = 0;
		do {
			var title = offset == 0 ? heading : List.<FormattedCharSequence>of();
			int end = offset + pageRows(rows(title.size()), body.size() - offset);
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
			var bounds = layout.bounds(TEXT_X, 11, TEXT_X + TEXT_W, TITLE_Y);
			int buttonHeight = Math.max(font.lineHeight + 1, bounds.height());
			addRenderableWidget(new LabelButton(bounds.atY(bounds.bottom() - buttonHeight, buttonHeight),
					indexText("contents"), this::backToIndex));
		}
		DiarySection active = activeTab();
		for (int slot = 0; slot < DiarySection.TABS.size(); slot++) {
			DiarySection tab = DiarySection.TABS.get(slot);
			int x = tab == active ? TAB_ACTIVE_X : TAB_X;
			int y = TAB_TOP + slot * TAB_STEP;
			var button = addRenderableWidget(new TabButton(tab, x, y, tab == active));
			if (tab == focusTab) setFocused(button);
		}
		updateTabTooltips();
	}

	private void buildIndexControls() {
		DiarySection section = navigation.indexSection();
		var position = navigation.index();
		var paper = layout.bounds(TEXT_X, TITLE_Y, TEXT_X + TEXT_W, ARROW_Y + AH);
		int lineHeight = font.lineHeight + 2;
		indexHeading = font.split(sectionTitle(section), Math.max(1, paper.width()));
		headingY = paper.top();
		indexFooter = font.split(indexText("undiscovered"), Math.max(1, paper.width()));
		Component filterLabel = filterLabel();
		DiarySection next = switch (section) {
			case CHRONICLES -> DiarySection.LEGENDS;
			case LEGENDS -> DiarySection.CHRONICLES;
			default -> null;
		};
		Component switchLabel = next == null ? null : sectionTitle(next);
		int filterHeight = Math.max(controlHeight(filterLabel(false), paper.width()), controlHeight(filterLabel(true), paper.width()));
		int switchHeight = switchLabel == null ? 0 : controlHeight(switchLabel, paper.width());
		var index = DiaryLayout.index(paper, indexHeading.size() * lineHeight, filterHeight, switchHeight,
				indexFooter.size() * lineHeight, lineHeight);
		footerY = index.footerY();
		if (footerY == paper.bottom()) indexFooter = List.of();

		var input = index.search();
		var searchHint = indexText("search");
		search = addRenderableWidget(new EditBox(font, input.left(), input.top(), input.width(), input.height(), searchHint));
		if (font.width(searchHint) <= search.getInnerWidth()) search.setHint(searchHint);
		else {
			search.setHint(indexText("search_short"));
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
		indexList = addRenderableWidget(new DiaryIndexList(font, index.rows(),
				sectionTitle(section), position, this::openEntry));
		updateIndexList();
	}

	private int controlHeight(Component label, int width) {
		return font.split(label, Math.max(1, width - 6)).size() * (font.lineHeight + 1) + 4;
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
		DiarySection section = navigation.indexSection();
		return section == DiarySection.LEGENDS ? DiarySection.CHRONICLES : section;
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
			lines = font.split(label, Math.max(1, getWidth() - 6));
		}

		@Override
		public void onPress() { action.run(); }

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			g.fill(x, y, x + w, y + h, isHoveredOrFocused() ? 0xFFE8C79E : 0xFFD9BB90);
			g.renderOutline(x, y, w, h, isFocused() ? 0xFF682B2A : 0xFFAA8163);
			g.enableScissor(x, y, x + w, y + h);
			int firstY = y + Math.max(0, (h - lines.size() * (font.lineHeight + 1) + 1) / 2);
			drawLabels(g, lines, x, firstY, w, font.lineHeight + 1, TITLE);
			g.disableScissor();
		}
	}

	private final class TabButton extends DiaryButton {
		private final DiarySection section;
		private final int x, y;
		private final boolean activeTab;

		TabButton(DiarySection section, int x, int y, boolean activeTab) {
			super(layout.bounds(x, y, x + TAB_W, y + TAB_H), sectionTitle(section));
			this.section = section;
			this.x = x;
			this.y = y;
			this.activeTab = activeTab;
		}

		void updateTooltip() {
			setTooltip(Tooltip.create(section == DiarySection.FATE
					? Component.translatable("diary.tears-of-ink.fate.tooltip")
					: Component.translatable("diary.tears-of-ink.section.tooltip", getMessage(), catalog.entries(section).size())));
		}

		@Override
		public void onPress() { selectSection(section); }

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			int state = activeTab ? 2 : isHoveredOrFocused() ? 1 : 0;
			pushBook(g);
			if (section == DiarySection.FATE) {
				g.blit(FATE_TAB, x, y, state * TAB_W, 0, TAB_W, TAB_H, 72, 24);
			} else if (section == DiarySection.COLLECTION) {
				g.fill(x, y, x + TAB_W, y + TAB_H, state == 2 ? 0xFF7C655B : state == 1 ? 0xFF998274 : 0xFF594851);
				g.drawString(font, "C", x + 9, y + 8, 0xFFEED9AE, false);
			} else {
				g.blit(TABS, x, y, state * TAB_W, section.atlasRow * TAB_H, TAB_W, TAB_H, 72, 144);
			}
			if (sectionUnread(section)) dot(g, x + TAB_W - 4, y + 3);
			g.pose().popPose();
			if (isFocused()) g.renderOutline(getX(), getY(), getWidth(), getHeight(), 0xFFDCC39B);
		}
	}

	private boolean sectionUnread(DiarySection section) {
		return catalog.entries(section).stream().anyMatch(entry -> fresh.contains(entry.id()))
				|| (section == DiarySection.CHRONICLES && catalog.entries(DiarySection.LEGENDS).stream()
						.anyMatch(entry -> fresh.contains(entry.id())));
	}

	private void pushBook(GuiGraphics g) {
		g.pose().pushPose();
		g.pose().translate(layout.left(), layout.top(), 0);
		g.pose().scale(layout.scale(), layout.scale(), 1f);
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
		pushBook(g);
		g.blit(PAGE, 0, 0, 0, 0, BOOK, BOOK, BOOK, BOOK);
		double seconds = (System.nanoTime() - openedAt) / 1_000_000_000.0;
		PaperMotion.layer(g, FEATHER, 181, 1, 60, 150, 182.5f, 2.5f,
				PaperMotion.sway(seconds, 4.8, 1.25, 0.0, 0.10));
		hoveredRecipe = navigation.mode() == INDEX ? null : drawReader(g, layout.localX(mouseX), layout.localY(mouseY));
		g.pose().popPose();
		if (navigation.mode() == INDEX) {
			drawLabels(g, indexHeading, indexList.getX(), headingY, indexList.getWidth(), font.lineHeight + 2, TITLE);
			drawLabels(g, indexFooter, indexList.getX(), footerY, indexList.getWidth(), font.lineHeight + 2, FADED);
		}
	}

	private void drawLabels(GuiGraphics g, List<FormattedCharSequence> lines, int x, int y, int width, int step, int color) {
		for (var line : lines) {
			g.drawString(font, line, x + (width - font.width(line)) / 2, y, color, false);
			y += step;
		}
	}

	private ResourceLocation drawReader(GuiGraphics g, double mx, double my) {
		int page = navigation.part();
		Sheet sheet = sheets.get(page);
		ResourceLocation recipe = null;
		int y = TITLE_Y;
		for (var line : sheet.heading()) {
			int x = TEXT_X + (TEXT_W - font.width(line)) / 2;
			g.drawString(font, line, x, y, TITLE, false);
			if (recipe == null) recipe = DiaryRecipeLinks.hit(font, line, x, y, mx, my);
			y += TITLE_LINE;
		}
		y = textStart(sheet.heading().size());
		for (var line : sheet.lines()) {
			g.drawString(font, line, TEXT_X, y, TEXT, false);
			if (recipe == null) recipe = DiaryRecipeLinks.hit(font, line, TEXT_X, y, mx, my);
			y += LINE;
		}
		drawNumbers(g, mx, my);
		if (page > 0) arrow(g, "diary_prev", PREV_X, mx, my);
		if (page < sheets.size() - 1) arrow(g, "diary_next", NEXT_X, mx, my);
		return recipe;
	}

	/** Five numbers at most; the ellipses jump between windows of the current entry. */
	private List<PageButton> pageButtons() {
		int total = sheets.size(), start = navigation.part() / PAGE_WINDOW * PAGE_WINDOW;
		int end = Math.min(total, start + PAGE_WINDOW);
		int width = (end - start) * PAGE_CELL + (start > 0 ? ELLIPSIS_CELL : 0) + (end < total ? ELLIPSIS_CELL : 0);
		int x = NAV_LEFT + (NAV_RIGHT - NAV_LEFT - width) / 2;
		List<PageButton> buttons = new ArrayList<>();
		if (start > 0) {
			buttons.add(new PageButton(x, ELLIPSIS_CELL, start - 1, "…", true, 0, start));
			x += ELLIPSIS_CELL;
		}
		for (int i = start; i < end; i++) {
			buttons.add(new PageButton(x, PAGE_CELL, i, Integer.toString(i + 1), false, i, i + 1));
			x += PAGE_CELL;
		}
		if (end < total) buttons.add(new PageButton(x, ELLIPSIS_CELL, end, "…", true, end, total));
		return buttons;
	}

	static void dot(GuiGraphics g, int x, int y) {
		g.fill(x - 2, y - 1, x + 3, y + 2, 0xFF54242A);
		g.fill(x - 1, y - 2, x + 2, y + 3, 0xFF54242A);
		g.fill(x - 1, y - 1, x + 2, y + 2, 0xFFE3A34B);
	}

	private void drawNumbers(GuiGraphics g, double mx, double my) {
		for (PageButton button : pageButtons()) {
			boolean hover = mx >= button.x() && mx < button.x() + button.width() && my >= ARROW_Y && my < ARROW_Y + AH;
			boolean current = !button.ellipsis() && button.target() == navigation.part();
			if (!button.ellipsis()) {
				g.fill(button.x() + 1, ARROW_Y, button.x() + button.width() - 1, ARROW_Y + AH,
						hover ? 0xFFE2C5A1 : 0xFFD1B58D);
				if (current) g.hLine(button.x() + 1, button.x() + button.width() - 2, ARROW_Y + AH - 1, 0xFF681C2A);
			}
			FitText.drawCentered(g, font, Component.literal(button.label()), button.x() + button.width() / 2,
					NUMBER_Y, button.width() - 2, hover || current ? TITLE : NUMBER);
			if (navigation.mode() != ENTRY) continue;
			for (int part = button.from(); part < button.to(); part++) {
				if (unreadPart(navigation.entry(), part)) {
					dot(g, button.x() + button.width() - 2, ARROW_Y - 1);
					break;
				}
			}
		}
	}

	private void arrow(GuiGraphics g, String name, int x, double mx, double my) {
		boolean hover = mx >= x && mx < x + AW && my >= ARROW_Y && my < ARROW_Y + AH;
		g.blit(TearsOfInk.id("textures/gui/" + name + (hover ? "_hover" : "") + ".png"),
				x, ARROW_Y, 0, 0, AW, AH, AW, AH);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		refresh();
		if (super.mouseClicked(mx, my, button)) return true;
		if (button != 0 || navigation.mode() == INDEX) return false;
		double x = layout.localX(mx), y = layout.localY(my);
		if (y < ARROW_Y || y >= ARROW_Y + AH) return false;
		if (x >= PREV_X && x < PREV_X + AW) return goTo(navigation.part() - 1);
		if (x >= NEXT_X && x < NEXT_X + AW) return goTo(navigation.part() + 1);
		for (var pageButton : pageButtons()) {
			if (x >= pageButton.x() && x < pageButton.x() + pageButton.width()) return goTo(pageButton.target());
		}
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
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
			if (key == GLFW_KEY_LEFT) return goTo(navigation.part() - 1);
			if (key == GLFW_KEY_RIGHT) return goTo(navigation.part() + 1);
		}
		return super.keyPressed(key, scan, mods);
	}

	private void resetReading() {
		readingKey = null;
		readingTicks = 0;
	}

	private boolean goTo(int destination) {
		if (destination == navigation.part() || destination < 0 || destination >= sheets.size()) return false;
		navigation.setPart(destination, sheets.size());
		resetReading();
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
