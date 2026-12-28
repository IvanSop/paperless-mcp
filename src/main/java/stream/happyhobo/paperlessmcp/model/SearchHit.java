package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiSearchHit;

public record SearchHit(Double score, String highlights, Integer rank) {

	public static SearchHit from(ApiSearchHit hit) {
		return (hit == null) ? null : new SearchHit(hit.score(), hit.highlights(), hit.rank());
	}

}
