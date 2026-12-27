package de.mymiggi.securebrief.ratelimit;

import java.util.OptionalLong;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import io.vertx.core.http.HttpServerRequest;

import de.mymiggi.securebrief.error.ErrorBody;
import de.mymiggi.securebrief.error.ErrorCode;

abstract class RateLimitFilter implements ContainerRequestFilter
{
	private final HttpServerRequest request;

	RateLimitFilter(HttpServerRequest request)
	{
		this.request = request;
	}

	abstract OptionalLong tryAcquire(String client);

	@Override
	public void filter(ContainerRequestContext context)
	{
		OptionalLong retryAfterSeconds = tryAcquire(ClientKey.of(request.remoteAddress().host()));
		if (retryAfterSeconds.isPresent())
		{
			context.abortWith(tooManyRequests(retryAfterSeconds.getAsLong()));
		}
	}

	private static Response tooManyRequests(long retryAfterSeconds)
	{
		return Response.status(ErrorCode.RATE_LIMITED.status())
			.header(HttpHeaders.RETRY_AFTER, retryAfterSeconds)
			.type(MediaType.APPLICATION_JSON_TYPE)
			.entity(new ErrorBody(ErrorCode.RATE_LIMITED, "Too many requests"))
			.build();
	}
}
