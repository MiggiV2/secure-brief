package de.mymiggi.securebrief.page;

import java.util.List;
import java.util.Locale;

final class PageLanguage
{
	private static final List<Locale> SUPPORTED = List.of(Locale.ENGLISH, Locale.GERMAN);

	private PageLanguage()
	{
	}

	static String negotiate(String acceptLanguage)
	{
		if (acceptLanguage == null)
		{
			return Locale.ENGLISH.getLanguage();
		}
		try
		{
			Locale match = Locale.lookup(Locale.LanguageRange.parse(acceptLanguage), SUPPORTED);
			return match == null ? Locale.ENGLISH.getLanguage() : match.getLanguage();
		}
		catch (IllegalArgumentException _)
		{
			return Locale.ENGLISH.getLanguage();
		}
	}
}
