package stream.happyhobo.paperlessmcp.tools;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class Validation {

	static final int DEFAULT_PAGE_SIZE = 25;

	static final int MAX_PAGE_SIZE = 100;

	private static final Pattern ORDERING = Pattern.compile("-?[a-z][a-z0-9_]*");

	private Validation() {
	}

	static int page(Integer page) {
		if (page == null) {
			return 1;
		}
		if (page < 1) {
			throw new IllegalArgumentException("page must be at least 1");
		}
		return page;
	}

	static int pageSize(Integer pageSize) {
		if (pageSize == null) {
			return DEFAULT_PAGE_SIZE;
		}
		if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
			throw new IllegalArgumentException("pageSize must be between 1 and " + MAX_PAGE_SIZE);
		}
		return pageSize;
	}

	static long requirePositiveId(Long id, String name) {
		if (id == null || id < 1) {
			throw new IllegalArgumentException(name + " must be a positive integer");
		}
		return id;
	}

	static int requirePositiveId(Integer id, String name) {
		if (id == null || id < 1) {
			throw new IllegalArgumentException(name + " must be a positive integer");
		}
		return id;
	}

	static String requireNonBlank(String value, String name) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(name + " must not be blank");
		}
		return value.strip();
	}

	static String trimToNull(String value) {
		return (value == null || value.isBlank()) ? null : value.strip();
	}

	static String dateParameter(String value, String name) {
		String text = trimToNull(value);
		if (text == null) {
			return null;
		}
		try {
			return LocalDate.parse(text).toString();
		}
		catch (DateTimeParseException ex) {
			throw new IllegalArgumentException(name + " must be an ISO date (YYYY-MM-DD)");
		}
	}

	static String ordering(String value) {
		String text = trimToNull(value);
		if (text == null) {
			return null;
		}
		if (!ORDERING.matcher(text).matches()) {
			throw new IllegalArgumentException(
					"ordering must be a field name such as 'created', '-created', 'title' or 'added'");
		}
		return text;
	}

	static String requireOneOf(String name, String value, Set<String> allowed) {
		String normalized = value.strip().toLowerCase(Locale.ROOT);
		if (!allowed.contains(normalized)) {
			throw new IllegalArgumentException(name + " must be one of " + allowed);
		}
		return normalized;
	}

	static List<Integer> positiveIds(List<Integer> ids, String name) {
		if (ids == null) {
			return List.of();
		}
		return ids.stream().map(id -> requirePositiveId(id, name)).toList();
	}

	static void putIfNotBlank(java.util.Map<String, Object> query, String name, String value) {
		String text = trimToNull(value);
		if (text != null) {
			query.put(name, text);
		}
	}

	static void putIfNotNull(java.util.Map<String, Object> query, String name, Object value) {
		if (value != null) {
			query.put(name, value);
		}
	}

	static void putIfNotEmpty(java.util.Map<String, Object> query, String name, List<?> values) {
		if (values != null && !values.isEmpty()) {
			query.put(name, values);
		}
	}

}
