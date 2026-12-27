package de.mymiggi.securebrief.time;

import java.time.Clock;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import io.quarkus.arc.DefaultBean;

class ClockProducer
{
	@Produces
	@Singleton
	@DefaultBean
	Clock systemClock()
	{
		return Clock.systemUTC();
	}
}
