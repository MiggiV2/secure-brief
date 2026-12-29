package de.mymiggi.securebrief.turnstile;

import java.util.List;
import java.util.Map;

import io.quarkus.test.junit.QuarkusTestProfile;

public class TurnstileProfile implements QuarkusTestProfile
{
	@Override
	public Map<String, String> getConfigOverrides()
	{
		return Map.of(
			"brief.turnstile.site-key", "test-site-key",
			"brief.turnstile.secret-key", "test-secret",
			"brief.rate-limit.enabled", "true",
			"brief.rate-limit.create.max", "2");
	}

	@Override
	public List<TestResourceEntry> testResources()
	{
		return List.of(new TestResourceEntry(FakeSiteverify.class));
	}
}
