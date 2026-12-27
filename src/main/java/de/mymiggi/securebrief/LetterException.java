package de.mymiggi.securebrief;

import java.time.Instant;

public class LetterException extends RuntimeException
{
	private final transient ErrorBody body;

	private LetterException(ErrorBody body)
	{
		super(body.message());
		this.body = body;
	}

	public static LetterException invalid(String message)
	{
		return new LetterException(new ErrorBody(ErrorCode.VALIDATION, message));
	}

	public static LetterException tooLarge()
	{
		return new LetterException(new ErrorBody(ErrorCode.TOO_LARGE, "Letter is too large"));
	}

	public static LetterException notFound()
	{
		return new LetterException(new ErrorBody(ErrorCode.NOT_FOUND, "Letter not found"));
	}

	public static LetterException sealedUntil(Instant openAt)
	{
		return new LetterException(new ErrorBody(ErrorCode.SEALED, "Letter is still sealed", openAt));
	}

	public ErrorBody body()
	{
		return body;
	}
}
