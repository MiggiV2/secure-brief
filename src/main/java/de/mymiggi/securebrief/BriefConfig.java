package de.mymiggi.securebrief;

import java.time.Duration;

import jakarta.validation.constraints.Min;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "brief")
public interface BriefConfig
{
	RateLimit rateLimit();

	LetterLimits letter();

	Cleanup cleanup();

	interface RateLimit
	{
		boolean enabled();

		@Min(1)
		int maxTrackedClients();

		Quota create();

		Quota read();
	}

	interface Quota
	{
		@Min(1)
		int max();

		Duration window();
	}

	interface LetterLimits
	{
		@Min(1)
		int maxCiphertextBytes();

		Duration maxOpenDelay();

		@Min(1)
		int defaultRetentionDays();

		@Min(1)
		int maxRetentionDays();
	}

	interface Cleanup
	{
		Duration interval();
	}
}
