package sumdu.edu.ua.web.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.dto.BookForm;
import sumdu.edu.ua.web.dto.CommentForm;
import sumdu.edu.ua.web.service.BookDetails;
import sumdu.edu.ua.web.service.BookDetailsService;

import java.net.URI;
import java.security.Principal;
import java.time.Instant;

@RestController
@RequestMapping("/api/books")
public class BooksApiController {
    private static final Logger log = LoggerFactory.getLogger(BooksApiController.class);

    private final CatalogService catalog;
    private final CommentService comments;
    private final BookDetailsService details;

    public BooksApiController(CatalogService catalog, CommentService comments, BookDetailsService details) {
        this.catalog = catalog;
        this.comments = comments;
        this.details = details;
    }

    @GetMapping
    public Page<Book> list(@RequestParam(required = false) String q,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "10") int size,
                           @RequestParam(required = false) String sort) {
        return catalog.search(q, page, size, sort);
    }

    @GetMapping("/{id}")
    public BookDetails book(@PathVariable long id, @RequestParam(defaultValue = "10") int size) {
        return details.details(id, 0, size);
    }

    @GetMapping("/{id}/comments")
    public Page<Comment> comments(@PathVariable long id,
                                  @RequestParam(required = false) String author,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size) {
        return comments.list(id, author, since, page, size);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<Book> add(@RequestBody BookForm form) {
        Book book = catalog.add(form.title(), form.author(), form.pubYear());
        log.info("Book created id={} title='{}'", book.id(), book.title());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(book.id()).toUri();
        return ResponseEntity.created(location).body(book);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public Book update(@PathVariable long id, @RequestBody BookForm form) {
        Book book = catalog.update(id, form.title(), form.author(), form.pubYear());
        log.info("Book updated id={} title='{}'", book.id(), book.title());
        return book;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        catalog.delete(id);
        log.info("Book deleted id={}", id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<Comment> addComment(@PathVariable long id, @RequestBody CommentForm form, Principal principal) {
        Comment c = comments.add(id, principal.getName(), form.text());
        log.info("Comment created id={} bookId={} author='{}' length={}", c.id(), id, c.author(), c.text().length());
        return ResponseEntity.status(201).body(c);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable long id, @PathVariable long commentId) {
        Comment c = comments.delete(id, commentId);
        log.info("Comment deleted id={} bookId={} author='{}'", c.id(), id, c.author());
        return ResponseEntity.noContent().build();
    }
}
