package de.mymiggi.securebrief;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorBody(ErrorCode code, String message, Instant openAt)
{
	public ErrorBody(ErrorCode code, String message)
	{
		this(code, message, null);
	}
}
