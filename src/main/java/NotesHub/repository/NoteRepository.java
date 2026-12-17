package NotesHub.repository;

import NotesHub.entity.Note;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {

	@Query("""
			SELECT n FROM Note n
			WHERE n.owner.id = :ownerId
			  AND (:tagId IS NULL OR EXISTS (SELECT t FROM n.tags t WHERE t.id = :tagId))
			  AND (LOCATE(LOWER(:query), LOWER(n.title)) > 0
			       OR LOCATE(LOWER(:query), LOWER(n.content)) > 0)
			""")
	Page<Note> searchByOwner(@Param("ownerId") Long ownerId,
			@Param("tagId") Long tagId,
			@Param("query") String query,
			Pageable pageable);

	@Query("""
			SELECT n FROM Note n
			WHERE (:tagId IS NULL OR EXISTS (SELECT t FROM n.tags t WHERE t.id = :tagId))
			  AND (LOCATE(LOWER(:query), LOWER(n.title)) > 0
			       OR LOCATE(LOWER(:query), LOWER(n.content)) > 0)
			""")
	Page<Note> searchAll(@Param("tagId") Long tagId,
			@Param("query") String query,
			Pageable pageable);

	List<Note> findAllByTags_Id(Long tagId);
}
