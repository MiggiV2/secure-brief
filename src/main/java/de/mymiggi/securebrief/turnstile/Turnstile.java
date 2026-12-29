package de.mymiggi.securebrief.turnstile;

import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import io.quarkus.runtime.Startup;

@Startup
@ApplicationScoped
public class Turnstile
{
	public static final String ORIGIN = "https://challenges.cloudflare.com";

	private static final Logger LOG = Logger.getLogger(Turnstile.class);
	private static final int MAX_TOKEN_LENGTH = 2048;

	private final TurnstileClient client;
	private final TurnstileConfig config;

	Turnstile(@RestClient TurnstileClient client, TurnstileConfig config)
	{
		this.client = client;
		this.config = config;
		if (config.siteKey().isPresent() != config.secretKey().isPresent())
		{
			LOG.warn("Turnstile is off: it needs both brief.turnstile.site-key and brief.turnstile.secret-key");
		}
	}

	public Optional<String> activeSiteKey()
	{
		return config.secretKey().isPresent() ? config.siteKey() : Optional.empty();
	}

	boolean accepts(String token)
	{
		if (activeSiteKey().isEmpty())
		{
			return true;
		}
		if (token == null || token.isBlank() || token.length() > MAX_TOKEN_LENGTH)
		{
			return false;
		}
		return isConfirmed(token);
	}

	private boolean isConfirmed(String token)
	{
		try
		{
			TurnstileVerdict verdict = client.verify(config.secretKey().orElseThrow(), token);
			if (verdict.blamesSecret())
			{
				LOG.error("Cloudflare rejects brief.turnstile.secret-key, no letters can be created");
			}
			return verdict.success();
		}
		catch (ProcessingException | WebApplicationException e)
		{
			LOG.errorf("Turnstile token could not be verified: %s", e.getMessage());
			return false;
		}
	}
}
