package de.mymiggi.securebrief.letter;

import java.time.Instant;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

record UpdateLetterRequest(
	@NotNull @Pattern(regexp = CreateLetterRequest.BASE64URL) String envelope,
	@NotNull @Pattern(regexp = CreateLetterRequest.BASE64URL) String letter,
	@NotNull Instant openAt,
	@Min(1) Integer retentionDays,
	Boolean burnAfterReading)
{
	@Override
	public String toString()
	{
		return "UpdateLetterRequest[openAt=" + openAt + ", retentionDays=" + retentionDays + "]";
	}
}
