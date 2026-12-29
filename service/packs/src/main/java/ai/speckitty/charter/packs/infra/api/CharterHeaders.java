package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.kernel.transport.HeaderNames;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Sets the {@code Charter-Contract-Version} header on every response (ADR-0011). It reads no
 * pack file and digests nothing, so it cannot hide or replace the answer of a read that fails.
 *
 * <p>{@code Charter-Source-Fingerprint} is not set here. Each read sets it, once, on its 200 answer, to the digest it
 * verified ({@link #fingerprint}); a refusal, a bad request or any other failure carries none.
 */
@Component
public class CharterHeaders extends OncePerRequestFilter {

    /** For Spring, which registers the filter. */
    public CharterHeaders() {}

    /**
     * The headers of a 200 answer of a read: the source fingerprint it verified, set once.
     *
     * @param sourceFingerprint the digest the read verified
     * @return headers holding the one {@code Charter-Source-Fingerprint} value
     */
    static HttpHeaders fingerprint(String sourceFingerprint) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HeaderNames.SOURCE_FINGERPRINT, sourceFingerprint);
        return headers;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader(HeaderNames.CONTRACT_VERSION, ContractVersion.value());
        chain.doFilter(request, response);
    }
}
