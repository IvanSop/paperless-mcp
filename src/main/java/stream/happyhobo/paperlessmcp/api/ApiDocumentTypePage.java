package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiDocumentTypePage(long count, String next, String previous, List<ApiDocumentType> results)
		implements ApiPage<ApiDocumentType> {

}
