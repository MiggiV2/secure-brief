package de.mymiggi.securebrief.page;

import java.util.Optional;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.UriInfo;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.resteasy.reactive.ResponseHeader;

import io.quarkus.qute.TemplateInstance;
import io.vertx.core.http.HttpServerResponse;

import de.mymiggi.securebrief.letter.LetterConfig;
import de.mymiggi.securebrief.turnstile.Turnstile;

@Path("/")
@Produces(MediaType.TEXT_HTML)
class PageResource
{
	private static final String CSP = "Content-Security-Policy";

	private final LetterConfig limits;
	private final Turnstile turnstile;
	private final String strictPolicy;

	public PageResource(
		LetterConfig limits,
		Turnstile turnstile,
		@ConfigProperty(name = "quarkus.http.header.\"" + CSP + "\".value") String strictPolicy)
	{
		this.limits = limits;
		this.turnstile = turnstile;
		this.strictPolicy = strictPolicy;
	}

	@GET
	@ResponseHeader(name = HttpHeaders.VARY, value = HttpHeaders.ACCEPT_LANGUAGE)
	@ResponseHeader(name = HttpHeaders.CACHE_CONTROL, value = "no-cache")
	public TemplateInstance index(
		@HeaderParam(HttpHeaders.ACCEPT_LANGUAGE) String acceptLanguage,
		UriInfo uriInfo,
		HttpServerResponse response)
	{
		Optional<String> siteKey = turnstile.activeSiteKey();
		if (siteKey.isPresent())
		{
			response.putHeader(CSP, policyWithTurnstile());
		}
		String lang = PageLanguage.negotiate(acceptLanguage);
		return Templates.index(
			lang,
			uriInfo.getBaseUri(),
			limits.maxOpenDelay().toDays(),
			limits.defaultRetentionDays(),
			limits.maxRetentionDays(),
			limits.maxCiphertextBytes(),
			siteKey.orElse(null)).setLocale(lang);
	}

	private String policyWithTurnstile()
	{
		return strictPolicy.replace("script-src 'self'", "script-src 'self' " + Turnstile.ORIGIN)
			+ "; frame-src " + Turnstile.ORIGIN;
	}

	@GET
	@Path("/b")
	@ResponseHeader(name = HttpHeaders.VARY, value = HttpHeaders.ACCEPT_LANGUAGE)
	@ResponseHeader(name = HttpHeaders.CACHE_CONTROL, value = "no-cache")
	public TemplateInstance letter(@HeaderParam(HttpHeaders.ACCEPT_LANGUAGE) String acceptLanguage, UriInfo uriInfo)
	{
		String lang = PageLanguage.negotiate(acceptLanguage);
		return Templates.letter(lang, uriInfo.getBaseUri()).setLocale(lang);
	}

	@GET
	@Path("/letters")
	@ResponseHeader(name = HttpHeaders.VARY, value = HttpHeaders.ACCEPT_LANGUAGE)
	@ResponseHeader(name = HttpHeaders.CACHE_CONTROL, value = "no-cache")
	public TemplateInstance letters(@HeaderParam(HttpHeaders.ACCEPT_LANGUAGE) String acceptLanguage)
	{
		String lang = PageLanguage.negotiate(acceptLanguage);
		return Templates.letters(lang).setLocale(lang);
	}
}
