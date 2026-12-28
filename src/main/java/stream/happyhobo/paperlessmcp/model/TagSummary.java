package stream.happyhobo.paperlessmcp.model;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import stream.happyhobo.paperlessmcp.api.ApiTag;

public record TagSummary(
		Integer id,
		String name,
		String slug,
		String color,
		Integer parentId,
		List<Integer> childIds,
		Boolean isInboxTag,
		Integer documentCount,
		Integer matchingAlgorithm,
		String match) {

	public static TagSummary from(ApiTag tag) {
		return new TagSummary(
				tag.id(),
				tag.name(),
				tag.slug(),
				tag.color(),
				tag.parent(),
				childIds(tag.children()),
				tag.isInboxTag(),
				tag.documentCount(),
				tag.matchingAlgorithm(),
				tag.match());
	}

	private static List<Integer> childIds(List<Object> children) {
		if (children == null) {
			return List.of();
		}
		return children.stream().map(TagSummary::asId).filter(Objects::nonNull).toList();
	}

	private static Integer asId(Object child) {
		if (child instanceof Number number) {
			return number.intValue();
		}
		if (child instanceof Map<?, ?> map && map.get("id") instanceof Number number) {
			return number.intValue();
		}
		return null;
	}

}
