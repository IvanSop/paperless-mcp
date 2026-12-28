package stream.happyhobo.paperlessmcp.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiSearchHit(Double score, String highlights, Integer rank) {

}
