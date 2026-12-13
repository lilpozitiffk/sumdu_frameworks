package sumdu.edu.ua.web.dto;

public record NewCommentRequest(Long bookId, String author, String text) {
}
