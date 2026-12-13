package sumdu.edu.ua.web.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.error.ErrorFilter;
import sumdu.edu.ua.web.http.BooksApiServlet;
import sumdu.edu.ua.web.http.BooksServlet;
import sumdu.edu.ua.web.http.CommentsServlet;
import sumdu.edu.ua.web.service.BookDetailsService;

@Configuration
public class ServletConfig {
    @Bean
    public ServletRegistrationBean<BooksServlet> booksServlet(CatalogService catalog, BookDetailsService details,
                                                              @Value("${app.catalog.page-size:5}") int pageSize) {
        return new ServletRegistrationBean<>(new BooksServlet(catalog, details, pageSize), "/books/*");
    }

    @Bean
    public ServletRegistrationBean<BooksApiServlet> booksApiServlet(CatalogService catalog, CommentService comments,
                                                                    BookDetailsService details) {
        return new ServletRegistrationBean<>(new BooksApiServlet(catalog, comments, details), "/api/books/*");
    }

    @Bean
    public ServletRegistrationBean<CommentsServlet> commentsServlet(CommentService comments) {
        return new ServletRegistrationBean<>(new CommentsServlet(comments), "/comments");
    }

    @Bean
    public FilterRegistrationBean<ErrorFilter> errorFilter() {
        FilterRegistrationBean<ErrorFilter> bean = new FilterRegistrationBean<>(new ErrorFilter());
        bean.addUrlPatterns("/*");
        return bean;
    }
}
