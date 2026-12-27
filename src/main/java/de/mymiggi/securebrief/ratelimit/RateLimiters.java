package de.mymiggi.securebrief.ratelimit;

import java.time.Clock;
import java.util.OptionalLong;

import jakarta.enterprise.context.ApplicationScoped;

import io.quarkus.scheduler.Scheduled;

@ApplicationScoped
class RateLimiters
{
	private final boolean enabled;
	private final SharedRateLimiter create;
	private final RateLimiter read;

	public RateLimiters(RateLimitConfig config, SharedRateLimiter create, Clock clock)
	{
		this.enabled = config.enabled();
		this.create = create;
		this.read = new RateLimiter(config.read().max(), config.read().window(), config.maxTrackedClients(), clock);
	}

	public OptionalLong tryCreate(String client)
	{
		return enabled ? create.tryAcquire(client) : OptionalLong.empty();
	}

	public OptionalLong tryRead(String client)
	{
		return enabled ? read.tryAcquire(client) : OptionalLong.empty();
	}

	@Scheduled(every = "{brief.cleanup.interval}")
	void forgetExpired()
	{
		read.forgetExpired();
		create.forgetExpired();
	}
}
