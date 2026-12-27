package de.mymiggi.securebrief.letter;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
class Tokens
{
	public static final String FORMAT = "[A-Za-z0-9_-]{43}";

	private static final int TOKEN_BYTES = 32;
	private static final Pattern TOKEN = Pattern.compile(FORMAT);

	private final SecureRandom random = new SecureRandom();

	public String generate()
	{
		byte[] token = new byte[TOKEN_BYTES];
		random.nextBytes(token);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(token);
	}

	public byte[] hash(String token)
	{
		return sha256(Base64.getUrlDecoder().decode(token));
	}

	public boolean matches(String token, byte[] expectedHash)
	{
		return token != null
			&& TOKEN.matcher(token).matches()
			&& MessageDigest.isEqual(hash(token), expectedHash);
	}

	private static byte[] sha256(byte[] value)
	{
		try
		{
			return MessageDigest.getInstance("SHA-256").digest(value);
		}
		catch (NoSuchAlgorithmException e)
		{
			throw new IllegalStateException(e);
		}
	}
}
