package de.mymiggi.securebrief;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class PageResourceTest
{
	private static final String CSP = "default-src 'none'; script-src 'self'; style-src 'self'; font-src 'self'; connect-src 'self'; "
		+ "img-src 'self' data:; base-uri 'none'; form-action 'none'; frame-ancestors 'none'";

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"de-DE,de;q=0.9,en;q=0.8 | de",
		"en-US,en;q=0.9,de;q=0.8 | en",
		"de;q=0.5,en;q=0.9       | en",
		"fr-FR,de;q=0.4          | de",
		"fr                      | en",
		"*                       | en",
		"german!                 | en"
	})
	void shouldNegotiateLanguage(String acceptLanguage, String expected)
	{
		// when & then
		for (String path : new String[] { "/", "/b/" + UUID.randomUUID() })
		{
			given().header("Accept-Language", acceptLanguage).get(path)
				.then()
				.statusCode(200)
				.contentType(containsString("text/html"))
				.header("Vary", containsString("Accept-Language"))
				.body(containsString("lang=\"" + expected + "\""));
		}
	}

	@Test
	void shouldRenderLetterPageIndependentlyOfTheId()
	{
		// when
		String first = given().get("/b/{id}", UUID.randomUUID()).then().statusCode(200).extract().asString();
		String second = given().get("/b/{id}", "anything").then().statusCode(200).extract().asString();

		// then
		assertEquals(first, second);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/", "/b/anything", "/api/letters/unknown", "/js/api.js", "/missing" })
	void shouldSendSecurityHeadersOnEveryResponse(String path)
	{
		// when & then
		given().get(path)
			.then()
			.header("Content-Security-Policy", equalTo(CSP))
			.header("Referrer-Policy", equalTo("no-referrer"))
			.header("X-Content-Type-Options", equalTo("nosniff"));
	}

	@Test
	void shouldKeepLettersOutOfSearchEngines()
	{
		// when & then
		given().get("/b/anything").then().header("X-Robots-Tag", equalTo("noindex"));
		given().get("/api/letters/unknown").then().header("X-Robots-Tag", equalTo("noindex"));
		given().get("/").then().header("X-Robots-Tag", nullValue());
	}

	@Test
	void shouldRevalidateStaticScripts()
	{
		// when & then
		given().get("/js/api.js").then().statusCode(200).header("Cache-Control", equalTo("no-cache"));
	}
}
