package de.mymiggi.securebrief;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.quarkus.runtime.configuration.MemorySize;
import io.quarkus.vertx.http.runtime.filters.Filters;
import io.vertx.core.http.HttpHeaders;
import io.vertx.ext.web.RoutingContext;

import tools.jackson.databind.ObjectMapper;

@ApplicationScoped
public class BodySizeGuard
{
	private static final int BEFORE_BUILT_IN_UPLOAD_LIMIT = 100;

	private final ObjectMapper mapper;
	private final long maxBodySize;

	public BodySizeGuard(
		ObjectMapper mapper,
		@ConfigProperty(name = "quarkus.http.limits.max-body-size") MemorySize maxBodySize)
	{
		this.mapper = mapper;
		this.maxBodySize = maxBodySize.asLongValue();
	}

	void register(@Observes Filters filters)
	{
		filters.register(this::rejectOversizedBody, BEFORE_BUILT_IN_UPLOAD_LIMIT);
	}

	private void rejectOversizedBody(RoutingContext context)
	{
		if (contentLength(context) <= maxBodySize)
		{
			context.next();
			return;
		}
		ErrorBody body = LetterException.tooLarge().body();
		context.response()
			.setStatusCode(body.code().status())
			.putHeader(HttpHeaders.CONNECTION, "close")
			.putHeader(HttpHeaders.CONTENT_TYPE, "application/json")
			.end(mapper.writeValueAsString(body))
			.onComplete(_ -> context.request().connection().close());
	}

	private static long contentLength(RoutingContext context)
	{
		String header = context.request().getHeader(HttpHeaders.CONTENT_LENGTH);
		return header == null ? 0 : Long.parseLong(header);
	}
}
