package stream.happyhobo.paperlessmcp.model;

import java.util.List;

import stream.happyhobo.paperlessmcp.api.ApiSearchResult;

public record SearchResult(
		Long total,
		List<DocumentSummary> documents,
		List<TagSummary> tags,
		List<CorrespondentSummary> correspondents,
		List<DocumentTypeSummary> documentTypes,
		List<StoragePathSummary> storagePaths,
		String message) {

	public static SearchResult from(ApiSearchResult result, String publicUrl) {
		List<DocumentSummary> documents = (result.documents() == null) ? List.of()
				: result.documents().stream()
					.map(document -> DocumentSummary.from(document, publicUrl))
					.toList();
		List<TagSummary> tags = (result.tags() == null) ? List.of()
				: result.tags().stream().map(TagSummary::from).toList();
		List<CorrespondentSummary> correspondents = (result.correspondents() == null) ? List.of()
				: result.correspondents().stream().map(CorrespondentSummary::from).toList();
		List<DocumentTypeSummary> documentTypes = (result.documentTypes() == null) ? List.of()
				: result.documentTypes().stream().map(DocumentTypeSummary::from).toList();
		List<StoragePathSummary> storagePaths = (result.storagePaths() == null) ? List.of()
				: result.storagePaths().stream().map(StoragePathSummary::from).toList();
		String message = "Global search returned " + documents.size() + " documents, " + tags.size() + " tags, "
				+ correspondents.size() + " correspondents, " + documentTypes.size() + " document types and "
				+ storagePaths.size() + " storage paths. Global search is not paginated; use pl_list_documents "
				+ "for paginated document search.";
		return new SearchResult(result.total(), documents, tags, correspondents, documentTypes, storagePaths,
				message);
	}

}
