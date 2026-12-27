package de.mymiggi.securebrief.page;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class PageResourceTest
{
	private static final String CSP = "default-src 'none'; script-src 'self'; style-src 'self'; font-src 'self'; connect-src 'self'; "
		+ "img-src 'self' data:; media-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'";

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
		for (String path : new String[] { "/", "/b", "/letters" })
		{
			given().header("Accept-Language", acceptLanguage).get(path)
				.then()
				.statusCode(200)
				.contentType(containsString("text/html"))
				.header("Vary", containsString("Accept-Language"))
				.body(containsString("lang=\"" + expected + "\""));
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "/", "/b", "/letters", "/media/desk.webp", "/api/letters/unknown", "/js/api.js", "/missing" })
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
		given().get("/b").then().header("X-Robots-Tag", equalTo("noindex"));
		given().get("/letters").then().header("X-Robots-Tag", equalTo("noindex"));
		given().get("/api/letters/unknown").then().header("X-Robots-Tag", equalTo("noindex"));
		given().get("/").then().header("X-Robots-Tag", nullValue());
	}

	@Test
	void shouldRevalidateStaticScripts()
	{
		// when & then
		given().get("/js/api.js").then().statusCode(200).header("Cache-Control", equalTo("no-cache"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"de | Für Nerds",
		"en | For nerds"
	})
	void shouldExplainCryptographyForNerds(String language, String title)
	{
		// when & then
		given().header("Accept-Language", language).get("/")
			.then()
			.statusCode(200)
			.body(containsString(title))
			.body(containsString("HKDF-SHA-256"))
			.body(containsString("AES-256-GCM"))
			.body(containsString("secure-brief/v1/letter"));
	}
}
