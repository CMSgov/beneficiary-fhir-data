package gov.cms.bfd.server.ng.filter;

import ca.uhn.fhir.util.UrlPathTokenizer;
import gov.cms.bfd.server.ng.config.Configuration;
import gov.cms.bfd.server.ng.util.CertificateUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Rejects the request if the URI is in the denylist and the certificate is not on the allowlist.
 */
@Component
@RequiredArgsConstructor
// This should run directly after the metadata filter
@Order(2)
public class AllowedUriFilter extends OncePerRequestFilter {
  private static final String NOT_ALLOWED_MSG = "Resource not allowed.";

  private static final Logger LOGGER = LoggerFactory.getLogger(AllowedUriFilter.class);

  private final CertificateUtil certificateUtil;
  private final Configuration configuration;

  @Override
  public void doFilterInternal(
      @NotNull HttpServletRequest request,
      @NotNull HttpServletResponse response,
      @NotNull FilterChain filterChain)
      throws IOException, ServletException {
    // An empty certAlias implies that the upstream ExtractMetadataFilter did not
    // find a matching
    // certificate. For non-local requests, this means the request is not authorized
    final var certAlias = certificateUtil.getAliasAttribute(request).orElse("");

    var internalCerts = configuration.getInternalCertificateAliases();
    var disabledUris = configuration.getDisabledUris();
    var requestUri = request.getRequestURI();
    final boolean isUriDisabled;
    try {
      isUriDisabled = isDisabled(requestUri, disabledUris);
    } catch (IllegalArgumentException e) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST);
      return;
    }
    if (isUriDisabled) {
      LOGGER
          .atInfo()
          .setMessage("request URI disabled")
          .addKeyValue("requestUri", requestUri)
          .addKeyValue("disabledUris", disabledUris)
          .addKeyValue("internalCerts", internalCerts)
          .log();
    }
    if (!internalCerts.contains(certAlias) && isUriDisabled) {
      LOGGER.warn("Disallowing disabled URI");
      response.sendError(401, NOT_ALLOWED_MSG);
      return;
    }

    filterChain.doFilter(request, response);
  }

  private static boolean isDisabled(String requestUri, Set<String> disabledUris) {
    if (disabledUris.isEmpty()) {
      return false;
    }

    // Preserve literal restrictions and also check the decoded, nonblank tokens
    // HAPI routes.
    var tokens = new UrlPathTokenizer(requestUri);
    var path = new StringBuilder();
    while (tokens.hasMoreTokens()) {
      path.append('/').append(tokens.nextTokenUnescapedAndSanitized());
    }
    if (requestUri.endsWith("/")) {
      path.append('/');
    }
    var routedUri = path.toString();
    return disabledUris.stream()
        .anyMatch(
            prefix ->
                // checks if the request URI or the routed URI starts with the disabled prefix
                // (case-insensitive)
                requestUri.regionMatches(true, 0, prefix, 0, prefix.length())
                    || routedUri.regionMatches(true, 0, prefix, 0, prefix.length()));
  }
}
