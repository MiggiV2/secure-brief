package de.mymiggi.securebrief;

import java.time.Instant;
import java.util.UUID;

public record CreatedLetter(UUID id, String manageToken, Instant openAt, Instant expiresAt)
{
}
