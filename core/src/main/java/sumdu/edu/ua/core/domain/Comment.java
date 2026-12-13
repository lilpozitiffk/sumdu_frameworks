package sumdu.edu.ua.core.domain;

import java.time.Instant;

public record Comment(long id, long bookId, String author, String text, Instant createdAt) {
}
