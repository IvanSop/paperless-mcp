package stream.happyhobo.paperlessmcp.model;

import java.util.List;

public record TagDocumentResult(
		DocumentSummary document,
		List<Integer> addedTagIds,
		List<TagSummary> createdTags,
		String message) {

}
