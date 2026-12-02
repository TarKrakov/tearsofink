package com.tarkrakov.tearsofink.client.prologue;

import com.google.gson.JsonParser;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.prologue.DiaryEntries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

record DiaryContent(String id, DiarySection section, Presentation presentation, Component title,
					List<Block> blocks, boolean hasTranslatedBody, boolean titleOnly) {
	enum Presentation { NARRATIVE, REFERENCE, BESTIARY, DOCUMENT }
	enum Kind { PARAGRAPH, HEADING, DIVIDER }
	record Block(String id, Kind kind, Component text) {}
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
					String key = kind == Kind.DIVIDER ? "" : block.get("key").getAsString();
					if (kind != Kind.DIVIDER && !language.has(key)) {
						throw new IllegalArgumentException("Missing diary translation: " + key);
					}
					blocks.add(new Block(blockId, kind, DiaryRecipeLinks.decorate(Component.translatableWithFallback(key, ""))));
				}
				return create(id, section, presentation, title, blocks, true);
			} catch (IOException | RuntimeException error) {
				TearsOfInk.LOGGER.warn("Could not load diary layout for {}", id, error);
			}
		}

		String key = id.equals(DiaryEntries.COLLECTION_INVITATION)
				? "letter.tears-of-ink.invitation" : DiaryCatalog.textKey(id);
		boolean translated = language.has(key);
		String body = translated ? Component.translatable(key).getString()
				: Component.translatable("diary.tears-of-ink.reader.unavailable").getString();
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
		return create(id, section, presentation, title, blocks, translated);
	}

	private static DiaryContent create(String id, DiarySection section, Presentation presentation,
									   Component title, List<Block> blocks, boolean translated) {
		boolean titleOnly = translated && blocks.stream().noneMatch(block ->
				block.kind() == Kind.PARAGRAPH && !block.text().getString().isBlank());
		return new DiaryContent(id, section, presentation, title, List.copyOf(blocks), translated, titleOnly);
	}
}
