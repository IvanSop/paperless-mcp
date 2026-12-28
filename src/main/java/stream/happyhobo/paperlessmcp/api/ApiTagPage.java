package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiTagPage(long count, String next, String previous, List<ApiTag> results)
		implements ApiPage<ApiTag> {

}
