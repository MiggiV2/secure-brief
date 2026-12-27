package de.mymiggi.securebrief.letter;

import java.time.Instant;

import de.mymiggi.securebrief.error.ErrorBody;
import de.mymiggi.securebrief.error.ErrorCode;

class LetterException extends RuntimeException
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
		return new LetterException(ErrorBody.tooLarge());
	}

	public static LetterException notFound()
	{
		return new LetterException(ErrorBody.notFound());
	}

	public static LetterException alreadyExists()
	{
		return new LetterException(new ErrorBody(ErrorCode.CONFLICT, "Letter already exists"));
	}

	public static LetterException alreadyOpen()
	{
		return new LetterException(new ErrorBody(ErrorCode.CONFLICT, "Letter is already open"));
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
