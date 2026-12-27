package de.mymiggi.securebrief.ratelimit;

import java.util.OptionalLong;

import jakarta.inject.Singleton;
import jakarta.ws.rs.ext.Provider;

import io.vertx.core.http.HttpServerRequest;

@Provider
@Singleton
@ReadRateLimited
class ReadRateLimitFilter extends RateLimitFilter
{
	private final RateLimiters limiters;

	public ReadRateLimitFilter(RateLimiters limiters, HttpServerRequest request)
	{
		super(request);
		this.limiters = limiters;
	}

	@Override
	OptionalLong tryAcquire(String client)
	{
		return limiters.tryRead(client);
	}
}
