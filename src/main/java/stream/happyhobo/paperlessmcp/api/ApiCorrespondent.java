package stream.happyhobo.paperlessmcp.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiCorrespondent(
		Integer id,
		String slug,
		String name,
		String match,
		@JsonProperty("matching_algorithm") Integer matchingAlgorithm,
		@JsonProperty("is_insensitive") Boolean isInsensitive,
		@JsonProperty("document_count") Integer documentCount,
		@JsonProperty("last_correspondence") String lastCorrespondence,
		Integer owner,
		@JsonProperty("user_can_change") Boolean userCanChange) {

}
