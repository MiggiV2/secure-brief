package de.mymiggi.securebrief.ratelimit;

import java.time.Duration;

import jakarta.validation.constraints.Min;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "brief.rate-limit")
public interface RateLimitConfig
{
	boolean enabled();

	@Min(1)
	int maxTrackedClients();

	Quota create();

	Quota read();

	interface Quota
	{
		@Min(1)
		int max();

		Duration window();
	}
}
