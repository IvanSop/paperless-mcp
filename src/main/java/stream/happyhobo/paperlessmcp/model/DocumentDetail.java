package stream.happyhobo.paperlessmcp.model;

import java.util.List;

import stream.happyhobo.paperlessmcp.api.ApiDocument;
import stream.happyhobo.paperlessmcp.api.ApiNote;

public record DocumentDetail(
		Long id,
		String url,
		String title,
		String content,
		String created,
		String added,
		String modified,
		Integer correspondentId,
		Integer documentTypeId,
		Integer storagePathId,
		List<Integer> tagIds,
		Long archiveSerialNumber,
		String originalFileName,
		String archivedFileName,
		Integer pageCount,
		String mimeType,
		Integer ownerId,
		Boolean userCanChange,
		List<DocumentNote> notes,
		List<CustomFieldValue> customFields,
		List<DuplicateDocument> duplicateDocuments) {

	public static DocumentDetail from(ApiDocument document, String publicUrl) {
		return new DocumentDetail(
				document.id(),
				PublicUrls.document(publicUrl, document.id()),
				document.title(),
				document.content(),
				document.created(),
				document.added(),
				document.modified(),
				document.correspondent(),
				document.documentType(),
				document.storagePath(),
				(document.tags() == null) ? List.of() : document.tags(),
				document.archiveSerialNumber(),
				document.originalFileName(),
				document.archivedFileName(),
				document.pageCount(),
				document.mimeType(),
				document.owner(),
				document.userCanChange(),
				(document.notes() == null) ? List.of()
						: document.notes().stream().map(DocumentNote::from).toList(),
				(document.customFields() == null) ? List.of()
						: document.customFields().stream().map(CustomFieldValue::from).toList(),
				(document.duplicateDocuments() == null) ? List.of()
						: document.duplicateDocuments().stream().map(DuplicateDocument::from).toList());
	}

}
