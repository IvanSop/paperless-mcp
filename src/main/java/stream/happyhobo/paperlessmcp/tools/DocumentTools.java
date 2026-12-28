package stream.happyhobo.paperlessmcp.tools;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.spec.McpSchema.BlobResourceContents;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.EmbeddedResource;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import stream.happyhobo.paperlessmcp.api.ApiDocument;
import stream.happyhobo.paperlessmcp.api.ApiDocumentPage;
import stream.happyhobo.paperlessmcp.api.ApiMetadata;
import stream.happyhobo.paperlessmcp.api.ApiNote;
import stream.happyhobo.paperlessmcp.client.BinaryResponse;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.DocumentDetail;
import stream.happyhobo.paperlessmcp.model.DocumentMetadata;
import stream.happyhobo.paperlessmcp.model.DocumentNote;
import stream.happyhobo.paperlessmcp.model.DocumentSummary;
import stream.happyhobo.paperlessmcp.model.PageInfo;
import stream.happyhobo.paperlessmcp.model.PagedResult;

/**
 * Document listing, search, detail and binary lookups.
 */
@Component
public class DocumentTools {

	private final PaperlessClient client;

	private final String publicUrl;

	public DocumentTools(PaperlessClient client, PaperlessProperties properties) {
		this.client = client;
		this.publicUrl = properties.publicUrl();
	}

	@McpTool(
			name = "pl_list_documents",
			title = "List and search Paperless documents",
			description = "List, filter and search documents in Paperless-ngx via GET /api/documents/. "
					+ "Returns compact document summaries (no OCR content) and pagination metadata. "
					+ "The pagination.message tells whether more pages exist and which page to request next; "
					+ "relay it to the user when results are truncated. Use pl_get_document for full content.",
			annotations = @McpTool.McpAnnotations(
					title = "List and search Paperless documents",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public PagedResult<DocumentSummary> listDocuments(
			@McpToolParam(description = "Simple full-text search across title and content (Paperless 'text' parameter).", required = false)
					String search,
			@McpToolParam(description = "Simple title-only search (Paperless 'title_search' parameter).", required = false)
					String titleSearch,
			@McpToolParam(description = "Advanced Tantivy query string (Paperless 'query' parameter), e.g. 'title:invoice AND correspondent:acme'.", required = false)
					String query,
			@McpToolParam(description = "Filter by tag ids: documents must have all of these tags. Resolve names with pl_list_tags.", required = false)
					List<Integer> tagIdsAll,
			@McpToolParam(description = "Filter by tag ids: documents must have at least one of these tags.", required = false)
					List<Integer> tagIdsAny,
			@McpToolParam(description = "Filter by tag name substring.", required = false)
					String tagNameContains,
			@McpToolParam(description = "Filter by correspondent id (see pl_list_correspondents).", required = false)
					Integer correspondentId,
			@McpToolParam(description = "Filter by correspondent name substring.", required = false)
					String correspondentNameContains,
			@McpToolParam(description = "Filter by document type id (see pl_list_document_types).", required = false)
					Integer documentTypeId,
			@McpToolParam(description = "Filter by document type name substring.", required = false)
					String documentTypeNameContains,
			@McpToolParam(description = "Filter by storage path id.", required = false)
					Integer storagePathId,
			@McpToolParam(description = "Filter by archive serial number (exact).", required = false)
					Long archiveSerialNumber,
			@McpToolParam(description = "Document creation date on or after (YYYY-MM-DD).", required = false)
					String createdFrom,
			@McpToolParam(description = "Document creation date on or before (YYYY-MM-DD).", required = false)
					String createdTo,
			@McpToolParam(description = "Date added to Paperless on or after (YYYY-MM-DD).", required = false)
					String addedFrom,
			@McpToolParam(description = "Date added to Paperless on or before (YYYY-MM-DD).", required = false)
					String addedTo,
			@McpToolParam(description = "Filter inbox documents (is_in_inbox).", required = false)
					Boolean inInbox,
			@McpToolParam(description = "Filter documents that have any tag (true) or no tags (false).", required = false)
					Boolean tagged,
			@McpToolParam(description = "Filter documents that have duplicate documents.", required = false)
					Boolean hasDuplicates,
			@McpToolParam(description = "Sort field, e.g. 'created', '-created', 'added', '-added', 'title', '-title'.", required = false)
					String ordering,
			@McpToolParam(description = "Page number, starting at 1. Default 1.", required = false)
					Integer page,
			@McpToolParam(description = "Results per page (1-100). Default 25. Check pagination.hasNext/nextPage/message for more pages.", required = false)
					Integer pageSize) {
		int requestedPage = Validation.page(page);
		int requestedPageSize = Validation.pageSize(pageSize);
		Map<String, Object> queryParams = new LinkedHashMap<>();
		Validation.putIfNotBlank(queryParams, "text", search);
		Validation.putIfNotBlank(queryParams, "title_search", titleSearch);
		Validation.putIfNotBlank(queryParams, "query", query);
		Validation.putIfNotEmpty(queryParams, "tags__id__all",
				Validation.positiveIds(tagIdsAll, "tagIdsAll"));
		Validation.putIfNotEmpty(queryParams, "tags__id__in",
				Validation.positiveIds(tagIdsAny, "tagIdsAny"));
		Validation.putIfNotBlank(queryParams, "tags__name__icontains", tagNameContains);
		if (correspondentId != null) {
			queryParams.put("correspondent__id", Validation.requirePositiveId(correspondentId, "correspondentId"));
		}
		Validation.putIfNotBlank(queryParams, "correspondent__name__icontains", correspondentNameContains);
		if (documentTypeId != null) {
			queryParams.put("document_type__id", Validation.requirePositiveId(documentTypeId, "documentTypeId"));
		}
		Validation.putIfNotBlank(queryParams, "document_type__name__icontains", documentTypeNameContains);
		if (storagePathId != null) {
			queryParams.put("storage_path__id", Validation.requirePositiveId(storagePathId, "storagePathId"));
		}
		if (archiveSerialNumber != null) {
			if (archiveSerialNumber < 0) {
				throw new IllegalArgumentException("archiveSerialNumber must be zero or greater");
			}
			queryParams.put("archive_serial_number", archiveSerialNumber);
		}
		Validation.putIfNotBlank(queryParams, "created__date__gte",
				Validation.dateParameter(createdFrom, "createdFrom"));
		Validation.putIfNotBlank(queryParams, "created__date__lte",
				Validation.dateParameter(createdTo, "createdTo"));
		Validation.putIfNotBlank(queryParams, "added__date__gte",
				Validation.dateParameter(addedFrom, "addedFrom"));
		Validation.putIfNotBlank(queryParams, "added__date__lte",
				Validation.dateParameter(addedTo, "addedTo"));
		Validation.putIfNotNull(queryParams, "is_in_inbox", inInbox);
		Validation.putIfNotNull(queryParams, "is_tagged", tagged);
		Validation.putIfNotNull(queryParams, "has_duplicates", hasDuplicates);
		Validation.putIfNotBlank(queryParams, "ordering", Validation.ordering(ordering));
		queryParams.put("page", requestedPage);
		queryParams.put("page_size", requestedPageSize);

		ApiDocumentPage response = this.client.get("/api/documents/", queryParams, ApiDocumentPage.class);
		List<DocumentSummary> documents = (response.results() == null) ? List.of()
				: response.results().stream()
					.map(document -> DocumentSummary.from(document, this.publicUrl))
					.toList();
		return PageInfo.toResult(response.count(), response.next(), response.previous(), documents, requestedPage,
				requestedPageSize, "documents");
	}

	@McpTool(
			name = "pl_get_document",
			title = "Get Paperless document",
			description = "Get one document by id from GET /api/documents/{id}/: metadata, tags, notes, custom "
					+ "fields and the full OCR content text. Use this to read what a document says.",
			annotations = @McpTool.McpAnnotations(
					title = "Get Paperless document",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public DocumentDetail getDocument(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId) {
		long id = Validation.requirePositiveId((long) (documentId == null ? 0 : documentId), "documentId");
		ApiDocument document = this.client.get("/api/documents/{id}/", Map.of(), ApiDocument.class, id);
		return DocumentDetail.from(document, this.publicUrl);
	}

	@McpTool(
			name = "pl_get_document_metadata",
			title = "Get Paperless document metadata",
			description = "Get file-level metadata for a document from GET /api/documents/{id}/metadata/: "
					+ "checksums, sizes, MIME type, archive version info, language, barcodes and embedded metadata.",
			annotations = @McpTool.McpAnnotations(
					title = "Get Paperless document metadata",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public DocumentMetadata getDocumentMetadata(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId) {
		long id = Validation.requirePositiveId((long) (documentId == null ? 0 : documentId), "documentId");
		ApiMetadata metadata = this.client.get("/api/documents/{id}/metadata/", Map.of(), ApiMetadata.class, id);
		return DocumentMetadata.from(metadata);
	}

	@McpTool(
			name = "pl_list_document_notes",
			title = "List Paperless document notes",
			description = "List the notes attached to a document via GET /api/documents/{id}/notes/.",
			annotations = @McpTool.McpAnnotations(
					title = "List Paperless document notes",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public List<DocumentNote> listDocumentNotes(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId) {
		long id = Validation.requirePositiveId((long) (documentId == null ? 0 : documentId), "documentId");
		ApiNote[] notes = this.client.get("/api/documents/{id}/notes/", Map.of(), ApiNote[].class, id);
		return (notes == null) ? List.of() : java.util.Arrays.stream(notes).map(DocumentNote::from).toList();
	}

	@McpTool(
			name = "pl_download_document",
			title = "Download Paperless document file",
			description = "Download a document file from GET /api/documents/{id}/download/ and return it as an "
					+ "embedded MCP resource (base64). With original=true returns the originally uploaded file; "
					+ "otherwise returns the archived (processed) version when available.",
			annotations = @McpTool.McpAnnotations(
					title = "Download Paperless document file",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public CallToolResult downloadDocument(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId,
			@McpToolParam(description = "true to download the original uploaded file; false/omitted for the archived version.", required = false)
					Boolean original) {
		long id = Validation.requirePositiveId((long) (documentId == null ? 0 : documentId), "documentId");
		Map<String, Object> query = new LinkedHashMap<>();
		if (Boolean.TRUE.equals(original)) {
			query.put("original", true);
		}
		BinaryResponse response = this.client.getBinary("/api/documents/{id}/download/", query, id);
		String uri = "paperless://documents/" + id + "/download" + (Boolean.TRUE.equals(original) ? "?original=true" : "");
		return binaryResult(response, uri, "Downloaded document " + id);
	}

	@McpTool(
			name = "pl_get_document_preview",
			title = "Get Paperless document preview",
			description = "Get the rendered preview of a document from GET /api/documents/{id}/preview/ as an "
					+ "embedded MCP resource (base64 image/PDF).",
			annotations = @McpTool.McpAnnotations(
					title = "Get Paperless document preview",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public CallToolResult getDocumentPreview(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId) {
		long id = Validation.requirePositiveId((long) (documentId == null ? 0 : documentId), "documentId");
		BinaryResponse response = this.client.getBinary("/api/documents/{id}/preview/", Map.of(), id);
		return binaryResult(response, "paperless://documents/" + id + "/preview",
				"Preview of document " + id);
	}

	@McpTool(
			name = "pl_get_document_thumbnail",
			title = "Get Paperless document thumbnail",
			description = "Get the thumbnail of a document from GET /api/documents/{id}/thumb/ as an embedded "
					+ "MCP resource (base64 image).",
			annotations = @McpTool.McpAnnotations(
					title = "Get Paperless document thumbnail",
					readOnlyHint = true,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public CallToolResult getDocumentThumbnail(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId) {
		long id = Validation.requirePositiveId((long) (documentId == null ? 0 : documentId), "documentId");
		BinaryResponse response = this.client.getBinary("/api/documents/{id}/thumb/", Map.of(), id);
		return binaryResult(response, "paperless://documents/" + id + "/thumb",
				"Thumbnail of document " + id);
	}

	private CallToolResult binaryResult(BinaryResponse response, String uri, String description) {
		BlobResourceContents blob = BlobResourceContents.builder(uri,
				Base64.getEncoder().encodeToString(response.data()))
			.mimeType(response.contentType())
			.build();
		EmbeddedResource resource = EmbeddedResource.builder(blob).build();
		String filename = (response.filename() == null) ? "" : " Filename: " + response.filename() + ".";
		TextContent text = TextContent.builder(description + " (" + response.data().length + " bytes, "
				+ response.contentType() + ")." + filename).build();
		return CallToolResult.builder().content(List.of(text, resource)).build();
	}

}
