package stream.happyhobo.paperlessmcp.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiCorrespondentPage(long count, String next, String previous, List<ApiCorrespondent> results)
		implements ApiPage<ApiCorrespondent> {

}
