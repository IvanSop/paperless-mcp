package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiDocumentPage(long count, String next, String previous, List<ApiDocument> results)
		implements ApiPage<ApiDocument> {

}
