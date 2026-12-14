package sumdu.edu.ua.web.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.stereotype.Component;

@Component
public class SecurityAuditListener {
    private static final Logger log = LoggerFactory.getLogger("security.audit");

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        log.info("LOGIN ok user={}", event.getAuthentication().getName());
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        log.warn("LOGIN failed user={} reason={}", event.getAuthentication().getName(),
                event.getException().getClass().getSimpleName());
    }

    @EventListener
    public void onLogout(LogoutSuccessEvent event) {
        log.info("LOGOUT user={}", event.getAuthentication().getName());
    }

    @EventListener
    public void onDenied(AuthorizationDeniedEvent<?> event) {
        log.warn("ACCESS denied user={}", event.getAuthentication().get().getName());
    }
}
