package sumdu.edu.ua.web.error;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import sumdu.edu.ua.core.exceptions.BookNotFoundException;
import sumdu.edu.ua.core.exceptions.CommentTooOldException;
import sumdu.edu.ua.core.exceptions.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exceptions.InvalidCommentTextException;

import java.util.Map;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class GlobalApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalApiExceptionHandler.class);

    @ExceptionHandler(InvalidCommentDeleteException.class)
    public ResponseEntity<Map<String, String>> invalidDelete(InvalidCommentDeleteException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, e, req);
    }

    @ExceptionHandler(CommentTooOldException.class)
    public ResponseEntity<Map<String, String>> tooOld(CommentTooOldException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, e, req);
    }

    @ExceptionHandler(InvalidCommentTextException.class)
    public ResponseEntity<Map<String, String>> invalidText(InvalidCommentTextException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, e, req);
    }

    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<Map<String, String>> bookNotFound(BookNotFoundException e, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, e, req);
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus status, RuntimeException e, HttpServletRequest req) {
        log.info("{} {} -> {} {}: {}", req.getMethod(), req.getRequestURI(), status.value(),
                e.getClass().getSimpleName(), e.getMessage());
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", e.getMessage()));
    }
}
