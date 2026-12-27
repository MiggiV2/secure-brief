package de.mymiggi.securebrief.letter;

import java.time.Instant;

record LetterStatus(
	LetterState state,
	Instant openAt,
	Instant expiresAt,
	Instant serverTime,
	boolean burnAfterReading,
	String envelope)
{
}
