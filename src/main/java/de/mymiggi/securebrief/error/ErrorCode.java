package de.mymiggi.securebrief.error;

public enum ErrorCode
{
	VALIDATION(400), SEALED(403), BOT_CHECK(403), NOT_FOUND(404), CONFLICT(409), TOO_LARGE(413), RATE_LIMITED(429), INTERNAL(500);

	private final int status;

	ErrorCode(int status)
	{
		this.status = status;
	}

	public int status()
	{
		return status;
	}

	static ErrorCode ofStatus(int status)
	{
		return switch (status)
		{
			case 404 -> NOT_FOUND;
			case 413 -> TOO_LARGE;
			case 429 -> RATE_LIMITED;
			default -> status >= 500 ? INTERNAL : VALIDATION;
		};
	}
}
