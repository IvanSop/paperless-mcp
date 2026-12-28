package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiDuplicateDocument;

public record DuplicateDocument(Integer id, String title, String deletedAt) {

	public static DuplicateDocument from(ApiDuplicateDocument duplicate) {
		return new DuplicateDocument(duplicate.id(), duplicate.title(), duplicate.deletedAt());
	}

}
