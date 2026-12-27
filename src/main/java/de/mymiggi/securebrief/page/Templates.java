package de.mymiggi.securebrief.page;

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
		long maxOpenDelayDays,
		int defaultRetentionDays,
		int maxRetentionDays,
		int maxCiphertextBytes);

	public static native TemplateInstance letter(String lang);

	public static native TemplateInstance letters(String lang);
}
