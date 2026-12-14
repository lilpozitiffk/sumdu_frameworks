package sumdu.edu.ua.core.port;

import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserCredentials;

import java.util.List;
import java.util.Optional;

public interface UserRepositoryPort {
    List<User> findAll();

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    boolean existsByEmail(String email);

    Optional<UserCredentials> findCredentials(String username);

    User create(String username, String email, String passwordHash, String role, String verificationToken);

    boolean activateByToken(String verificationToken);

    boolean changePassword(String username, String passwordHash);
}
