package sumdu.edu.ua.core.port;

public interface VerificationMailPort {
    void sendVerificationEmail(String email, String username, String token);
}
