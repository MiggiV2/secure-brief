package de.mymiggi.securebrief.page;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkus.test.junit.QuarkusTest;

import javax.imageio.ImageIO;

@QuarkusTest
class PageResourceTest
{
	private static final String CSP = "default-src 'none'; script-src 'self'; style-src 'self'; font-src 'self'; connect-src 'self'; "
		+ "img-src 'self' data:; media-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'";
	private static final int WHATSAPP_IMAGE_LIMIT_BYTES = 300_000;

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

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"/  | de | Brief: ein Brief, der wartet | /media/preview-write.jpg",
		"/  | en | Brief: a letter that waits   | /media/preview-write.jpg",
		"/b | de | Ein Brief für dich           | /media/preview-letter.jpg",
		"/b | en | A letter for you             | /media/preview-letter.jpg"
	})
	void shouldOfferLinkPreviewWithAbsoluteImageUrl(String path, String language, String title, String image)
	{
		// when & then
		given().header("Accept-Language", language)
			.header("Host", "brief.example")
			.header("X-Forwarded-Proto", "https")
			.get(path)
			.then()
			.statusCode(200)
			.body(containsString("<meta property=\"og:title\" content=\"" + title + "\">"))
			.body(containsString("<meta property=\"og:image\" content=\"https://brief.example" + image + "\">"))
			.body(containsString("<meta name=\"twitter:card\" content=\"summary_large_image\">"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/media/preview-write.jpg", "/media/preview-letter.jpg" })
	void shouldServePreviewImageThatWhatsAppAccepts(String path) throws IOException
	{
		// when
		byte[] body = given().get(path)
			.then()
			.statusCode(200)
			.contentType("image/jpeg")
			.extract()
			.asByteArray();

		// then
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(body));
		assertEquals(1200, image.getWidth());
		assertEquals(630, image.getHeight());
		assertTrue(body.length < WHATSAPP_IMAGE_LIMIT_BYTES);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"de | Jemand hat dir einen Brief geschrieben, versiegelt und verschlüsselt.",
		"en | Someone wrote you a letter, sealed and encrypted."
	})
	void shouldDescribeLetterAsSealedAndEncryptedInLinkPreview(String language, String description)
	{
		// when & then
		given().header("Accept-Language", language).get("/b")
			.then()
			.statusCode(200)
			.body(containsString("<meta property=\"og:description\" content=\"" + description + "\">"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"de | Noch %s Zeichen     | %s Zeichen zu lang",
		"en | Characters left: %s | Characters over the limit: %s"
	})
	void shouldAnnounceLengthLimitInsteadOfCuttingPastedText(String language, String left, String over)
	{
		// when & then
		given().header("Accept-Language", language).get("/")
			.then()
			.statusCode(200)
			.body(containsString("<textarea id=\"text\" data-max-length=\"12000\""))
			.body(not(containsString("maxlength=\"12000\"")))
			.body(containsString("data-msg-length-left=\"" + left + "\""))
			.body(containsString("data-msg-length-over=\"" + over + "\""));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"de | In diesem Browser gemerkt: | Nicht merken",
		"en | Remembered in this browser: | Do not remember"
	})
	void shouldOfferToForgetLetterThatIsRememberedByDefault(String language, String remembered, String forget)
	{
		// when & then
		given().header("Accept-Language", language).get("/")
			.then()
			.statusCode(200)
			.body(containsString("<span id=\"remember-box\" hidden>"))
			.body(containsString(remembered))
			.body(containsString("<button class=\"quiet\" id=\"forget\" type=\"button\">" + forget + "</button>"));
	}

	@Test
	void shouldNotMentionBotCheckUnlessConfigured()
	{
		// when & then
		given().get("/").then().statusCode(200)
			.body(not(containsString("data-turnstile-site-key")))
			.body(not(containsStringIgnoringCase("cloudflare")));
	}

	@Test
	void shouldNotAdvertiseCanonicalUrlThatWouldDropTheKey()
	{
		// when & then
		given().get("/b").then().statusCode(200).body(not(containsString("og:url")));
	}
}
