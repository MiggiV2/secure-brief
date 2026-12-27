package de.mymiggi.securebrief.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;

class RateLimiter
{
	private final int max;
	private final Duration window;
	private final Clock clock;
	private final Map<String, RateWindow> windows;

	RateLimiter(int max, Duration window, int maxTrackedClients, Clock clock)
	{
		this.max = max;
		this.window = window;
		this.clock = clock;
		this.windows = new LinkedHashMap<>(16, 0.75f, true)
		{
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, RateWindow> eldest)
			{
				return size() > maxTrackedClients;
			}
		};
	}

	synchronized OptionalLong tryAcquire(String client)
	{
		Instant now = clock.instant();
		RateWindow current = windows.get(client);
		if (current == null || !now.isBefore(current.endsAt()))
		{
			windows.put(client, new RateWindow(now.plus(window), 1));
			return OptionalLong.empty();
		}
		if (current.calls() >= max)
		{
			return OptionalLong.of(secondsUntil(now, current.endsAt()));
		}
		windows.put(client, new RateWindow(current.endsAt(), current.calls() + 1));
		return OptionalLong.empty();
	}

	synchronized void forgetExpired()
	{
		Instant now = clock.instant();
		windows.values().removeIf(window -> !now.isBefore(window.endsAt()));
	}

	synchronized int trackedClients()
	{
		return windows.size();
	}

	private static long secondsUntil(Instant now, Instant end)
	{
		return Duration.between(now, end).plusNanos(999_999_999).toSeconds();
	}
}
