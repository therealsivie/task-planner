package it.sivieri.taskplanner.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Protezione minima senza login. Due controlli:
 * <ul>
 *   <li>Host ammesso (su ogni metodo, GET compresi): solo localhost e 127.0.0.1, su qualunque porta.
 *   Contro il DNS rebinding: un sito che fa puntare il proprio dominio a 127.0.0.1 diventerebbe
 *   same-origin con il planner e potrebbe leggere e modificare i task. Con un Host diverso la
 *   richiesta viene rifiutata, qualunque sia l'Origin.</li>
 *   <li>Origin (CSRF): una pagina aperta su un altro sito non deve poter mandare POST al planner.
 *   I browser mettono sempre l'header Origin sulle richieste cross-site non GET.</li>
 * </ul>
 */
@Component
public class OriginCheckFilter extends OncePerRequestFilter {

    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1");

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // getServerName() è l'header Host senza la porta.
        if (!LOCAL_HOSTS.contains(request.getServerName().toLowerCase(Locale.ROOT))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Host non ammesso");
            return;
        }
        // Senza Origin la richiesta non viene da una pagina di un altro sito (es. curl, test).
        // Origin è "http://localhost:8080", Host è "localhost:8080": si confronta host:porta.
        String origin = request.getHeader("Origin");
        if (SAFE_METHODS.contains(request.getMethod()) || origin == null || sameHost(origin, request.getHeader("Host"))) {
            chain.doFilter(request, response);
            return;
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Richiesta da un'origine diversa");
    }

    private static boolean sameHost(String origin, String host) {
        try {
            String authority = URI.create(origin).getAuthority();
            return authority != null && authority.equalsIgnoreCase(host);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
