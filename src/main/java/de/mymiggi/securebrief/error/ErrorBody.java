package de.mymiggi.securebrief.error;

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

	public static ErrorBody notFound()
	{
		return new ErrorBody(ErrorCode.NOT_FOUND, "Letter not found");
	}

	public static ErrorBody tooLarge()
	{
		return new ErrorBody(ErrorCode.TOO_LARGE, "Letter is too large");
	}
}
