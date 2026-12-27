package de.mymiggi.securebrief;

import java.time.Instant;

public record LetterStatus(
	LetterState state,
	Instant openAt,
	Instant expiresAt,
	Instant serverTime,
	boolean burnAfterReading,
	String envelope)
{
}
