package de.mymiggi.securebrief.letter;

import jakarta.enterprise.context.ApplicationScoped;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.Startup;

@Startup
@ApplicationScoped
class LetterMetrics
{
	private final Counter created;

	public LetterMetrics(MeterRegistry registry)
	{
		this.created = Counter.builder("brief.letter.creations")
			.description("Letters created since the application started")
			.register(registry);
	}

	public void letterCreated()
	{
		created.increment();
	}
}
