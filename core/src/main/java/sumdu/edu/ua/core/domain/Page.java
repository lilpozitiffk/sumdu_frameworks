package sumdu.edu.ua.core.domain;

import java.util.List;

public record Page<T>(List<T> items, int page, int size, long totalElements, int totalPages) {
    public static <T> Page<T> of(List<T> items, PageRequest request, long total) {
        int pages = (int) ((total + request.size() - 1) / request.size());
        return new Page<>(List.copyOf(items), request.page(), request.size(), total, pages);
    }
}
