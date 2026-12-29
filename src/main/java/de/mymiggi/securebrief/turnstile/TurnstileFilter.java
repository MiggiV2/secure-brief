package de.mymiggi.securebrief.turnstile;

import jakarta.annotation.Priority;
import jakarta.inject.Singleton;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import de.mymiggi.securebrief.error.ErrorBody;
import de.mymiggi.securebrief.error.ErrorCode;

@Provider
@Singleton
@BotChecked
@Priority(TurnstileFilter.AFTER_RATE_LIMIT)
class TurnstileFilter implements ContainerRequestFilter
{
	static final int AFTER_RATE_LIMIT = Priorities.USER + 100;

	private static final String TOKEN = "X-Turnstile-Token";

	private final Turnstile turnstile;

	public TurnstileFilter(Turnstile turnstile)
	{
		this.turnstile = turnstile;
	}

	@Override
	public void filter(ContainerRequestContext context)
	{
		if (!turnstile.accepts(context.getHeaderString(TOKEN)))
		{
			context.abortWith(Response.status(ErrorCode.BOT_CHECK.status())
				.type(MediaType.APPLICATION_JSON_TYPE)
				.entity(new ErrorBody(ErrorCode.BOT_CHECK, "Bot check failed"))
				.build());
		}
	}
}
