package stream.happyhobo.paperlessmcp.model;

import java.util.List;

/**
 * Pagination metadata returned with every paginated list. {@code message} is a
 * ready-to-relay sentence telling the caller whether more pages exist.
 */
public record PageInfo(
		int page,
		int pageSize,
		int itemsOnPage,
		long count,
		int totalPages,
		boolean hasNext,
		boolean hasPrevious,
		Integer nextPage,
		Integer previousPage,
		String message) {

	public static <T> PagedResult<T> toResult(long count, String next, String previous, List<T> results,
			int requestedPage, int requestedPageSize, String itemLabel) {
		int itemsOnPage = results.size();
		boolean hasNext = next != null;
		boolean hasPrevious = previous != null;
		int totalPages;
		if (count == 0) {
			totalPages = 0;
		}
		else if (hasNext) {
			// A non-final page is full, so its size is the server's effective page size.
			int effectivePageSize = (itemsOnPage > 0) ? itemsOnPage : requestedPageSize;
			totalPages = (int) Math.ceil((double) count / effectivePageSize);
		}
		else {
			totalPages = Math.max(requestedPage, 1);
		}
		String message = buildMessage(count, itemsOnPage, requestedPage, totalPages, hasNext, itemLabel);
		PageInfo info = new PageInfo(
				requestedPage,
				requestedPageSize,
				itemsOnPage,
				count,
				totalPages,
				hasNext,
				hasPrevious,
				hasNext ? requestedPage + 1 : null,
				hasPrevious ? requestedPage - 1 : null,
				message);
		return new PagedResult<>(results, info);
	}

	private static String buildMessage(long count, int itemsOnPage, int page, int totalPages, boolean hasNext,
			String itemLabel) {
		if (count == 0) {
			return "No " + itemLabel + " found.";
		}
		StringBuilder message = new StringBuilder();
		message.append("Page ").append(page).append(" of ").append(totalPages).append(". ");
		message.append(itemsOnPage).append(" of ").append(count).append(" ").append(itemLabel)
			.append(" on this page.");
		if (hasNext) {
			message.append(" More results are available: request page ").append(page + 1).append(".");
		}
		else {
			message.append(" This is the last page.");
		}
		return message.toString();
	}

}
