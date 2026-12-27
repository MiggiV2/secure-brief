package de.mymiggi.securebrief.letter;

import java.time.Instant;

record UpdatedLetter(Instant openAt, Instant expiresAt)
{
}
