package de.mymiggi.securebrief.turnstile;

import static de.mymiggi.securebrief.letter.LetterFixtures.letterOpeningAt;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;

@QuarkusTest
@TestProfile(TurnstileProfile.class)
class TurnstileTest
{
	private static final String CLOUDFLARE = "https://challenges.cloudflare.com";

	@Test
	void shouldCreateLetterForHumans()
	{
		// when & then
		create(from("198.51.100.1").header("X-Turnstile-Token", "human")).statusCode(201);
	}

	@Test
	void shouldRejectCreationWithoutToken()
	{
		// when & then
		create(from("198.51.100.2")).statusCode(403).body("code", equalTo("BOT_CHECK"));
	}

	@ParameterizedTest
	@CsvSource({ "bot, 198.51.100.3", "outage, 198.51.100.4", "garbage, 198.51.100.5" })
	void shouldRejectCreationWhenTokenIsNotConfirmed(String token, String client)
	{
		// when & then
		create(from(client).header("X-Turnstile-Token", token)).statusCode(403).body("code", equalTo("BOT_CHECK"));
	}

	@Test
	void shouldApplyRateLimitBeforeCheckingTheToken()
	{
		// given
		create(from("198.51.100.6")).statusCode(403);
		create(from("198.51.100.6")).statusCode(403);

		// when & then
		create(from("198.51.100.6")).statusCode(429);
	}

	@Test
	void shouldNotAskForTokenOnOtherCalls()
	{
		// when & then
		given().get("/api/letters/{id}", UUID.randomUUID()).then().statusCode(404);
		given().delete("/api/letters/{id}", UUID.randomUUID()).then().statusCode(404);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"de | Beim Versiegeln prüft Cloudflare Turnstile",
		"en | When you seal a letter, Cloudflare Turnstile checks"
	})
	void shouldOfferCheckOnWritingPageAndExplainIt(String language, String explanation)
	{
		// when & then
		given().header("Accept-Language", language).get("/")
			.then()
			.statusCode(200)
			.body(containsString("data-turnstile-site-key=\"test-site-key\""))
			.body(containsString(explanation))
			.body(containsString("data-msg-error-bot="))
			.body(containsString("https://www.cloudflare.com/turnstile-privacy-policy/"))
			.body(not(containsString("test-secret")))
			.header("Content-Security-Policy", containsString("script-src 'self' " + CLOUDFLARE + ";"))
			.header("Content-Security-Policy", containsString("frame-src " + CLOUDFLARE))
			.header("Content-Security-Policy", containsString("default-src 'none';"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/b", "/letters", "/js/api.js" })
	void shouldKeepCloudflareAwayFromAllOtherPages(String path)
	{
		// when & then
		given().get(path)
			.then()
			.statusCode(200)
			.header("Content-Security-Policy", not(containsString("cloudflare")));
	}

	private static RequestSpecification from(String client)
	{
		return given().header("X-Forwarded-For", client);
	}

	private static ValidatableResponse create(RequestSpecification request)
	{
		return request.contentType(ContentType.JSON).body(letterOpeningAt(Instant.now())).post("/api/letters").then();
	}
}
