package sumdu.edu.ua.web.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.web.service.BookDetails;
import sumdu.edu.ua.web.service.BookDetailsService;

@Controller
@RequestMapping("/books")
public class BooksController {
    private final CatalogService catalog;
    private final BookDetailsService details;
    private final int pageSize;

    public BooksController(CatalogService catalog, BookDetailsService details,
                           @Value("${app.catalog.page-size:5}") int pageSize) {
        this.catalog = catalog;
        this.details = details;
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
        return "book";
    }
}
