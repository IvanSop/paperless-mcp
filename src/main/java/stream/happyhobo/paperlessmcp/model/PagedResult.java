package stream.happyhobo.paperlessmcp.model;

import java.util.List;

public record PagedResult<T>(List<T> results, PageInfo pagination) {

}
