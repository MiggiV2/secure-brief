package de.mymiggi.securebrief;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;

@ApplicationScoped
public class LetterRepository implements PanacheRepositoryBase<Letter, UUID>
{
	public Optional<Letter> findUnexpired(UUID id, Instant now)
	{
		return find("id = ?1 and expiresAt > ?2", id, now).firstResultOptional();
	}

	public long deleteExpired(Instant now)
	{
		return delete("expiresAt <= ?1", now);
	}

	public void deleteLetter(UUID id)
	{
		delete("id", id);
	}
}
