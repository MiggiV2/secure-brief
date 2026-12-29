package de.mymiggi.securebrief.page;

import java.net.URI;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;

@CheckedTemplate(basePath = "")
final class Templates
{
	private Templates()
	{
	}

	public static native TemplateInstance index(
		String lang,
		URI baseUri,
		long maxOpenDelayDays,
		int defaultRetentionDays,
		int maxRetentionDays,
		int maxCiphertextBytes,
		String turnstileSiteKey);

	public static native TemplateInstance letter(String lang, URI baseUri);

	public static native TemplateInstance letters(String lang);
}
