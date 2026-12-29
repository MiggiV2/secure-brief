package de.mymiggi.securebrief.turnstile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TurnstileOptionalTest
{
	@ParameterizedTest
	@CsvSource({ ",", "site,", ",secret" })
	void shouldStayOffUnlessBothKeysAreSet(String siteKey, String secretKey)
	{
		// when
		Turnstile turnstile = turnstile(siteKey, secretKey);

		// then
		assertEquals(Optional.empty(), turnstile.activeSiteKey());
		assertTrue(turnstile.accepts(null));
	}

	@Test
	void shouldRequireTokenOnceBothKeysAreSet()
	{
		// when
		Turnstile turnstile = turnstile("site", "secret");

		// then
		assertEquals(Optional.of("site"), turnstile.activeSiteKey());
		assertFalse(turnstile.accepts(null));
	}

	private static Turnstile turnstile(String siteKey, String secretKey)
	{
		return new Turnstile((_, _) -> new TurnstileVerdict(true, null), new TurnstileConfig()
		{
			@Override
			public Optional<String> siteKey()
			{
				return Optional.ofNullable(siteKey);
			}

			@Override
			public Optional<String> secretKey()
			{
				return Optional.ofNullable(secretKey);
			}
		});
	}
}
