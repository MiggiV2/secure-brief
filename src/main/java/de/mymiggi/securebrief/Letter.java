package de.mymiggi.securebrief;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Letter
{
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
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
