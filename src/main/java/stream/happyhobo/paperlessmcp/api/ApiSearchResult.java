package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiSearchResult(
		Long total,
		List<ApiDocument> documents,
		List<ApiTag> tags,
		List<ApiCorrespondent> correspondents,
		@JsonProperty("document_types") List<ApiDocumentType> documentTypes,
		@JsonProperty("storage_paths") List<ApiStoragePath> storagePaths) {

}
