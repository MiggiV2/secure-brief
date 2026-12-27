package de.mymiggi.securebrief.ratelimit;

import java.util.Map;

import io.quarkus.test.junit.QuarkusTestProfile;

public class RateLimitProfile implements QuarkusTestProfile
{
	@Override
	public Map<String, String> getConfigOverrides()
	{
		return Map.of(
			"brief.rate-limit.enabled", "true",
			"brief.rate-limit.create.max", "2",
			"brief.rate-limit.create.window", "1h",
			"brief.rate-limit.read.max", "3",
			"brief.rate-limit.read.window", "1m");
	}
}
