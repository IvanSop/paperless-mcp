package stream.happyhobo.paperlessmcp.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiMetadataEntry(String namespace, String prefix, String key, String value) {

}
