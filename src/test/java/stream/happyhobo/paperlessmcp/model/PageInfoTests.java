package stream.happyhobo.paperlessmcp.model;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PageInfoTests {

	@Test
	void reportsMorePagesWhenNextIsPresent() {
		PagedResult<Integer> page = PageInfo.toResult(60, "/api/documents/?page=2", null,
				IntStream.rangeClosed(1, 25).boxed().toList(), 1, 25, "documents");

		assertThat(page.pagination().page()).isEqualTo(1);
		assertThat(page.pagination().totalPages()).isEqualTo(3);
		assertThat(page.pagination().hasNext()).isTrue();
		assertThat(page.pagination().hasPrevious()).isFalse();
		assertThat(page.pagination().nextPage()).isEqualTo(2);
		assertThat(page.pagination().previousPage()).isNull();
		assertThat(page.pagination().message())
			.isEqualTo("Page 1 of 3. 25 of 60 documents on this page. More results are available: request page 2.");
	}

	@Test
	void reportsLastPageWhenNextIsAbsent() {
		PagedResult<Integer> page = PageInfo.toResult(60, null, "/api/documents/?page=2",
				IntStream.rangeClosed(1, 10).boxed().toList(), 3, 25, "documents");

		assertThat(page.pagination().totalPages()).isEqualTo(3);
		assertThat(page.pagination().hasNext()).isFalse();
		assertThat(page.pagination().hasPrevious()).isTrue();
		assertThat(page.pagination().nextPage()).isNull();
		assertThat(page.pagination().previousPage()).isEqualTo(2);
		assertThat(page.pagination().message()).contains("This is the last page.");
	}

	@Test
	void reportsEmptyResult() {
		PagedResult<Integer> page = PageInfo.toResult(0, null, null, List.of(), 1, 25, "documents");

		assertThat(page.pagination().totalPages()).isZero();
		assertThat(page.pagination().hasNext()).isFalse();
		assertThat(page.pagination().hasPrevious()).isFalse();
		assertThat(page.pagination().message()).isEqualTo("No documents found.");
	}

	@Test
	void usesEffectiveServerPageSizeWhenServerClampsRequestedSize() {
		// Requested 100, server clamped to 25 and still reports a next page.
		PagedResult<Integer> page = PageInfo.toResult(120, "/api/documents/?page=2", null,
				IntStream.rangeClosed(1, 25).boxed().toList(), 1, 100, "documents");

		assertThat(page.pagination().totalPages()).isEqualTo(5);
		assertThat(page.pagination().hasNext()).isTrue();
		assertThat(page.pagination().nextPage()).isEqualTo(2);
	}

}
