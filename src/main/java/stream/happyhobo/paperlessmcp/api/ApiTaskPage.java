package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiTaskPage(long count, String next, String previous, List<ApiTask> results)
		implements ApiPage<ApiTask> {

}
