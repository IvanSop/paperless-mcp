package stream.happyhobo.paperlessmcp.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiDuplicateDocument(Integer id, String title, @JsonProperty("deleted_at") String deletedAt) {

}
