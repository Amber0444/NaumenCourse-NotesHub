package NotesHub.repository;

import NotesHub.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long> {
	List<Tag> findAllByOwner_IdOrderByNameAsc(Long ownerId);
	Optional<Tag> findByOwner_IdAndNameIgnoreCase(Long ownerId, String name);
	boolean existsByOwner_IdAndNameIgnoreCase(Long ownerId, String name);
}
