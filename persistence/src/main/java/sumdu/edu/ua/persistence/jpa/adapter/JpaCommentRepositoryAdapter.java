package sumdu.edu.ua.persistence.jpa.adapter;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.persistence.jpa.entity.CommentEntity;
import sumdu.edu.ua.persistence.jpa.repository.BookRepository;
import sumdu.edu.ua.persistence.jpa.repository.CommentRepository;
import sumdu.edu.ua.persistence.jpa.repository.UserRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class JpaCommentRepositoryAdapter implements CommentRepositoryPort {
    private final CommentRepository comments;
    private final BookRepository books;
    private final UserRepository users;

    public JpaCommentRepositoryAdapter(CommentRepository comments, BookRepository books, UserRepository users) {
        this.comments = comments;
        this.books = books;
        this.users = users;
    }

    @Override
    @Transactional
    public Comment add(long bookId, String author, String text) {
        var book = books.getReferenceById(bookId);
        var user = users.findByUsernameIgnoreCase(author).orElse(null);
        return toDomain(comments.save(new CommentEntity(book, user, author, text)));
    }

    @Override
    public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
        var result = comments.search(bookId, author, since,
                org.springframework.data.domain.PageRequest.of(request.page(), request.size()));
        return Page.of(result.getContent().stream().map(JpaCommentRepositoryAdapter::toDomain).toList(),
                request, result.getTotalElements());
    }

    @Override
    public Optional<Comment> findById(long bookId, long commentId) {
        return comments.findByIdAndBookId(commentId, bookId).map(JpaCommentRepositoryAdapter::toDomain);
    }

    @Override
    @Transactional
    public boolean delete(long bookId, long commentId) {
        var found = comments.findByIdAndBookId(commentId, bookId);
        found.ifPresent(comments::delete);
        return found.isPresent();
    }

    @Override
    public List<UserComment> findByUser(long userId) {
        return comments.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(c -> new UserComment(c.getId(), c.getBook().getId(), c.getBook().getTitle(),
                        c.getText(), c.getCreatedAt()))
                .toList();
    }

    static Comment toDomain(CommentEntity e) {
        return new Comment(e.getId(), e.getBook().getId(), e.getAuthor(), e.getText(), e.getCreatedAt());
    }
}
