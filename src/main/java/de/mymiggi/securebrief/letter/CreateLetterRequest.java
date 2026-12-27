package de.mymiggi.securebrief.letter;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

record CreateLetterRequest(
	@NotNull UUID id,
	@NotNull @Pattern(regexp = BASE64URL) String envelope,
	@NotNull @Pattern(regexp = BASE64URL) String letter,
	@NotNull @Pattern(regexp = Tokens.FORMAT) String accessToken,
	@NotNull Instant openAt,
	@Min(1) Integer retentionDays,
	Boolean burnAfterReading)
{
	private static final String BASE64URL = "[A-Za-z0-9_-]+";

	@Override
	public String toString()
	{
		return "CreateLetterRequest[openAt=" + openAt + ", retentionDays=" + retentionDays + "]";
	}
}
