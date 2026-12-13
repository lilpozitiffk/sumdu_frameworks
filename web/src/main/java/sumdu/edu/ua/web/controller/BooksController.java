package sumdu.edu.ua.web.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.web.dto.AddBookForm;
import sumdu.edu.ua.web.mail.MailService;
import sumdu.edu.ua.web.service.BookDetails;
import sumdu.edu.ua.web.service.BookDetailsService;

import java.time.Clock;
import java.time.Year;

@Controller
@RequestMapping("/books")
public class BooksController {
    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private final CatalogService catalog;
    private final BookDetailsService details;
    private final Clock clock;
    private final MailService mail;
    private final int pageSize;

    public BooksController(CatalogService catalog, BookDetailsService details, Clock clock, MailService mail,
                           @Value("${app.catalog.page-size:5}") int pageSize) {
        this.catalog = catalog;
        this.details = details;
        this.clock = clock;
        this.mail = mail;
        this.pageSize = pageSize;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Page<Book> listJson(@RequestParam(required = false) String q,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(required = false) Integer size,
                               @RequestParam(required = false) String sort) {
        return catalog.search(q, page, size == null ? pageSize : size, sort);
    }

    @GetMapping(produces = MediaType.TEXT_HTML_VALUE)
    public String listPage(@RequestParam(required = false) String q,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(required = false) Integer size,
                           @RequestParam(required = false) String sort,
                           Model model) {
        int s = size == null ? pageSize : size;
        model.addAttribute("books", catalog.search(q, page, s, sort));
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("sort", sort == null || sort.isBlank() ? "id" : sort);
        model.addAttribute("size", s);
        return "books";
    }

    @GetMapping(value = "/add", produces = MediaType.TEXT_HTML_VALUE)
    public String addForm(Model model) {
        model.addAttribute("bookForm", new AddBookForm());
        return "book-form";
    }

    @PostMapping("/add")
    public String add(@ModelAttribute("bookForm") AddBookForm form, BindingResult errors, RedirectAttributes flash) {
        if (form.getTitle() == null || form.getTitle().isBlank()) {
            errors.rejectValue("title", "error.required");
        }
        if (form.getAuthor() == null || form.getAuthor().isBlank()) {
            errors.rejectValue("author", "error.required");
        }
        if (!errors.hasFieldErrors("pubYear")) {
            Integer year = form.getPubYear();
            if (year == null) {
                errors.rejectValue("pubYear", "error.required");
            } else if (year < 1 || year > Year.now().getValue() + 1) {
                errors.rejectValue("pubYear", "error.year");
            }
        }
        if (errors.hasErrors()) {
            return "book-form";
        }
        Book book;
        try {
            book = catalog.add(form.getTitle(), form.getAuthor(), form.getPubYear());
            log.info("Book created from form id={} title='{}'", book.id(), book.title());
        } catch (ValidationException e) {
            errors.reject("error.book", new Object[]{e.getMessage()}, e.getMessage());
            return "book-form";
        }
        flash.addFlashAttribute("mailStatus", notify(book));
        return "redirect:/books";
    }

    private String notify(Book book) {
        if (!mail.isConfigured()) {
            log.warn("Mail is not configured (MAIL_USERNAME is empty), email for book id={} skipped", book.id());
            return "mail.off";
        }
        try {
            mail.sendNewBookEmail(book);
            return "mail.sent";
        } catch (RuntimeException e) {
            return "mail.failed";
        }
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public BookDetails bookJson(@PathVariable long id, @RequestParam(defaultValue = "0") int page) {
        return details.details(id, page, 5);
    }

    @GetMapping(value = "/{id}", produces = MediaType.TEXT_HTML_VALUE)
    public String bookPage(@PathVariable long id, @RequestParam(defaultValue = "0") int page, Model model) {
        BookDetails d = details.details(id, page, 5);
        model.addAttribute("book", d.book());
        model.addAttribute("comments", d.comments());
        model.addAttribute("zone", clock.getZone());
        return "book";
    }
}
