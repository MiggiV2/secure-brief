package de.mymiggi.securebrief;

public enum ErrorCode
{
	VALIDATION(400), SEALED(403), NOT_FOUND(404), TOO_LARGE(413), RATE_LIMITED(429), INTERNAL(500);

	private final int status;

	ErrorCode(int status)
	{
		this.status = status;
	}

	public int status()
	{
		return status;
	}

	public static ErrorCode ofStatus(int status)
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
