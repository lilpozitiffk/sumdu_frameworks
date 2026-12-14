package sumdu.edu.ua.core.service;

import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort;

import java.util.List;

public class UserService {
    private final UserRepositoryPort users;
    private final CommentRepositoryPort comments;

    public UserService(UserRepositoryPort users, CommentRepositoryPort comments) {
        this.users = users;
        this.comments = comments;
    }

    public List<User> list() {
        return users.findAll();
    }

    public User get(long id) {
        CatalogService.positiveId(id, "user id");
        return users.findById(id).orElseThrow(() -> new NotFoundException("user " + id + " not found"));
    }

    public List<UserComment> commentsOf(long userId) {
        get(userId);
        return comments.findByUser(userId);
    }
}
