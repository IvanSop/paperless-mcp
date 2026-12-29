package stream.happyhobo.paperlessmcp.tools;

import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import stream.happyhobo.paperlessmcp.api.ApiDocument;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.DocumentSummary;

/**
 * Updates document metadata. Never deletes a document or its tags.
 */
@Component
public class UpdateTools {

	private static final long MAX_ARCHIVE_SERIAL_NUMBER = 4_294_967_295L;

	private final PaperlessClient client;

	private final String publicUrl;

	public UpdateTools(PaperlessClient client, PaperlessProperties properties) {
		this.client = client;
		this.publicUrl = properties.publicUrl();
	}

	@McpTool(
			name = "pl_update_document",
			title = "Update Paperless document metadata",
			description = "Update metadata of an existing document via PATCH /api/documents/{id}/. Supports "
					+ "title, created date (YYYY-MM-DD), correspondent, document type, storage path and archive "
					+ "serial number, plus explicit clear flags for nullable fields. Tags are handled by "
					+ "pl_tag_document. Never deletes anything. Returns the updated document summary.",
			annotations = @McpTool.McpAnnotations(
					title = "Update Paperless document metadata",
					readOnlyHint = false,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public DocumentSummary updateDocument(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId,
			@McpToolParam(description = "New document title (max 128 chars).", required = false) String title,
			@McpToolParam(description = "New document creation date (YYYY-MM-DD), e.g. '2024-05-01'.", required = false)
					String created,
			@McpToolParam(description = "New correspondent id (see pl_list_correspondents).", required = false)
					Integer correspondentId,
			@McpToolParam(description = "New document type id (see pl_list_document_types).", required = false)
					Integer documentTypeId,
			@McpToolParam(description = "New storage path id.", required = false) Integer storagePathId,
			@McpToolParam(description = "New archive serial number (zero or greater).", required = false)
					Long archiveSerialNumber,
			@McpToolParam(description = "Remove the correspondent assignment (sets it to null). Cannot be combined with correspondentId.", required = false)
					Boolean clearCorrespondent,
			@McpToolParam(description = "Remove the document type assignment (sets it to null). Cannot be combined with documentTypeId.", required = false)
					Boolean clearDocumentType,
			@McpToolParam(description = "Remove the storage path assignment (sets it to null). Cannot be combined with storagePathId.", required = false)
					Boolean clearStoragePath,
			@McpToolParam(description = "Remove the archive serial number (sets it to null). Cannot be combined with archiveSerialNumber.", required = false)
					Boolean clearArchiveSerialNumber) {
		int id = Validation.requirePositiveId(documentId, "documentId");
		Map<String, Object> body = new LinkedHashMap<>();

		String newTitle = Validation.trimToNull(title);
		if (newTitle != null) {
			if (newTitle.length() > 128) {
				throw new IllegalArgumentException("title must be at most 128 characters");
			}
			body.put("title", newTitle);
		}
		String newCreated = Validation.trimToNull(created);
		if (newCreated != null) {
			try {
				body.put("created", java.time.LocalDate.parse(newCreated).toString());
			}
			catch (DateTimeParseException ex) {
				throw new IllegalArgumentException("created must be an ISO date (YYYY-MM-DD)");
			}
		}
		if (correspondentId != null) {
			if (Boolean.TRUE.equals(clearCorrespondent)) {
				throw new IllegalArgumentException("Pass either correspondentId or clearCorrespondent, not both");
			}
			body.put("correspondent", Validation.requirePositiveId(correspondentId, "correspondentId"));
		}
		else if (Boolean.TRUE.equals(clearCorrespondent)) {
			body.put("correspondent", null);
		}
		if (documentTypeId != null) {
			if (Boolean.TRUE.equals(clearDocumentType)) {
				throw new IllegalArgumentException("Pass either documentTypeId or clearDocumentType, not both");
			}
			body.put("document_type", Validation.requirePositiveId(documentTypeId, "documentTypeId"));
		}
		else if (Boolean.TRUE.equals(clearDocumentType)) {
			body.put("document_type", null);
		}
		if (storagePathId != null) {
			if (Boolean.TRUE.equals(clearStoragePath)) {
				throw new IllegalArgumentException("Pass either storagePathId or clearStoragePath, not both");
			}
			body.put("storage_path", Validation.requirePositiveId(storagePathId, "storagePathId"));
		}
		else if (Boolean.TRUE.equals(clearStoragePath)) {
			body.put("storage_path", null);
		}
		if (archiveSerialNumber != null) {
			if (Boolean.TRUE.equals(clearArchiveSerialNumber)) {
				throw new IllegalArgumentException(
						"Pass either archiveSerialNumber or clearArchiveSerialNumber, not both");
			}
			if (archiveSerialNumber < 0 || archiveSerialNumber > MAX_ARCHIVE_SERIAL_NUMBER) {
				throw new IllegalArgumentException(
						"archiveSerialNumber must be between 0 and " + MAX_ARCHIVE_SERIAL_NUMBER);
			}
			body.put("archive_serial_number", archiveSerialNumber);
		}
		else if (Boolean.TRUE.equals(clearArchiveSerialNumber)) {
			body.put("archive_serial_number", null);
		}

		if (body.isEmpty()) {
			throw new IllegalArgumentException("Provide at least one field to update");
		}
		ApiDocument updated = this.client.patch("/api/documents/{id}/", Map.of(), body, ApiDocument.class, id);
		return DocumentSummary.from(updated, this.publicUrl);
	}

}
