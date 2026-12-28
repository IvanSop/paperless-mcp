package stream.happyhobo.paperlessmcp.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiStoragePath(
		Integer id,
		String slug,
		String name,
		String path,
		@JsonProperty("document_count") Integer documentCount) {

}
