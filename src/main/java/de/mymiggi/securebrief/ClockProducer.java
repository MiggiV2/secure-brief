package de.mymiggi.securebrief;

import java.time.Clock;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import io.quarkus.arc.DefaultBean;

public class ClockProducer
{
	@Produces
	@Singleton
	@DefaultBean
	Clock systemClock()
	{
		return Clock.systemUTC();
	}
}
