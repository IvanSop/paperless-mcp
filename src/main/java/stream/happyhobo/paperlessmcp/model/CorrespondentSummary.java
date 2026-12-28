package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiCorrespondent;

public record CorrespondentSummary(
		Integer id,
		String name,
		String slug,
		Integer documentCount,
		String lastCorrespondence) {

	public static CorrespondentSummary from(ApiCorrespondent correspondent) {
		return new CorrespondentSummary(
				correspondent.id(),
				correspondent.name(),
				correspondent.slug(),
				correspondent.documentCount(),
				correspondent.lastCorrespondence());
	}

}
