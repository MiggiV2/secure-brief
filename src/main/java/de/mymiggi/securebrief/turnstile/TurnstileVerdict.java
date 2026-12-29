package de.mymiggi.securebrief.turnstile;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
@JsonIgnoreProperties(ignoreUnknown = true)
record TurnstileVerdict(boolean success, @JsonProperty("error-codes") List<String> errorCodes)
{
	boolean blamesSecret()
	{
		return errorCodes != null && errorCodes.contains("invalid-input-secret");
	}
}
