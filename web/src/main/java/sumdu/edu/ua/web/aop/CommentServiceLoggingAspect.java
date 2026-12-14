package sumdu.edu.ua.web.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(1)
public class CommentServiceLoggingAspect {
    private static final Logger log = LoggerFactory.getLogger(CommentServiceLoggingAspect.class);

    @Around("execution(* sumdu.edu.ua.core.service.CommentService.delete(..))")
    public Object logDelete(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        Object[] args = pjp.getArgs();
        Long bookId = (Long) args[0];
        Long commentId = (Long) args[1];
        log.info("Calling CommentService.delete(bookId={}, commentId={})", bookId, commentId);
        try {
            Object result = pjp.proceed();
            log.info("CommentService.delete(bookId={}, commentId={}) finished in {} ms", bookId, commentId, millis(start));
            return result;
        } catch (Throwable e) {
            log.warn("CommentService.delete(bookId={}, commentId={}) failed in {} ms: {}",
                    bookId, commentId, millis(start), e.getMessage());
            throw e;
        }
    }

    private static long millis(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
