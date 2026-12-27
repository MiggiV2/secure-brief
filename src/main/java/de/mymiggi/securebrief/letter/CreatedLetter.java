package de.mymiggi.securebrief.letter;

import java.time.Instant;
import java.util.UUID;

record CreatedLetter(UUID id, String manageToken, Instant openAt, Instant expiresAt)
{
}
