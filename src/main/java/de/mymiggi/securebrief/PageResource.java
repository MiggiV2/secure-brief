package de.mymiggi.securebrief;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;

import org.jboss.resteasy.reactive.ResponseHeader;

import io.quarkus.qute.TemplateInstance;

@Path("/")
@Produces(MediaType.TEXT_HTML)
public class PageResource
{
	private final BriefConfig.LetterLimits limits;

	public PageResource(BriefConfig config)
	{
		this.limits = config.letter();
	}

	@GET
	@ResponseHeader(name = HttpHeaders.VARY, value = HttpHeaders.ACCEPT_LANGUAGE)
	@ResponseHeader(name = HttpHeaders.CACHE_CONTROL, value = "no-cache")
	public TemplateInstance index(@HeaderParam(HttpHeaders.ACCEPT_LANGUAGE) String acceptLanguage)
	{
		String lang = PageLanguage.negotiate(acceptLanguage);
		return Templates.index(
			lang,
			limits.maxOpenDelay().toDays(),
			limits.defaultRetentionDays(),
			limits.maxRetentionDays(),
			limits.maxCiphertextBytes()).setLocale(lang);
	}

	@GET
	@Path("/b/{id}")
	@ResponseHeader(name = HttpHeaders.VARY, value = HttpHeaders.ACCEPT_LANGUAGE)
	@ResponseHeader(name = HttpHeaders.CACHE_CONTROL, value = "no-cache")
	public TemplateInstance letter(@HeaderParam(HttpHeaders.ACCEPT_LANGUAGE) String acceptLanguage)
	{
		String lang = PageLanguage.negotiate(acceptLanguage);
		return Templates.letter(lang).setLocale(lang);
	}
}
