package demo;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

/** Remembers each request's body and its X- headers, for an audit page. */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private final List<String> log = new CopyOnWriteArrayList<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper wrapper = new ContentCachingRequestWrapper(request);
        chain.doFilter(wrapper, response);
        log.add(request.getMethod() + " " + request.getRequestURI() + " "
                + new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8) + customHeaders(wrapper));
    }

    static String customHeaders(HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        request.getHeaderNames().asIterator().forEachRemaining(name -> headers.add(name, request.getHeader(name)));
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, List<String>> header : headers.entrySet()) {
            if (header.getKey().toLowerCase().startsWith("x-")) {
                text.append(" ").append(header.getKey().toLowerCase()).append("=").append(header.getValue());
            }
        }
        return text.toString();
    }

    public List<String> log() {
        return log;
    }
}
