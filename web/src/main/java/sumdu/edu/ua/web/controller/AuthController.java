package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.exception.BusinessRuleException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.UserService;
import sumdu.edu.ua.web.dto.RegisterForm;

import java.util.Objects;

@Controller
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserService users;

    public AuthController(UserService users) {
        this.users = users;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute("registerForm") RegisterForm form, BindingResult errors) {
        if (!Objects.equals(form.getPassword(), form.getConfirm())) {
            errors.rejectValue("confirm", "error.confirm");
            return "auth/register";
        }
        try {
            User user = users.register(form.getUsername(), form.getEmail(), form.getPassword());
            log.info("User registered id={} username='{}' role={}, waiting for email confirmation",
                    user.id(), user.username(), user.role());
        } catch (ValidationException e) {
            if (e.getMessage().startsWith("username")) {
                errors.rejectValue("username", "error.username");
            } else if (e.getMessage().startsWith("email")) {
                errors.rejectValue("email", "error.email");
            } else {
                errors.rejectValue("password", "error.password");
            }
        } catch (BusinessRuleException e) {
            if (e.getMessage().startsWith("email")) {
                errors.rejectValue("email", "error.email.taken");
            } else {
                errors.rejectValue("username", "error.username.taken");
            }
        }
        if (errors.hasErrors()) {
            return "auth/register";
        }
        return "redirect:/login?registered";
    }

    @GetMapping("/confirm")
    public String confirm(@RequestParam(required = false) String token,
                          @RequestParam(required = false) String code,
                          HttpServletResponse response) {
        String value = token != null ? token : code;
        if (users.verifyAccount(value)) {
            log.info("Email confirmed");
            return "auth/confirm-success";
        }
        log.warn("Email confirmation failed: unknown or used code");
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return "auth/confirm-error";
    }

    @RequestMapping("/403")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden() {
        return "error/403";
    }
}
