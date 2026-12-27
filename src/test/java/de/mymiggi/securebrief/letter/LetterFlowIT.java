package de.mymiggi.securebrief.letter;

import static de.mymiggi.securebrief.letter.LetterFixtures.ACCESS_TOKEN;
import static de.mymiggi.securebrief.letter.LetterFixtures.LETTER;
import static de.mymiggi.securebrief.letter.LetterFixtures.confirmRead;
import static de.mymiggi.securebrief.letter.LetterFixtures.letterOpeningAt;
import static de.mymiggi.securebrief.letter.LetterFixtures.open;
import static de.mymiggi.securebrief.letter.LetterFixtures.post;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

@QuarkusIntegrationTest
class LetterFlowIT
{
	@TestHTTPResource(value = "/metrics", management = true)
	URI metrics;

	@Test
	void shouldExposeCreatedLettersOnlyOnManagementPort()
	{
		// given
		post(letterOpeningAt(Instant.now())).statusCode(201);

		// when & then
		given().accept("text/plain").get(metrics).then().statusCode(200)
			.body(containsString("brief_letter_creations_total"));
		given().get("/q/metrics").then().statusCode(404);
	}

	@Test
	void shouldOpenAndBurnLetter()
	{
		// given
		Map<String, Object> body = letterOpeningAt(Instant.now());
		body.put("burnAfterReading", true);
		String id = post(body).statusCode(201).extract().path("id");

		// when & then
		open(id, ACCESS_TOKEN).statusCode(200).body("letter", equalTo(LETTER));
		confirmRead(id, ACCESS_TOKEN).statusCode(204);
		open(id, ACCESS_TOKEN).statusCode(404).body("code", equalTo("NOT_FOUND"));
	}

	@Test
	void shouldKeepFutureLetterSealed()
	{
		// given
		String id = post(letterOpeningAt(Instant.now().plus(Duration.ofDays(1)))).statusCode(201).extract().path("id");

		// when & then
		open(id, ACCESS_TOKEN).statusCode(403).body("code", equalTo("SEALED"));
	}

	@Test
	void shouldRejectInvalidLetter()
	{
		// given
		Map<String, Object> body = letterOpeningAt(Instant.now());
		body.put("accessToken", "short");

		// when & then
		post(body).statusCode(400).body("code", equalTo("VALIDATION"));
	}

	@Test
	void shouldRenderPagesInBothLanguages()
	{
		// when & then
		given().header("Accept-Language", "de").get("/").then().statusCode(200).body(containsString("lang=\"de\""));
		given().header("Accept-Language", "en").get("/b").then().statusCode(200)
			.header("Strict-Transport-Security", startsWith("max-age="))
			.body(containsString("lang=\"en\""));
	}
}
