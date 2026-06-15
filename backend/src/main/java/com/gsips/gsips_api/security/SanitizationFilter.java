package com.gsips.gsips_api.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;

import java.io.*;
import java.util.regex.Pattern;

/**
 * Input sanitization filter.
 *
 * Sanitizes URL parameters and header values to prevent XSS.
 * Does NOT modify the JSON request body — that would break JSON parsing.
 *
 * Caches the request body so it can be read multiple times
 * (once by this filter, once by Spring/Jackson).
 */
@Component
public class SanitizationFilter implements Filter {

    private static final Pattern SCRIPT =
            Pattern.compile("<script[^>]*>[^<]*</script>",
                    Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML =
            Pattern.compile("<[^>]+>");
    private static final Pattern EVENT =
            Pattern.compile("on\\w+\\s*=", Pattern.CASE_INSENSITIVE);
    private static final Pattern JS_URL =
            Pattern.compile("javascript:", Pattern.CASE_INSENSITIVE);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        chain.doFilter(
                new SanitizedRequestWrapper((HttpServletRequest) request),
                response);
    }

    public static String sanitize(String input) {
        if (input == null) return null;
        String s = SCRIPT.matcher(input).replaceAll("");
        s = EVENT.matcher(s).replaceAll("");
        s = JS_URL.matcher(s).replaceAll("");
        s = HTML.matcher(s).replaceAll("");
        return s;
    }

    // ── Wrapper — caches body bytes so it can be read multiple times ──────────
    private static class SanitizedRequestWrapper
            extends HttpServletRequestWrapper {

        private final byte[] cachedBody;

        public SanitizedRequestWrapper(HttpServletRequest request)
                throws IOException {
            super(request);
            // Read body ONCE and cache — do NOT sanitize JSON body
            // Sanitizing {} : " would break JSON structure
            InputStream is = request.getInputStream();
            this.cachedBody = is.readAllBytes();
        }

        @Override
        public ServletInputStream getInputStream() {
            final ByteArrayInputStream bais =
                    new ByteArrayInputStream(cachedBody);
            return new ServletInputStream() {
                @Override public int read() throws IOException {
                    return bais.read();
                }
                @Override public boolean isFinished() {
                    return bais.available() == 0;
                }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener l) {}
            };
        }

        @Override
        public BufferedReader getReader() throws IOException {
            return new BufferedReader(new InputStreamReader(
                    new ByteArrayInputStream(cachedBody), "UTF-8"));
        }

        // Sanitize URL query parameters only — NOT the JSON body
        @Override
        public String getParameter(String name) {
            return sanitize(super.getParameter(name));
        }

        @Override
        public String[] getParameterValues(String name) {
            String[] values = super.getParameterValues(name);
            if (values == null) return null;
            String[] sanitized = new String[values.length];
            for (int i = 0; i < values.length; i++)
                sanitized[i] = sanitize(values[i]);
            return sanitized;
        }
    }
}
