package de.mymiggi.securebrief.letter;

import java.time.Clock;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import org.jboss.logging.Logger;

import io.quarkus.scheduler.Scheduled;
import io.quarkus.scheduler.Scheduled.ConcurrentExecution;

@ApplicationScoped
class ExpiredLetterCleanup
{
	private static final Logger LOG = Logger.getLogger(ExpiredLetterCleanup.class);

	private final LetterRepository repository;
	private final Clock clock;

	public ExpiredLetterCleanup(LetterRepository repository, Clock clock)
	{
		this.repository = repository;
		this.clock = clock;
	}

	@Scheduled(every = "{brief.cleanup.interval}", concurrentExecution = ConcurrentExecution.SKIP)
	@Transactional
	public void deleteExpired()
	{
		long deleted = repository.deleteExpired(clock.instant());
		if (deleted > 0)
		{
			LOG.infof("Deleted %d expired letters", deleted);
		}
	}
}
