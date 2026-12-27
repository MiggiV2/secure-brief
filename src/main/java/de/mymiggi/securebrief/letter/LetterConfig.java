package de.mymiggi.securebrief.letter;

import java.time.Duration;

import jakarta.validation.constraints.Min;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "brief.letter")
public interface LetterConfig
{
	@Min(1)
	int maxCiphertextBytes();

	Duration maxOpenDelay();

	@Min(1)
	int defaultRetentionDays();

	@Min(1)
	int maxRetentionDays();
}
