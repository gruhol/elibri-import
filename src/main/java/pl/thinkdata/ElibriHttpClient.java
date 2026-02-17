package pl.thinkdata;

import org.springframework.stereotype.Component;

import java.net.*;
import java.net.http.*;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;

@Component
public class ElibriHttpClient {

    private final ElibriProperties props;
    private final HttpClient httpClient;

    public ElibriHttpClient(ElibriProperties props) {
        this.props = props;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(props.getConnectTimeoutSeconds()))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public RawResponse get(String path) throws Exception {
        return sendWithDigest("GET", props.getBaseUrl() + path, null);
    }

    public RawResponse post(String path, String formBody) throws Exception {
        return sendWithDigest("POST", props.getBaseUrl() + path, formBody);
    }

    private RawResponse sendWithDigest(String method, String url, String body) throws Exception {

        // Krok 1: request bez auth
        HttpRequest firstRequest = buildRequest(method, url, body, null);
        HttpResponse<String> firstResponse = httpClient.send(firstRequest, BodyHandlers.ofString(StandardCharsets.UTF_8));
        System.out.println("[ELIBRI] " + method + " " + url + " -> HTTP " + firstResponse.statusCode());

        if (firstResponse.statusCode() != 401) {
            return toRaw(firstResponse);
        }

        // Krok 2: parsuj WWW-Authenticate
        String wwwAuth = firstResponse.headers().firstValue("www-authenticate").orElse("");
        System.out.println("[ELIBRI] WWW-Authenticate: " + wwwAuth);

        Map<String, String> p = parseDigestChallenge(wwwAuth);
        System.out.println("[ELIBRI] Parsed params: " + p);

        String realm  = p.getOrDefault("realm", "");
        String nonce  = p.getOrDefault("nonce", "");
        String qop    = p.getOrDefault("qop", "");
        String opaque = p.getOrDefault("opaque", "");

        // Krok 3: URI – tylko ścieżka (bez hosta, bez query)
        URI parsedUri = URI.create(url);
        String digestUri = parsedUri.getRawPath();

        // Krok 4: liczenie MD5
        String ha1 = md5(props.getLogin() + ":" + realm + ":" + props.getPassword());
        String ha2 = md5(method + ":" + digestUri);

        String nc     = "00000001";
        String cnonce = randomHex(16);

        String response;
        if (!qop.isBlank()) {
            response = md5(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":auth:" + ha2);
        } else {
            response = md5(ha1 + ":" + nonce + ":" + ha2);
        }

        System.out.println("[ELIBRI] login=" + props.getLogin());
        System.out.println("[ELIBRI] realm=" + realm);
        System.out.println("[ELIBRI] nonce=" + nonce);
        System.out.println("[ELIBRI] digestUri=" + digestUri);
        System.out.println("[ELIBRI] ha1=" + ha1);
        System.out.println("[ELIBRI] ha2=" + ha2);
        System.out.println("[ELIBRI] response=" + response);

        // Krok 5: buduj Authorization header
        StringBuilder authHeader = new StringBuilder("Digest ");
        authHeader.append("username=\"").append(props.getLogin()).append("\", ");
        authHeader.append("realm=\"").append(realm).append("\", ");
        authHeader.append("nonce=\"").append(nonce).append("\", ");
        authHeader.append("uri=\"").append(digestUri).append("\", ");
        authHeader.append("algorithm=MD5, ");
        if (!qop.isBlank()) {
            authHeader.append("qop=auth, ");
            authHeader.append("nc=").append(nc).append(", ");
            authHeader.append("cnonce=\"").append(cnonce).append("\", ");
        }
        authHeader.append("response=\"").append(response).append("\"");
        if (!opaque.isBlank()) {
            authHeader.append(", opaque=\"").append(opaque).append("\"");
        }

        System.out.println("[ELIBRI] Authorization: " + authHeader);

        // Krok 6: wyślij z auth
        HttpRequest authRequest = buildRequest(method, url, body, authHeader.toString());
        HttpResponse<String> authResponse = httpClient.send(authRequest, BodyHandlers.ofString(StandardCharsets.UTF_8));
        System.out.println("[ELIBRI] Authenticated -> HTTP " + authResponse.statusCode());
        if (authResponse.statusCode() != 200) {
            System.out.println("[ELIBRI] Error body: " + authResponse.body());
        }

        return toRaw(authResponse);
    }

    private HttpRequest buildRequest(String method, String url, String body, String authHeader) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(props.getReadTimeoutSeconds()));

        if (authHeader != null) {
            builder.header("Authorization", authHeader);
        }

        if ("POST".equals(method)) {
            String postBody = body != null ? body : "";
            builder.header("Content-Type", "application/x-www-form-urlencoded");
            builder.POST(HttpRequest.BodyPublishers.ofString(postBody, StandardCharsets.UTF_8));
        } else {
            builder.GET();
        }

        return builder.build();
    }

    private RawResponse toRaw(HttpResponse<String> response) {
        Map<String, String> elibriHeaders = new LinkedHashMap<>();
        response.headers().map().forEach((key, values) -> {
            if (key.toLowerCase().startsWith("x-elibri-api-")) {
                elibriHeaders.put(key.toLowerCase(), String.join(", ", values));
            }
        });
        return new RawResponse(response.statusCode(), response.body(), elibriHeaders);
    }

    /**
     * Parsuje "Digest realm="X", nonce="Y", qop="auth", algorithm=MD5, opaque="Z""
     * Obsługuje wartości z i bez cudzysłowów.
     */
    private Map<String, String> parseDigestChallenge(String header) {
        Map<String, String> params = new HashMap<>();
        // Usuń prefix "Digest "
        String content = header.replaceFirst("(?i)^\\s*Digest\\s+", "");

        // Regex: key="value" LUB key=value (bez cudzysłowów – np. algorithm=MD5)
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "(\\w+)\\s*=\\s*(?:\"([^\"]*)\"|([^,\\s]+))"
        );
        java.util.regex.Matcher m = pattern.matcher(content);
        while (m.find()) {
            String key = m.group(1).toLowerCase();
            // group(2) = wartość w cudzysłowach, group(3) = wartość bez cudzysłowów
            String value = m.group(2) != null ? m.group(2) : m.group(3);
            params.put(key, value);
        }
        return params;
    }

    private String md5(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        new java.security.SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    public record RawResponse(int status, String body, Map<String, String> elibriHeaders) {

        public boolean isSuccess() { return status >= 200 && status < 300; }

        public boolean isEmpty() { return body == null || body.isBlank(); }

        public int popProductsCount() {
            String val = elibriHeaders.get("x-elibri-api-pop-products-count");
            if (val == null) return -1;
            try { return Integer.parseInt(val.trim()); }
            catch (NumberFormatException e) { return -1; }
        }
    }
}