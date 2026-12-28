package stream.happyhobo.paperlessmcp.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import stream.happyhobo.paperlessmcp.api.ApiTag;
import stream.happyhobo.paperlessmcp.api.ApiTagPage;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;

/**
 * Resolves tag names to ids and optionally creates missing tags.
 */
@Component
public class TagResolver {

	private static final int LOOKUP_PAGE_SIZE = 100;

	private final PaperlessClient client;

	public TagResolver(PaperlessClient client) {
		this.client = client;
	}

	public record Resolved(List<Integer> tagIds, List<ApiTag> createdTags) {
	}

	public Resolved resolve(List<String> tagNames, List<Integer> tagIds, boolean createMissingTags) {
		LinkedHashSet<Integer> ids = new LinkedHashSet<>();
		if (tagIds != null) {
			for (Integer id : tagIds) {
				if (id == null || id < 1) {
					throw new IllegalArgumentException("tagIds must contain positive integers");
				}
				ids.add(id);
			}
		}

		// Keep the first spelling of each name, matched case-insensitively.
		Map<String, String> names = new LinkedHashMap<>();
		if (tagNames != null) {
			for (String raw : tagNames) {
				if (raw == null || raw.isBlank()) {
					continue;
				}
				String name = raw.strip();
				names.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
			}
		}

		List<String> missing = new ArrayList<>();
		for (String name : names.values()) {
			ApiTagPage page = this.client.get("/api/tags/",
					Map.of("name__iexact", name, "page_size", LOOKUP_PAGE_SIZE), ApiTagPage.class);
			List<ApiTag> matches = (page.results() == null) ? List.of() : page.results();
			if (matches.isEmpty()) {
				missing.add(name);
			}
			else if (matches.size() > 1) {
				throw new IllegalArgumentException("Multiple tags match the name '" + name + "' (ids "
						+ matches.stream().map(ApiTag::id).toList() + "); pass tagIds instead");
			}
			else {
				ids.add(matches.get(0).id());
			}
		}

		if (!missing.isEmpty() && !createMissingTags) {
			throw new IllegalArgumentException("Tags not found: " + missing
					+ ". Create them with pl_create_tag or set createMissingTags=true.");
		}

		List<ApiTag> created = new ArrayList<>();
		for (String name : missing) {
			ApiTag tag = this.client.post("/api/tags/", Map.of(), Map.of("name", name), ApiTag.class);
			created.add(tag);
			ids.add(tag.id());
		}

		return new Resolved(List.copyOf(ids), List.copyOf(created));
	}

}
