package sumdu.edu.ua.persistence.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sumdu.edu.ua.persistence.jpa.entity.UserEntity;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    Optional<UserEntity> findByVerificationToken(String verificationToken);
}
