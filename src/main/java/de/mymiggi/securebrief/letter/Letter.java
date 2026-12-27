package de.mymiggi.securebrief.letter;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
class Letter
{
	@Id
	public UUID id;

	public String envelope;

	public String letter;

	public byte[] accessTokenHash;

	public byte[] manageTokenHash;

	public Instant openAt;

	public Instant expiresAt;

	public boolean burnAfterReading;

	public boolean isOpenAt(Instant moment)
	{
		return !moment.isBefore(openAt);
	}
}
