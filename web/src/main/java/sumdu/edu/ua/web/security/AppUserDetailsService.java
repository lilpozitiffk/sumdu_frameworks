package sumdu.edu.ua.web.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.service.UserService;

@Service
public class AppUserDetailsService implements UserDetailsService {
    private final UserService users;

    public AppUserDetailsService(UserService users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        var credentials = users.credentials(username)
                .orElseThrow(() -> new UsernameNotFoundException("user " + username + " not found"));
        return User.withUsername(credentials.username())
                .password(credentials.passwordHash())
                .roles(credentials.role())
                .disabled(!credentials.enabled())
                .build();
    }
}
