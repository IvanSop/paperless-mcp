package stream.happyhobo.paperlessmcp.api;

import java.util.List;

/**
 * Common shape of a Django REST Framework page.
 */
public interface ApiPage<T> {

	long count();

	String next();

	String previous();

	List<T> results();

}
