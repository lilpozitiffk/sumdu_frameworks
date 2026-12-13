package sumdu.edu.ua.core.domain;

import java.time.Instant;

public record UserComment(long commentId, long bookId, String bookTitle, String text, Instant createdAt) {
}
