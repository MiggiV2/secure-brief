package de.mymiggi.securebrief.ratelimit;

import java.util.OptionalLong;

import jakarta.inject.Singleton;
import jakarta.ws.rs.ext.Provider;

import io.vertx.core.http.HttpServerRequest;

@Provider
@Singleton
@CreateRateLimited
class CreateRateLimitFilter extends RateLimitFilter
{
	private final RateLimiters limiters;

	public CreateRateLimitFilter(RateLimiters limiters, HttpServerRequest request)
	{
		super(request);
		this.limiters = limiters;
	}

	@Override
	OptionalLong tryAcquire(String client)
	{
		return limiters.tryCreate(client);
	}
}
