package sumdu.edu.ua.persistence.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(unique = true)
    private String email;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "verification_token", unique = true, length = 64)
    private String verificationToken;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<CommentEntity> comments = new ArrayList<>();

    protected UserEntity() {
    }

    public UserEntity(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public UserEntity(String username, String email, String password, String role, String verificationToken) {
        this(username, password, role);
        this.email = email;
        this.verificationToken = verificationToken;
        this.enabled = verificationToken == null;
    }

    public void activate() {
        this.enabled = true;
        this.verificationToken = null;
    }

    public void changePassword(String passwordHash) {
        this.password = passwordHash;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getRole() {
        return role;
    }

    public String getEmail() {
        return email;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getVerificationToken() {
        return verificationToken;
    }

    public List<CommentEntity> getComments() {
        return comments;
    }
}
