package de.mymiggi.securebrief.ratelimit;

import static de.mymiggi.securebrief.letter.LetterFixtures.letterOpeningAt;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;

import de.mymiggi.securebrief.time.MutableClock;

@QuarkusTest
@TestProfile(RateLimitProfile.class)
class RateLimitTest
{
	@Inject
	MutableClock clock;

	@AfterEach
	void reset()
	{
		clock.reset();
	}

	@Test
	void shouldLimitCreationPerClientUntilTheWindowEnds()
	{
		// given
		String client = "198.51.100.1";
		createFrom(client).statusCode(201);
		createFrom(client).statusCode(201);

		// when
		String retryAfter = createFrom(client)
			.statusCode(429)
			.header("Cache-Control", "no-store")
			.body("code", equalTo("RATE_LIMITED"))
			.extract().header("Retry-After");

		// then
		long seconds = Long.parseLong(retryAfter);
		assertTrue(seconds > 3500 && seconds <= 3600, retryAfter);
		createFrom("198.51.100.2").statusCode(201);
		readFrom(client).statusCode(404);
		clock.advance(Duration.ofHours(1));
		createFrom(client).statusCode(201);
	}

	@Test
	void shouldShareTheReadLimitAcrossAllLetterCalls()
	{
		// given
		String client = "198.51.100.10";
		String id = UUID.randomUUID().toString();

		// when
		readFrom(client).statusCode(404);
		given().header("X-Forwarded-For", client).post("/api/letters/{id}/open", id).then().statusCode(404);
		given().header("X-Forwarded-For", client).post("/api/letters/{id}/read", id).then().statusCode(404);

		// then
		given().header("X-Forwarded-For", client).delete("/api/letters/{id}", id).then().statusCode(429);
		given().header("X-Forwarded-For", client).post("/api/letters/{id}/open", id).then().statusCode(429);
		given().header("X-Forwarded-For", client).post("/api/letters/{id}/read", id).then().statusCode(429);
		readFrom(client).statusCode(429);
	}

	@Test
	void shouldGroupIpv6ClientsByPrefix()
	{
		// given
		createFrom("2001:db8:1:1::1").statusCode(201);
		createFrom("2001:db8:1:1:ffff::2").statusCode(201);

		// when & then
		createFrom("2001:db8:1:1::3").statusCode(429);
		createFrom("2001:db8:1:2::1").statusCode(201);
	}

	@Test
	void shouldUseTheAddressAppendedByTheProxy()
	{
		// given
		createFrom("203.0.113.1, 198.51.100.20").statusCode(201);
		createFrom("203.0.113.2, 198.51.100.20").statusCode(201);

		// when & then
		createFrom("203.0.113.3, 198.51.100.20").statusCode(429);
	}

	private static ValidatableResponse createFrom(String client)
	{
		return given()
			.header("X-Forwarded-For", client)
			.contentType(ContentType.JSON)
			.body(letterOpeningAt(Instant.now()))
			.post("/api/letters")
			.then();
	}

	private static ValidatableResponse readFrom(String client)
	{
		return given().header("X-Forwarded-For", client).get("/api/letters/{id}", UUID.randomUUID()).then();
	}
}
