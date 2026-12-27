package de.mymiggi.securebrief.ratelimit;

import java.time.Duration;
import java.time.Instant;

record RateWindow(Instant endsAt, int calls)
{
	long secondsLeft(Instant now)
	{
		return Duration.between(now, endsAt).plusNanos(999_999_999).toSeconds();
	}
}
