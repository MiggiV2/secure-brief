package de.mymiggi.securebrief.turnstile;

import java.util.Optional;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "brief.turnstile")
public interface TurnstileConfig
{
	Optional<String> siteKey();

	Optional<String> secretKey();
}
