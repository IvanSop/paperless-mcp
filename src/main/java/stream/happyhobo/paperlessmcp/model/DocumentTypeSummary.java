package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiDocumentType;

public record DocumentTypeSummary(
		Integer id,
		String name,
		String slug,
		Integer documentCount) {

	public static DocumentTypeSummary from(ApiDocumentType documentType) {
		return new DocumentTypeSummary(
				documentType.id(),
				documentType.name(),
				documentType.slug(),
				documentType.documentCount());
	}

}
