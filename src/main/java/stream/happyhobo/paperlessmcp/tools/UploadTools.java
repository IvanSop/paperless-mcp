package stream.happyhobo.paperlessmcp.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import stream.happyhobo.paperlessmcp.api.ApiDocument;
import stream.happyhobo.paperlessmcp.api.ApiTag;
import stream.happyhobo.paperlessmcp.api.ApiTask;
import stream.happyhobo.paperlessmcp.api.ApiTaskPage;
import stream.happyhobo.paperlessmcp.client.PaperlessClient;
import stream.happyhobo.paperlessmcp.client.PaperlessException;
import stream.happyhobo.paperlessmcp.config.PaperlessProperties;
import stream.happyhobo.paperlessmcp.model.DocumentSummary;
import stream.happyhobo.paperlessmcp.model.TagDocumentResult;
import stream.happyhobo.paperlessmcp.model.TagSummary;
import stream.happyhobo.paperlessmcp.model.UploadResult;
import stream.happyhobo.paperlessmcp.service.TagResolver;
import tools.jackson.databind.JsonNode;

/**
 * Document upload and tagging. Never deletes anything.
 */
@Component
public class UploadTools {

	private static final int MAX_WAIT_SECONDS = 30;

	private final PaperlessClient client;

	private final TagResolver tagResolver;

	private final String publicUrl;

	public UploadTools(PaperlessClient client, TagResolver tagResolver, PaperlessProperties properties) {
		this.client = client;
		this.tagResolver = tagResolver;
		this.publicUrl = properties.publicUrl();
	}

	@McpTool(
			name = "pl_upload_document",
			title = "Upload Paperless document",
			description = "Upload a document to Paperless-ngx via multipart POST /api/documents/post_document/. "
					+ "Provide contentBase64 with filename (portable over HTTP and STDIO), or filePath to a file "
					+ "on the MCP server's filesystem. Optionally sets title, created date, correspondent, "
					+ "document type, storage path, archive serial number and tags. Returns taskId; consumption "
					+ "is asynchronous. Poll pl_list_tasks(taskId=...) until status is success/failure, or set "
					+ "waitSeconds to wait briefly. Never deletes anything.",
			annotations = @McpTool.McpAnnotations(
					title = "Upload Paperless document",
					readOnlyHint = false,
					destructiveHint = false,
					idempotentHint = false,
					openWorldHint = false))
	public UploadResult uploadDocument(
			@McpToolParam(description = "Document bytes encoded as base64 (a data: URI prefix is accepted). Provide with filename, or use filePath instead.", required = false)
					String contentBase64,
			@McpToolParam(description = "File name including extension, e.g. 'invoice.pdf'. Required with contentBase64; optional override with filePath.", required = false)
					String filename,
			@McpToolParam(description = "Absolute path to an existing file on the MCP server's filesystem. Provide this or contentBase64, not both.", required = false)
					String filePath,
			@McpToolParam(description = "Document title (max 128 chars). Paperless derives a title from the file if omitted.", required = false)
					String title,
			@McpToolParam(description = "Document creation date/time, e.g. '2024-05-01' or '2024-05-01T10:00:00Z'.", required = false)
					String created,
			@McpToolParam(description = "Correspondent id (see pl_list_correspondents).", required = false)
					Integer correspondentId,
			@McpToolParam(description = "Document type id (see pl_list_document_types).", required = false)
					Integer documentTypeId,
			@McpToolParam(description = "Storage path id.", required = false) Integer storagePathId,
			@McpToolParam(description = "Tag names to attach. Existing tags are matched case-insensitively; missing names fail unless createMissingTags=true.", required = false)
					List<String> tagNames,
			@McpToolParam(description = "Tag ids to attach (combines with tagNames). Resolve names with pl_list_tags.", required = false)
					List<Integer> tagIds,
			@McpToolParam(description = "Create any missing tagNames before uploading. Default false.", required = false)
					Boolean createMissingTags,
			@McpToolParam(description = "Archive serial number (zero or greater).", required = false)
					Long archiveSerialNumber,
			@McpToolParam(description = "If greater than 0, poll the consumption task for up to this many seconds (max 30) before returning. Default 0: return immediately.", required = false)
					Integer waitSeconds) {
		byte[] bytes = resolveBytes(contentBase64, filePath);
		String uploadFilename = resolveFilename(filename, filePath);
		String uploadTitle = Validation.trimToNull(title);
		if (uploadTitle != null && uploadTitle.length() > 128) {
			throw new IllegalArgumentException("title must be at most 128 characters");
		}
		String createdValue = Validation.trimToNull(created);
		if (correspondentId != null) {
			Validation.requirePositiveId(correspondentId, "correspondentId");
		}
		if (documentTypeId != null) {
			Validation.requirePositiveId(documentTypeId, "documentTypeId");
		}
		if (storagePathId != null) {
			Validation.requirePositiveId(storagePathId, "storagePathId");
		}
		if (archiveSerialNumber != null && archiveSerialNumber < 0) {
			throw new IllegalArgumentException("archiveSerialNumber must be zero or greater");
		}
		int wait = (waitSeconds == null) ? 0 : waitSeconds;
		if (wait < 0 || wait > MAX_WAIT_SECONDS) {
			throw new IllegalArgumentException("waitSeconds must be between 0 and " + MAX_WAIT_SECONDS);
		}

		TagResolver.Resolved resolved = this.tagResolver.resolve(tagNames, tagIds,
				Boolean.TRUE.equals(createMissingTags));

		MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
		parts.add("document", new ByteArrayResource(bytes) {
			@Override
			public String getFilename() {
				return uploadFilename;
			}
		});
		if (uploadTitle != null) {
			parts.add("title", uploadTitle);
		}
		if (createdValue != null) {
			parts.add("created", createdValue);
		}
		if (correspondentId != null) {
			parts.add("correspondent", correspondentId.toString());
		}
		if (documentTypeId != null) {
			parts.add("document_type", documentTypeId.toString());
		}
		if (storagePathId != null) {
			parts.add("storage_path", storagePathId.toString());
		}
		if (archiveSerialNumber != null) {
			parts.add("archive_serial_number", archiveSerialNumber.toString());
		}
		for (Integer tagId : resolved.tagIds()) {
			parts.add("tags", tagId.toString());
		}

		JsonNode response = this.client.postMultipart("/api/documents/post_document/", Map.of(), parts,
				JsonNode.class);
		String taskId = extractTaskId(response);
		if (taskId == null || taskId.isBlank()) {
			throw new IllegalStateException("Paperless accepted the upload but returned no task id");
		}

		return waitForUpload(taskId, wait, resolved);
	}

	@McpTool(
			name = "pl_tag_document",
			title = "Add tags to Paperless document",
			description = "Add tags to an existing document: resolves tagNames/createMissingTags, reads the "
					+ "document's current tags and PATCHes /api/documents/{id}/ with the merged list. Existing "
					+ "tags are kept; nothing is removed or deleted.",
			annotations = @McpTool.McpAnnotations(
					title = "Add tags to Paperless document",
					readOnlyHint = false,
					destructiveHint = false,
					idempotentHint = true,
					openWorldHint = false))
	public TagDocumentResult tagDocument(
			@McpToolParam(description = "Paperless document id", required = true) Integer documentId,
			@McpToolParam(description = "Tag names to add (matched case-insensitively).", required = false)
					List<String> tagNames,
			@McpToolParam(description = "Tag ids to add.", required = false) List<Integer> tagIds,
			@McpToolParam(description = "Create any missing tagNames before tagging. Default false.", required = false)
					Boolean createMissingTags) {
		int id = Validation.requirePositiveId(documentId, "documentId");
		TagResolver.Resolved resolved = this.tagResolver.resolve(tagNames, tagIds,
				Boolean.TRUE.equals(createMissingTags));
		if (resolved.tagIds().isEmpty()) {
			throw new IllegalArgumentException("At least one tag is required: pass tagNames or tagIds");
		}
		ApiDocument current = this.client.get("/api/documents/{id}/", Map.of(), ApiDocument.class, id);
		LinkedHashSet<Integer> merged = new LinkedHashSet<>();
		if (current.tags() != null) {
			merged.addAll(current.tags());
		}
		List<Integer> added = new ArrayList<>();
		for (Integer tagId : resolved.tagIds()) {
			if (merged.add(tagId)) {
				added.add(tagId);
			}
		}
		List<TagSummary> created = resolved.createdTags().stream().map(TagSummary::from).toList();
		if (added.isEmpty()) {
			return new TagDocumentResult(DocumentSummary.from(current, this.publicUrl), List.of(), created,
					"Document " + id + " already has all requested tags; tags unchanged: " + merged + ".");
		}
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("tags", List.copyOf(merged));
		ApiDocument updated = this.client.patch("/api/documents/{id}/", Map.of(), body, ApiDocument.class, id);
		return new TagDocumentResult(DocumentSummary.from(updated, this.publicUrl), List.copyOf(added), created,
				"Added tag ids " + added + " to document " + id + ". Document now has tag ids " + merged + ".");
	}

	private String resolveFilename(String filename, String filePath) {
		String candidate = Validation.trimToNull(filename);
		if (candidate != null) {
			return Path.of(candidate).getFileName().toString();
		}
		if (filePath != null && !filePath.isBlank()) {
			String name = Path.of(filePath.strip()).getFileName().toString();
			if (name.isBlank()) {
				throw new IllegalArgumentException("filePath must point to a file with a name");
			}
			return name;
		}
		throw new IllegalArgumentException("filename is required when uploading from contentBase64");
	}

	private byte[] resolveBytes(String contentBase64, String filePath) {
		boolean hasBase64 = contentBase64 != null && !contentBase64.isBlank();
		boolean hasPath = filePath != null && !filePath.isBlank();
		if (hasBase64 && hasPath) {
			throw new IllegalArgumentException("Provide either contentBase64 or filePath, not both");
		}
		if (!hasBase64 && !hasPath) {
			throw new IllegalArgumentException("Provide contentBase64 with filename, or filePath");
		}
		if (hasPath) {
			Path path = Path.of(filePath.strip());
			if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
				throw new IllegalArgumentException("filePath is not a readable regular file: " + filePath);
			}
			try {
				byte[] bytes = Files.readAllBytes(path);
				if (bytes.length == 0) {
					throw new IllegalArgumentException("filePath is empty: " + filePath);
				}
				return bytes;
			}
			catch (IOException ex) {
				throw new IllegalArgumentException("Cannot read filePath: " + ex.getMessage());
			}
		}
		String encoded = contentBase64.strip();
		if (encoded.startsWith("data:") && encoded.contains(",")) {
			encoded = encoded.substring(encoded.indexOf(',') + 1);
		}
		encoded = encoded.replaceAll("\\s", "");
		try {
			byte[] bytes = Base64.getDecoder().decode(encoded);
			if (bytes.length == 0) {
				throw new IllegalArgumentException("contentBase64 decoded to an empty file");
			}
			return bytes;
		}
		catch (IllegalArgumentException ex) {
			throw new IllegalArgumentException("contentBase64 is not valid base64");
		}
	}

	private String extractTaskId(JsonNode response) {
		if (response == null || response.isNull()) {
			return null;
		}
		if (response.isString()) {
			return response.asString();
		}
		if (response.has("task_id")) {
			return response.get("task_id").asString();
		}
		if (response.has("id")) {
			return response.get("id").asString();
		}
		return response.asString("");
	}

	private UploadResult waitForUpload(String taskId, int waitSeconds,
			TagResolver.Resolved resolved) {
		if (waitSeconds == 0) {
			return new UploadResult(taskId, "submitted", List.of(), null,
					"Upload accepted by Paperless (task " + taskId + "). Consumption is asynchronous: call "
							+ "pl_list_tasks with taskId='" + taskId + "' until status is success or failure; "
							+ "relatedDocumentIds then contains the new document id(s).");
		}
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(waitSeconds);
		ApiTask task = null;
		while (true) {
			task = findTask(taskId);
			if (task != null && isTerminal(task.status())) {
				break;
			}
			if (System.nanoTime() >= deadline) {
				break;
			}
			try {
				Thread.sleep(500);
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				break;
			}
		}
		if (task == null) {
			return new UploadResult(taskId, "pending", List.of(), null,
					"Upload accepted (task " + taskId + "), but the task is not visible yet. Call "
							+ "pl_list_tasks with taskId='" + taskId + "' to continue polling.");
		}
		String status = (task.status() == null) ? "unknown" : task.status();
		List<Integer> documentIds = (task.relatedDocumentIds() == null) ? List.of()
				: task.relatedDocumentIds();
		if ("success".equalsIgnoreCase(status)) {
			DocumentSummary document = null;
			if (!documentIds.isEmpty()) {
				try {
					ApiDocument apiDocument = this.client.get("/api/documents/{id}/", Map.of(), ApiDocument.class,
							documentIds.get(0));
					document = DocumentSummary.from(apiDocument, this.publicUrl);
				}
				catch (PaperlessException ignored) {
					// The upload succeeded; the new document may not be readable yet.
				}
			}
			String createdNote = (resolved.createdTags() == null || resolved.createdTags().isEmpty()) ? ""
					: " Created tags: " + resolved.createdTags().stream().map(ApiTag::name).toList() + ".";
			String ids = documentIds.isEmpty() ? "(none reported yet)" : documentIds.toString();
			return new UploadResult(taskId, status, documentIds, document,
					"Upload consumed successfully. New document id(s): " + ids + "." + createdNote);
		}
		if ("failure".equalsIgnoreCase(status) || "revoked".equalsIgnoreCase(status)) {
			return new UploadResult(taskId, status, documentIds, null,
					"Upload task " + taskId + " ended with status " + status + ". Call pl_list_tasks with "
							+ "taskId='" + taskId + "' to inspect resultData for the error.");
		}
		return new UploadResult(taskId, status, documentIds, null,
				"Upload is still in progress (task " + taskId + ", status " + status + "). Call pl_list_tasks "
						+ "with taskId='" + taskId + "' to continue polling.");
	}

	private ApiTask findTask(String taskId) {
		Map<String, Object> query = new LinkedHashMap<>();
		query.put("task_id", taskId);
		query.put("page_size", 1);
		ApiTaskPage page = this.client.get("/api/tasks/", query, ApiTaskPage.class);
		if (page.results() == null || page.results().isEmpty()) {
			return null;
		}
		return page.results().get(0);
	}

	private boolean isTerminal(String status) {
		return "success".equalsIgnoreCase(status) || "failure".equalsIgnoreCase(status)
				|| "revoked".equalsIgnoreCase(status);
	}

}
