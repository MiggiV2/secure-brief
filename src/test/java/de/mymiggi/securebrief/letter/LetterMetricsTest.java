package de.mymiggi.securebrief.letter;

import static de.mymiggi.securebrief.letter.LetterFixtures.letterOpeningAt;
import static de.mymiggi.securebrief.letter.LetterFixtures.post;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

import java.time.Instant;
import java.util.Map;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.ValidatableResponse;

@QuarkusTest
@TestProfile(FreshAppProfile.class)
class LetterMetricsTest
{
	@Inject
	LetterRepository repository;

	@AfterEach
	void reset()
	{
		QuarkusTransaction.requiringNew().run(repository::deleteAll);
	}

	@Test
	void shouldCountOnlyCreatedLettersStartingAtZero()
	{
		// given
		Map<String, Object> letter = letterOpeningAt(Instant.now());
		Map<String, Object> invalid = letterOpeningAt(Instant.now());
		invalid.put("accessToken", "short");
		metrics().body(containsString("brief_letter_creations_total 0.0\n"));

		// when
		post(letter).statusCode(201);
		post(letter).statusCode(409);
		post(invalid).statusCode(400);

		// then
		metrics()
			.body(containsString("brief_letter_creations_total 1.0\n"))
			.body(not(containsString("http_server_requests")))
			.body(not(containsString(letter.get("id").toString())));
	}

	private static ValidatableResponse metrics()
	{
		return given().accept("text/plain").get("/q/metrics").then().statusCode(200);
	}
}
