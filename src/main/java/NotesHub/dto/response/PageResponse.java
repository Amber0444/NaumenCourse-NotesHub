package NotesHub.dto.response;

import lombok.Value;
import org.springframework.data.domain.Page;

import java.util.List;

@Value
public class PageResponse<T> {

	List<T> content;
	int page;
	int size;
	long totalElements;
	int totalPages;
	boolean first;
	boolean last;

	public static <T> PageResponse<T> of(Page<T> source) {
		return new PageResponse<>(
				source.getContent(),
				source.getNumber(),
				source.getSize(),
				source.getTotalElements(),
				source.getTotalPages(),
				source.isFirst(),
				source.isLast());
	}
}
