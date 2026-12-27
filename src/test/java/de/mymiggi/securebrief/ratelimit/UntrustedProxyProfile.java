package de.mymiggi.securebrief.ratelimit;

import java.util.HashMap;
import java.util.Map;

public class UntrustedProxyProfile extends RateLimitProfile
{
	@Override
	public Map<String, String> getConfigOverrides()
	{
		Map<String, String> overrides = new HashMap<>(super.getConfigOverrides());
		overrides.put("quarkus.http.proxy.trusted-proxies", "10.42.0.0/16");
		return overrides;
	}
}
