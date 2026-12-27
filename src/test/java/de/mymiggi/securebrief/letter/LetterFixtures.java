package de.mymiggi.securebrief.letter;

import static io.restassured.RestAssured.given;

import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;

public final class LetterFixtures
{
	static final String ACCESS_TOKEN = randomBlob(32);
	static final String ENVELOPE = randomBlob(1052);
	static final String LETTER = randomBlob(2076);

	private LetterFixtures()
	{
	}

	static String randomBlob(int bytes)
	{
		byte[] content = new byte[bytes];
		ThreadLocalRandom.current().nextBytes(content);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(content);
	}

	public static Map<String, Object> letterOpeningAt(Instant openAt)
	{
		Map<String, Object> body = new HashMap<>();
		body.put("id", UUID.randomUUID().toString());
		body.put("envelope", ENVELOPE);
		body.put("letter", LETTER);
		body.put("accessToken", ACCESS_TOKEN);
		body.put("openAt", openAt.toString());
		body.put("retentionDays", 30);
		body.put("burnAfterReading", false);
		return body;
	}

	static ValidatableResponse post(Map<String, Object> body)
	{
		return given()
			.contentType(ContentType.JSON)
			.body(body)
			.post("/api/letters")
			.then();
	}

	static ValidatableResponse open(String id, String accessToken)
	{
		return given()
			.header("X-Access-Token", accessToken)
			.post("/api/letters/{id}/open", id)
			.then();
	}

	static ValidatableResponse confirmRead(String id, String accessToken)
	{
		return given()
			.header("X-Access-Token", accessToken)
			.post("/api/letters/{id}/read", id)
			.then();
	}
}
