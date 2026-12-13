package sumdu.edu.ua.persistence.jpa.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sumdu.edu.ua.persistence.jpa.entity.CommentEntity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
    @EntityGraph(attributePaths = "book")
    List<CommentEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    List<CommentEntity> findByAuthorIgnoreCaseOrderByCreatedAtDesc(String author);

    Optional<CommentEntity> findByIdAndBookId(Long id, Long bookId);

    @Query(value = """
            select c from CommentEntity c
            where c.book.id = :bookId
              and lower(c.author) like lower(concat('%', coalesce(cast(:author as String), ''), '%'))
              and c.createdAt >= coalesce(:since, c.createdAt)
            order by c.createdAt desc, c.id desc""",
            countQuery = """
            select count(c) from CommentEntity c
            where c.book.id = :bookId
              and lower(c.author) like lower(concat('%', coalesce(cast(:author as String), ''), '%'))
              and c.createdAt >= coalesce(:since, c.createdAt)""")
    Page<CommentEntity> search(@Param("bookId") Long bookId, @Param("author") String author,
                               @Param("since") Instant since, Pageable pageable);
}
