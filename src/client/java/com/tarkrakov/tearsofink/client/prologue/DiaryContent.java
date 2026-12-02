package com.tarkrakov.tearsofink.client.prologue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

record DiaryContent(String id, DiarySection section, Presentation presentation, Component title,
					List<Block> blocks, boolean hasTranslatedBody, boolean titleOnly, boolean structured) {
	enum Presentation { NARRATIVE, REFERENCE, BESTIARY, DOCUMENT }
	enum Kind { PARAGRAPH, HEADING, DIVIDER, QUOTE, INFO, IMAGE, TABLE, SCHEMATIC }
	record Art(ResourceLocation resource, int width, int height) {}
	record Tile(int color, Art sprite) {}
	record Grid(Map<Character, Tile> palette, List<String> rows) {}
	record Block(String id, Kind kind, Component text, Component caption, Art art, Grid grid,
				 List<List<Component>> table) {
		Block(String id, Kind kind, Component text) {
			this(id, kind, text, Component.empty(), null, null, List.of());
		}
	}
	private static final Set<String> WARNED = new HashSet<>();
	static final String TITLE_ID = "@title";

	static DiaryContent load(String id, Language language, ResourceManager resources) {
		DiarySection section = DiarySection.of(id);
		Component title = DiaryRecipeLinks.decorate(Component.translatable(DiaryCatalog.titleKey(id)));
		var resource = ResourceLocation.tryBuild(TearsOfInk.MOD_ID, "diary/" + id + ".json");
		var structured = Optional.ofNullable(resource).flatMap(resources::getResource);
		if (structured.isPresent()) {
			try (var reader = structured.get().openAsReader()) {
				var json = JsonParser.parseReader(reader).getAsJsonObject();
				var presentation = Presentation.valueOf(json.get("presentation").getAsString().toUpperCase(Locale.ROOT));
				List<Block> blocks = new ArrayList<>();
				Set<String> ids = new HashSet<>();
				for (var element : json.getAsJsonArray("blocks")) {
					var block = element.getAsJsonObject();
					String blockId = block.get("id").getAsString();
					if (blockId.isBlank() || blockId.startsWith("@") || !ids.add(blockId)) {
						throw new IllegalArgumentException("Invalid block ID: " + blockId);
					}
					var kind = Kind.valueOf(block.get("kind").getAsString().toUpperCase(Locale.ROOT));
					var parsed = parseBlock(blockId, kind, block, language, resources);
					if (parsed != null) blocks.add(parsed);
				}
				boolean readable = blocks.stream().anyMatch(block -> switch (block.kind()) {
					case PARAGRAPH, INFO, QUOTE -> !block.text().getString().isBlank();
					case IMAGE, SCHEMATIC -> !block.caption().getString().isBlank();
					case TABLE -> true;
					default -> false;
				});
				boolean visual = blocks.stream().anyMatch(block -> block.art() != null || block.grid() != null);
				if (readable || visual) {
					return new DiaryContent(id, section, presentation, title, List.copyOf(blocks),
							language.has(DiaryCatalog.titleKey(id)), !readable && visual, true);
				}
			} catch (IOException | RuntimeException error) {
				warn("layout " + id, error);
			}
		}

		String key = id.equals(DiaryEntries.COLLECTION_INVITATION)
				? "letter.tears-of-ink.invitation" : DiaryCatalog.textKey(id);
		boolean translated = language.has(key);
		String fallback = translated ? language.getOrDefault(key) : "";
		boolean titleOnly = translated && fallback.isBlank() && structured.isEmpty();
		boolean readable = !fallback.isBlank() || titleOnly;
		String body = readable ? fallback : language.getOrDefault("diary.tears-of-ink.reader.unavailable");
		List<Block> blocks = new ArrayList<>();
		for (String paragraph : body.split("\n", -1)) {
			Component text = DiaryRecipeLinks.decorate(Component.literal(paragraph));
			blocks.add(new Block(Integer.toString(blocks.size()), Kind.PARAGRAPH, text));
		}
		var presentation = switch (section) {
			case CHRONICLES, LEGENDS -> Presentation.NARRATIVE;
			case BESTIARY -> Presentation.BESTIARY;
			case COLLECTION -> Presentation.DOCUMENT;
			default -> Presentation.REFERENCE;
		};
		return new DiaryContent(id, section, presentation, title, List.copyOf(blocks), readable, titleOnly, false);
	}

	private static Block parseBlock(String id, Kind kind, JsonObject block, Language language, ResourceManager resources) {
		return switch (kind) {
			case DIVIDER -> new Block(id, kind, Component.empty());
			case PARAGRAPH, HEADING, INFO, QUOTE -> new Block(id, kind, localized(block, "key", language, true),
					localized(block, "source", language, false), null, null, List.of());
			case IMAGE -> {
				try {
					var art = art(block.get("resource").getAsString(), resources);
					if (art == null) yield null;
					yield new Block(id, kind, Component.empty(),
							localized(block, "caption", language, false), art, null, List.of());
				} catch (RuntimeException error) {
					warn("image block " + id + " (" + block.get("resource") + ")", error);
					yield null;
				}
			}
			case SCHEMATIC -> new Block(id, kind, Component.empty(), localized(block, "caption", language, false),
					null, grid(block, resources), List.of());
			case TABLE -> new Block(id, kind, Component.empty(), Component.empty(), null, null, table(block, language));
		};
	}

	private static Component localized(JsonObject object, String field, Language language, boolean required) {
		if (!object.has(field) && !required) return Component.empty();
		return localized(object.get(field).getAsString(), language, field.equals("key") && object.has("paragraph")
				? object.get("paragraph").getAsInt() : null);
	}

	private static Component localized(String key, Language language, Integer paragraph) {
		if (!language.has(key) || language.getOrDefault(key).isBlank()) {
			throw new IllegalArgumentException("Missing diary translation: " + key);
		}
		String value = language.getOrDefault(key);
		if (paragraph != null) {
			String[] paragraphs = value.split("\n", -1);
			if (paragraph < 0 || paragraph >= paragraphs.length) {
				throw new IllegalArgumentException("Invalid paragraph for " + key + ": " + paragraph);
			}
			value = paragraphs[paragraph];
		}
		return DiaryRecipeLinks.decorate(Component.literal(value));
	}

	private static List<List<Component>> table(JsonObject block, Language language) {
		var headers = block.getAsJsonArray("headers");
		var rows = block.getAsJsonArray("rows");
		if (headers.size() < 2 || headers.size() > 5 || rows.isEmpty() || rows.size() > 128) {
			throw new IllegalArgumentException("Invalid diary table dimensions");
		}
		List<List<Component>> table = new ArrayList<>();
		table.add(headers.asList().stream().map(cell -> localized(cell.getAsString(), language, null)).toList());
		for (var row : rows) {
			var cells = row.getAsJsonArray();
			if (cells.size() != headers.size()) throw new IllegalArgumentException("Invalid diary table row width");
			table.add(cells.asList().stream().map(cell -> localized(cell.getAsString(), language, null)).toList());
		}
		return List.copyOf(table);
	}

	private static Grid grid(JsonObject block, ResourceManager resources) {
		var entries = block.getAsJsonObject("palette");
		var lines = block.getAsJsonArray("grid");
		if (entries.size() < 1 || entries.size() > 16 || lines.isEmpty() || lines.size() > 16) {
			throw new IllegalArgumentException("Invalid diary schematic dimensions");
		}
		Map<Character, Tile> palette = new LinkedHashMap<>();
		for (var entry : entries.entrySet()) {
			String symbol = entry.getKey();
			var tile = entry.getValue().getAsJsonObject();
			String color = tile.get("color").getAsString();
			if (!symbol.matches("[A-Z0-9]") || !color.matches("#[0-9a-fA-F]{6}")) {
				throw new IllegalArgumentException("Invalid diary schematic palette");
			}
			palette.put(symbol.charAt(0), new Tile(0xFF000000 | Integer.parseInt(color.substring(1), 16),
					tile.has("sprite") ? art(tile.get("sprite").getAsString(), resources) : null));
		}
		var rows = lines.asList().stream().map(line -> line.getAsString()).toList();
		int width = rows.getFirst().length();
		if (width < 1 || width > 16 || rows.stream().anyMatch(row -> row.length() != width
				|| row.chars().anyMatch(c -> c != '.' && !palette.containsKey((char) c)))
				|| rows.stream().allMatch(row -> row.chars().allMatch(c -> c == '.'))) {
			throw new IllegalArgumentException("Invalid diary schematic grid");
		}
		return new Grid(Map.copyOf(palette), rows);
	}

	private static Art art(String name, ResourceManager resources) {
		try {
			if (!name.matches("[a-z0-9_-]+:textures/(?:[a-z0-9_-]+/)*[a-z0-9_-]+\\.png")) {
				throw new IllegalArgumentException("Expected a local PNG texture ID");
			}
			var id = ResourceLocation.parse(name);
			var resource = resources.getResource(id).orElseThrow(() -> new IOException("PNG is missing"));
			try (var stream = resource.open(); var input = new MemoryCacheImageInputStream(stream)) {
				var png = ImageIO.getImageReadersByFormatName("png").next();
				try {
					png.setInput(input);
					int width = png.getWidth(0), height = png.getHeight(0);
					if (width < 1 || height < 1 || width > 1024 || height > 1024) {
						throw new IOException("PNG dimensions must be in 1..1024");
					}
					var image = png.read(0);
					for (int y = 0; y < height; y++) {
						for (int x = 0; x < width; x++) {
							if ((image.getRGB(x, y) >>> 24) != 0) return new Art(id, width, height);
						}
					}
					throw new IOException("PNG is fully transparent");
				} finally {
					png.dispose();
				}
			}
		} catch (IOException | RuntimeException error) {
			warn("image " + name, error);
			return null;
		}
	}

	private static void warn(String subject, Exception error) {
		if (WARNED.add(subject)) TearsOfInk.LOGGER.warn("Could not load diary {}: {}", subject, error.toString());
	}
}
