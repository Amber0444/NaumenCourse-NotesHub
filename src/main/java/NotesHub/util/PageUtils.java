package NotesHub.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageUtils {

	public static final int MAX_PAGE_SIZE = 100;

	public static final int DEFAULT_PAGE_SIZE = 10;

	private PageUtils() {
	}

	public static int normalizePage(int page) {
		return Math.max(page, 0);
	}

	public static int normalizeSize(int size) {
		if (size <= 0) {
			return DEFAULT_PAGE_SIZE;
		}
		return Math.min(size, MAX_PAGE_SIZE);
	}

	public static Pageable pageable(int page, int size, Sort sort) {
		return PageRequest.of(normalizePage(page), normalizeSize(size), sort);
	}
}
