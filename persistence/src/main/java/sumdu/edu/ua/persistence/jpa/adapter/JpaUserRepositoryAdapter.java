package sumdu.edu.ua.persistence.jpa.adapter;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.persistence.jpa.entity.UserEntity;
import sumdu.edu.ua.persistence.jpa.repository.UserRepository;

import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class JpaUserRepositoryAdapter implements UserRepositoryPort {
    private final UserRepository users;

    public JpaUserRepositoryAdapter(UserRepository users) {
        this.users = users;
    }

    @Override
    public List<User> findAll() {
        return users.findAll(Sort.by("username")).stream().map(JpaUserRepositoryAdapter::toDomain).toList();
    }

    @Override
    public Optional<User> findById(long id) {
        return users.findById(id).map(JpaUserRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return users.findByUsernameIgnoreCase(username).map(JpaUserRepositoryAdapter::toDomain);
    }

    static User toDomain(UserEntity e) {
        return new User(e.getId(), e.getUsername(), e.getRole());
    }
}
