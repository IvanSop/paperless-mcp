package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Document serializer returned by Paperless-ngx.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiDocument(
		Long id,
		String title,
		String content,
		Integer correspondent,
		@JsonProperty("document_type") Integer documentType,
		@JsonProperty("storage_path") Integer storagePath,
		List<Integer> tags,
		String created,
		String modified,
		String added,
		@JsonProperty("archive_serial_number") Long archiveSerialNumber,
		@JsonProperty("original_file_name") String originalFileName,
		@JsonProperty("archived_file_name") String archivedFileName,
		@JsonProperty("duplicate_documents") List<ApiDuplicateDocument> duplicateDocuments,
		Integer owner,
		@JsonProperty("user_can_change") Boolean userCanChange,
		@JsonProperty("is_shared_by_requester") Boolean isSharedByRequester,
		List<ApiNote> notes,
		@JsonProperty("custom_fields") List<ApiCustomFieldInstance> customFields,
		@JsonProperty("page_count") Integer pageCount,
		@JsonProperty("mime_type") String mimeType,
		@JsonProperty("root_document") Integer rootDocument,
		@JsonProperty("__search_hit__") ApiSearchHit searchHit) {

}
