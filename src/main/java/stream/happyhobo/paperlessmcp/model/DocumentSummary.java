package stream.happyhobo.paperlessmcp.model;

import java.util.List;

import stream.happyhobo.paperlessmcp.api.ApiDocument;

public record DocumentSummary(
		Long id,
		String url,
		String title,
		String created,
		String added,
		String modified,
		Integer correspondentId,
		Integer documentTypeId,
		Integer storagePathId,
		List<Integer> tagIds,
		Long archiveSerialNumber,
		String originalFileName,
		Integer pageCount,
		String mimeType,
		SearchHit searchHit) {

	public static DocumentSummary from(ApiDocument document, String publicUrl) {
		return new DocumentSummary(
				document.id(),
				PublicUrls.document(publicUrl, document.id()),
				document.title(),
				document.created(),
				document.added(),
				document.modified(),
				document.correspondent(),
				document.documentType(),
				document.storagePath(),
				nullSafe(document.tags()),
				document.archiveSerialNumber(),
				document.originalFileName(),
				document.pageCount(),
				document.mimeType(),
				SearchHit.from(document.searchHit()));
	}

	static List<Integer> nullSafe(List<Integer> values) {
		return (values == null) ? List.of() : values;
	}

}
