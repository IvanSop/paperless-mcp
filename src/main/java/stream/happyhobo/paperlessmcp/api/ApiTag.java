package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiTag(
		Integer id,
		String slug,
		String name,
		String color,
		@JsonProperty("text_color") String textColor,
		String match,
		@JsonProperty("matching_algorithm") Integer matchingAlgorithm,
		@JsonProperty("is_insensitive") Boolean isInsensitive,
		@JsonProperty("is_inbox_tag") Boolean isInboxTag,
		@JsonProperty("document_count") Integer documentCount,
		Integer owner,
		@JsonProperty("user_can_change") Boolean userCanChange,
		Integer parent,
		List<Object> children) {

}
