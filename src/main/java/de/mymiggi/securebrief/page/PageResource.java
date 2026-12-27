package de.mymiggi.securebrief.page;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.UriInfo;

import org.jboss.resteasy.reactive.ResponseHeader;

import io.quarkus.qute.TemplateInstance;

import de.mymiggi.securebrief.letter.LetterConfig;

@Path("/")
@Produces(MediaType.TEXT_HTML)
class PageResource
{
	private final LetterConfig limits;

	public PageResource(LetterConfig limits)
	{
		this.limits = limits;
	}

	@GET
	@ResponseHeader(name = HttpHeaders.VARY, value = HttpHeaders.ACCEPT_LANGUAGE)
	@ResponseHeader(name = HttpHeaders.CACHE_CONTROL, value = "no-cache")
	public TemplateInstance index(@HeaderParam(HttpHeaders.ACCEPT_LANGUAGE) String acceptLanguage, UriInfo uriInfo)
	{
		String lang = PageLanguage.negotiate(acceptLanguage);
		return Templates.index(
			lang,
			uriInfo.getBaseUri(),
			limits.maxOpenDelay().toDays(),
			limits.defaultRetentionDays(),
			limits.maxRetentionDays(),
			limits.maxCiphertextBytes()).setLocale(lang);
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
