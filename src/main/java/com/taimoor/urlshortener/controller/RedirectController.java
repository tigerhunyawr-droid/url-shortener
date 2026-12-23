package com.taimoor.urlshortener.controller;

import com.taimoor.urlshortener.service.ShortUrlService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * The redirect itself: {@code GET /{code}} sends the visitor to the original
 * URL with a 302 and records the click.
 *
 * <p>The pattern deliberately excludes the app's own single-segment routes
 * ({@code api}, {@code actuator}, {@code swagger-ui}, {@code h2-console},
 * {@code error}, ...) so they are never mistaken for short codes. Note the
 * H2 console servlet also wins on its own mapping in a real server; the
 * exclusion matters for the in-process dispatcher.</p>
 */
@RestController
public class RedirectController {

    private final ShortUrlService service;

    public RedirectController(ShortUrlService service) {
        this.service = service;
    }

    @GetMapping("/{code:(?!api$|actuator$|swagger-ui$|swagger-ui\\.html$|v3$|h2-console$|error$|health$|info$|login$|admin$|urls$|static$|assets$|favicon\\.ico$)[A-Za-z0-9_-]{3,30}}")
    public ResponseEntity<Void> redirect(@PathVariable String code,
                                         HttpServletRequest request) {
        String referrer = request.getHeader("Referer");
        String userAgent = request.getHeader("User-Agent");
        String ipAddress = clientIp(request);
        String target = service.resolveAndRecordClick(code, referrer, userAgent, ipAddress);
        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(URI.create(target));
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }

    /**
     * Prefers {@code X-Forwarded-For} (first entry) when the app sits behind
     * a proxy, otherwise the remote address. Only used for analytics.
     */
    static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
