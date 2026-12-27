package de.mymiggi.securebrief.time;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import jakarta.inject.Singleton;

import io.quarkus.test.Mock;

@Mock
@Singleton
public class MutableClock extends Clock
{
	private volatile Duration offset = Duration.ZERO;

	public void advance(Duration duration)
	{
		offset = offset.plus(duration);
	}

	public void reset()
	{
		offset = Duration.ZERO;
	}

	@Override
	public Instant instant()
	{
		return Instant.now().plus(offset);
	}

	@Override
	public ZoneId getZone()
	{
		return ZoneOffset.UTC;
	}

	@Override
	public Clock withZone(ZoneId zone)
	{
		return this;
	}
}
