package sumdu.edu.ua.web.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;
import org.springframework.web.servlet.view.json.MappingJackson2JsonView;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.exceptions.BookNotFoundException;
import sumdu.edu.ua.web.controller.BooksController;
import sumdu.edu.ua.web.controller.UserController;

import java.time.Instant;

@ControllerAdvice(assignableTypes = {BooksController.class, UserController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class HtmlExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(HtmlExceptionHandler.class);

    private final ObjectMapper mapper;

    public HtmlExceptionHandler(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @ExceptionHandler({NotFoundException.class, BookNotFoundException.class})
    public ModelAndView notFound(RuntimeException e, HttpServletRequest req) {
        return respond(req, HttpStatus.NOT_FOUND, "error/404", e.getMessage(), "error.notFound");
    }

    @ExceptionHandler(ValidationException.class)
    public ModelAndView validation(ValidationException e, HttpServletRequest req) {
        return respond(req, HttpStatus.BAD_REQUEST, "error/error", e.getMessage(), "error.badRequest");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView typeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return respond(req, HttpStatus.BAD_REQUEST, "error/error",
                e.getName() + " has invalid value: " + e.getValue(), "error.badRequest");
    }

    private ModelAndView respond(HttpServletRequest req, HttpStatus status, String view, String message, String key) {
        log.warn("{} {} -> {} {}", req.getMethod(), req.getRequestURI(), status.value(), message);
        if (!wantsHtml(req)) {
            MappingJackson2JsonView json = new MappingJackson2JsonView(mapper);
            json.setExtractValueFromSingleKeyModel(true);
            ModelAndView mv = new ModelAndView(json, "error",
                    new ApiError(status.value(), status.getReasonPhrase(), message, req.getRequestURI(), Instant.now()));
            mv.setStatus(status);
            return mv;
        }
        if ("POST".equals(req.getMethod())) {
            RequestContextUtils.getOutputFlashMap(req).put("error", key);
            return new ModelAndView("redirect:/books");
        }
        ModelAndView mv = new ModelAndView(view);
        mv.setStatus(status);
        mv.addObject("status", status.value());
        mv.addObject("messageKey", key);
        mv.addObject("path", req.getRequestURI());
        return mv;
    }

    private static boolean wantsHtml(HttpServletRequest req) {
        String accept = req.getHeader(HttpHeaders.ACCEPT);
        return accept != null && accept.contains("text/html");
    }
}
