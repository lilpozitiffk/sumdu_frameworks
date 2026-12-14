package sumdu.edu.ua.web.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.exceptions.InvalidCommentTextException;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.dto.NewCommentRequest;

import java.security.Principal;
import java.time.Instant;

@Controller
@RequestMapping("/comments")
public class CommentsController {
    private static final Logger log = LoggerFactory.getLogger(CommentsController.class);

    private final CommentService comments;

    public CommentsController(CommentService comments) {
        this.comments = comments;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    @ResponseStatus(HttpStatus.CREATED)
    public Comment addJson(@RequestBody NewCommentRequest body, Principal principal) {
        if (body.bookId() == null) {
            throw new ValidationException("bookId is required");
        }
        return add(body.bookId(), principal.getName(), body.text());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/delete")
    public String delete(@RequestParam long bookId,
                         @RequestParam long commentId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdAt) {
        comments.delete(bookId, commentId, createdAt);
        log.info("Comment deleted id={} bookId={}", commentId, bookId);
        return "redirect:/books/" + bookId;
    }

    @PostMapping
    public String addFromForm(@RequestParam long bookId,
                              @RequestParam(required = false) String text,
                              Principal principal,
                              RedirectAttributes flash) {
        try {
            add(bookId, principal.getName(), text);
        } catch (ValidationException e) {
            flash.addFlashAttribute("error", "error.comment.required");
        } catch (InvalidCommentTextException e) {
            flash.addFlashAttribute("error", "error.comment.forbidden");
        }
        return "redirect:/books/" + bookId;
    }

    private Comment add(long bookId, String author, String text) {
        Comment c = comments.add(bookId, author, text);
        log.info("Comment created id={} bookId={} author='{}' length={}", c.id(), bookId, c.author(), c.text().length());
        return c;
    }
}
