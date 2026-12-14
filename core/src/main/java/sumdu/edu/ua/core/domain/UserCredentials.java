package sumdu.edu.ua.core.domain;

public record UserCredentials(String username, String passwordHash, String role, boolean enabled) {
}
