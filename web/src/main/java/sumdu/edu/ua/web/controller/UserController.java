package sumdu.edu.ua.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.service.UserService;

import java.time.Clock;

@Controller
public class UserController {
    private final UserService users;
    private final Clock clock;

    public UserController(UserService users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    @GetMapping("/users")
    public String list(Model model) {
        model.addAttribute("users", users.list());
        return "users";
    }

    @GetMapping("/users/{id}/comments")
    public String comments(@PathVariable long id, Model model) {
        User user = users.get(id);
        model.addAttribute("username", user.username());
        model.addAttribute("role", user.role());
        model.addAttribute("comments", users.commentsOf(id));
        model.addAttribute("zone", clock.getZone());
        return "user-comments";
    }
}
