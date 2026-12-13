package sumdu.edu.ua.web.http;

public record CommentRequest(Long bookId, String author, String text) {
}
