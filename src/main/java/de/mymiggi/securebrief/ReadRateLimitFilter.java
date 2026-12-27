package de.mymiggi.securebrief;

import java.util.OptionalLong;

import jakarta.inject.Singleton;
import jakarta.ws.rs.ext.Provider;

import io.vertx.core.http.HttpServerRequest;

@Provider
@Singleton
@ReadRateLimited
public class ReadRateLimitFilter extends RateLimitFilter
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
