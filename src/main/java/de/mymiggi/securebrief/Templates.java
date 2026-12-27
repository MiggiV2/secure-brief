package de.mymiggi.securebrief;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;

@CheckedTemplate(basePath = "")
public final class Templates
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
}
