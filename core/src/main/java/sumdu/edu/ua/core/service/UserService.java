package sumdu.edu.ua.core.service;

import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.domain.UserCredentials;
import sumdu.edu.ua.core.exception.BusinessRuleException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.PasswordHasher;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.port.VerificationMailPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

public class UserService {
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final int PASSWORD_MIN = 6;
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]{3,64}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    public static final int EMAIL_MAX = 255;

    private final UserRepositoryPort users;
    private final CommentRepositoryPort comments;
    private final PasswordHasher hasher;
    private final VerificationMailPort mail;

    public UserService(UserRepositoryPort users, CommentRepositoryPort comments,
                       PasswordHasher hasher, VerificationMailPort mail) {
        this.users = users;
        this.comments = comments;
        this.hasher = hasher;
        this.mail = mail;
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

    public Optional<UserCredentials> credentials(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return users.findCredentials(username.trim());
    }

    public User register(String username, String email, String password) {
        String name = username == null ? "" : username.trim();
        String address = email == null ? "" : email.trim().toLowerCase();
        if (!USERNAME.matcher(name).matches()) {
            throw new ValidationException("username must be 3-64 characters: latin letters, digits, . _ -");
        }
        if (address.length() > EMAIL_MAX || !EMAIL.matcher(address).matches()) {
            throw new ValidationException("email is not valid");
        }
        if (password == null || password.length() < PASSWORD_MIN) {
            throw new ValidationException("password must be at least " + PASSWORD_MIN + " characters");
        }
        if (users.findByUsername(name).isPresent()) {
            throw new BusinessRuleException("username " + name + " is already taken");
        }
        if (users.existsByEmail(address)) {
            throw new BusinessRuleException("email " + address + " is already registered");
        }
        String token = UUID.randomUUID().toString();
        User user = users.create(name, address, hasher.hash(password), ROLE_USER, token);
        mail.sendVerificationEmail(address, name, token);
        return user;
    }

    public boolean verifyAccount(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        return users.activateByToken(token.trim());
    }

    public boolean changePassword(String username, String newPassword) {
        if (username == null || username.isBlank()) {
            return false;
        }
        if (newPassword == null || newPassword.length() < PASSWORD_MIN) {
            throw new ValidationException("password must be at least " + PASSWORD_MIN + " characters");
        }
        return users.changePassword(username.trim(), hasher.hash(newPassword));
    }
}
