package sumdu.edu.ua.core.port;

public interface PasswordHasher {
    String hash(String rawPassword);
}
