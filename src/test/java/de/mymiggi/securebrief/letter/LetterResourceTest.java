package de.mymiggi.securebrief.letter;

import static de.mymiggi.securebrief.letter.LetterFixtures.ACCESS_TOKEN;
import static de.mymiggi.securebrief.letter.LetterFixtures.ENVELOPE;
import static de.mymiggi.securebrief.letter.LetterFixtures.LETTER;
import static de.mymiggi.securebrief.letter.LetterFixtures.confirmRead;
import static de.mymiggi.securebrief.letter.LetterFixtures.letterOpeningAt;
import static de.mymiggi.securebrief.letter.LetterFixtures.open;
import static de.mymiggi.securebrief.letter.LetterFixtures.post;
import static de.mymiggi.securebrief.letter.LetterFixtures.randomBlob;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;

import de.mymiggi.securebrief.time.MutableClock;

@QuarkusTest
class LetterResourceTest
{
	@Inject
	LetterRepository repository;

	@Inject
	MutableClock clock;

	@Inject
	ExpiredLetterCleanup cleanup;

	@AfterEach
	void reset()
	{
		clock.reset();
		QuarkusTransaction.requiringNew().run(repository::deleteAll);
	}

	@Test
	void shouldCreateLetterThatExpiresAfterRetentionCountedFromOpening()
	{
		// given
		Instant openAt = inOneHour();

		// when
		JsonPath created = post(letterOpeningAt(openAt)).statusCode(201).extract().jsonPath();

		// then
		assertEquals(openAt, Instant.parse(created.getString("openAt")));
		assertEquals(openAt.plus(30, ChronoUnit.DAYS), Instant.parse(created.getString("expiresAt")));
		assertEquals(32, Base64.getUrlDecoder().decode(created.getString("manageToken")).length);
	}

	@Test
	void shouldKeepTheIdChosenByTheBrowser()
	{
		// given
		Map<String, Object> body = letterOpeningAt(Instant.now());

		// when & then
		post(body).statusCode(201).body("id", equalTo(body.get("id")));
	}

	@Test
	void shouldNeverOverwriteAnExistingLetter()
	{
		// given
		Map<String, Object> original = letterOpeningAt(Instant.now());
		String id = post(original).statusCode(201).extract().path("id");
		Map<String, Object> intruder = letterOpeningAt(Instant.now());
		intruder.put("id", id);
		intruder.put("letter", LetterFixtures.randomBlob(2076));

		// when
		post(intruder).statusCode(409).body("code", equalTo("CONFLICT"));

		// then
		open(id, ACCESS_TOKEN).statusCode(200).body("letter", equalTo(LETTER));
	}

	@Test
	void shouldCountRetentionFromNowWhenOpeningLiesInThePast()
	{
		// given
		Instant before = Instant.now();
		Instant openAt = before.minus(100, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

		// when
		JsonPath created = post(letterOpeningAt(openAt)).statusCode(201).extract().jsonPath();

		// then
		assertEquals(openAt, Instant.parse(created.getString("openAt")));
		Duration retention = Duration.between(before, Instant.parse(created.getString("expiresAt")));
		assertEquals(30, retention.plusSeconds(1).toDays());
	}

	@Test
	void shouldApplyDefaultsForOptionalFields()
	{
		// given
		Instant openAt = inOneHour();
		Map<String, Object> body = letterOpeningAt(openAt);
		body.remove("retentionDays");
		body.remove("burnAfterReading");

		// when
		JsonPath created = post(body).statusCode(201).extract().jsonPath();

		// then
		assertEquals(openAt.plus(14, ChronoUnit.DAYS), Instant.parse(created.getString("expiresAt")));
		given().get("/api/letters/{id}", created.getString("id"))
			.then().statusCode(200).body("burnAfterReading", equalTo(false));
	}

	@Test
	void shouldStoreOnlyHashesOfTokens() throws Exception
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		UUID id = UUID.fromString(created.getString("id"));

		// when
		Letter stored = QuarkusTransaction.requiringNew().call(() -> repository.findById(id));

		// then
		assertArrayEquals(sha256(ACCESS_TOKEN), stored.accessTokenHash);
		assertArrayEquals(sha256(created.getString("manageToken")), stored.manageTokenHash);
	}

	@Test
	void shouldNeverDeliverLetterCiphertextBeforeOpening()
	{
		// given
		Instant openAt = inOneHour();
		String id = create(openAt);

		// when & then
		given().get("/api/letters/{id}", id)
			.then()
			.statusCode(200)
			.header("Cache-Control", "no-store")
			.body("state", equalTo("SEALED"))
			.body("envelope", equalTo(ENVELOPE))
			.body("openAt", equalTo(openAt.toString()))
			.body("expiresAt", notNullValue())
			.body("serverTime", notNullValue())
			.body(not(containsString(LETTER)));
		open(id, ACCESS_TOKEN)
			.statusCode(403)
			.header("Cache-Control", "no-store")
			.body("code", equalTo("SEALED"))
			.body("message", notNullValue())
			.body("openAt", equalTo(openAt.toString()))
			.body(not(containsString(LETTER)));
	}

	@Test
	void shouldDeliverLetterOnceOpeningTimeIsReached()
	{
		// given
		String id = create(inOneHour());
		clock.advance(Duration.ofHours(1));

		// when & then
		given().get("/api/letters/{id}", id)
			.then()
			.statusCode(200)
			.body("state", equalTo("OPEN"))
			.body(not(containsString(LETTER)));
		open(id, ACCESS_TOKEN).statusCode(200).body("letter", equalTo(LETTER));
		open(id, ACCESS_TOKEN).statusCode(200).body("letter", equalTo(LETTER));
	}

	@Test
	void shouldAnswerIdenticallyForUnknownExpiredAndWrongToken()
	{
		// given
		String sealed = create(inOneHour());
		String unknown = UUID.randomUUID().toString();

		// when
		String wrongToken = open(sealed, randomBlob(32)).statusCode(404).extract().asString();
		String malformedToken = open(sealed, "%%%").statusCode(404).extract().asString();
		String missingToken = given().post("/api/letters/{id}/open", sealed)
			.then().statusCode(404).extract().asString();
		String unknownLetter = open(unknown, ACCESS_TOKEN).statusCode(404).extract().asString();
		String malformedId = open("not-a-uuid", ACCESS_TOKEN).statusCode(404).extract().asString();
		clock.advance(Duration.ofDays(31));
		String expired = open(sealed, ACCESS_TOKEN).statusCode(404).extract().asString();
		String expiredStatus = given().get("/api/letters/{id}", sealed)
			.then().statusCode(404).extract().asString();

		// then
		assertEquals("NOT_FOUND", JsonPath.from(unknownLetter).getString("code"));
		assertNull(JsonPath.from(unknownLetter).getString("openAt"));
		Stream.of(wrongToken, malformedToken, missingToken, malformedId, expired, expiredStatus)
			.forEach(body -> assertEquals(unknownLetter, body));
	}

	@Test
	void shouldBurnLetterOnlyAfterConfirmedReading()
	{
		// given
		Map<String, Object> body = letterOpeningAt(inOneHour());
		body.put("burnAfterReading", true);
		String id = post(body).statusCode(201).extract().path("id");

		// when & then
		confirmRead(id, ACCESS_TOKEN).statusCode(204);
		clock.advance(Duration.ofHours(1));
		open(id, ACCESS_TOKEN).statusCode(200);
		confirmRead(id, randomBlob(32)).statusCode(404);
		open(id, ACCESS_TOKEN).statusCode(200);
		confirmRead(id, ACCESS_TOKEN).statusCode(204);
		open(id, ACCESS_TOKEN).statusCode(404).body("code", equalTo("NOT_FOUND"));
	}

	@Test
	void shouldKeepLetterAfterReadingWhenBurningIsDisabled()
	{
		// given
		String id = create(Instant.now());

		// when
		confirmRead(id, ACCESS_TOKEN).statusCode(204);

		// then
		open(id, ACCESS_TOKEN).statusCode(200);
	}

	@Test
	void shouldDeleteLetterOnlyWithManageToken()
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		String id = created.getString("id");

		// when & then
		given().header("X-Manage-Token", ACCESS_TOKEN).delete("/api/letters/{id}", id).then().statusCode(404);
		given().delete("/api/letters/{id}", id).then().statusCode(404);
		given().get("/api/letters/{id}", id).then().statusCode(200);
		given().header("X-Manage-Token", created.getString("manageToken")).delete("/api/letters/{id}", id)
			.then().statusCode(204);
		given().get("/api/letters/{id}", id).then().statusCode(404);
	}

	@Test
	void shouldReplaceSealedLetterForItsAuthor()
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		String id = created.getString("id");
		Instant openAt = inOneHour().plus(1, ChronoUnit.HOURS);
		Map<String, Object> changes = changesOpeningAt(openAt);

		// when
		replace(id, created.getString("manageToken"), changes)
			.statusCode(200)
			.body("openAt", equalTo(openAt.toString()))
			.body("expiresAt", equalTo(openAt.plus(7, ChronoUnit.DAYS).toString()));

		// then
		open(id, ACCESS_TOKEN).statusCode(403);
		given().get("/api/letters/{id}", id).then()
			.body("envelope", equalTo(changes.get("envelope")))
			.body("burnAfterReading", equalTo(true));
		clock.advance(Duration.ofHours(2));
		open(id, ACCESS_TOKEN).statusCode(200).body("letter", equalTo(changes.get("letter")));
	}

	@Test
	void shouldReplaceLetterOnlyWithManageToken()
	{
		// given
		String id = create(inOneHour());
		Map<String, Object> changes = changesOpeningAt(Instant.now());

		// when & then
		replace(id, ACCESS_TOKEN, changes).statusCode(404).body("code", equalTo("NOT_FOUND"));
		replace(id, "", changes).statusCode(404);
		replace(UUID.randomUUID().toString(), randomBlob(32), changes).statusCode(404);
		open(id, ACCESS_TOKEN).statusCode(403);
	}

	@Test
	void shouldHideExpiredLetterFromItsAuthor()
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		String id = created.getString("id");
		String manageToken = created.getString("manageToken");
		clock.advance(Duration.ofDays(31));

		// when & then
		given().header("X-Manage-Token", manageToken).get("/api/letters/{id}/letter", id)
			.then().statusCode(404).body("code", equalTo("NOT_FOUND"));
		replace(id, manageToken, changesOpeningAt(inOneHour().plus(40, ChronoUnit.DAYS)))
			.statusCode(404).body("code", equalTo("NOT_FOUND"));
	}

	@Test
	void shouldNotReplaceLetterThatIsAlreadyOpen()
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		String id = created.getString("id");
		clock.advance(Duration.ofHours(1));

		// when
		replace(id, created.getString("manageToken"), changesOpeningAt(inOneHour().plus(1, ChronoUnit.DAYS)))
			.statusCode(409).body("code", equalTo("CONFLICT"));

		// then
		open(id, ACCESS_TOKEN).statusCode(200).body("letter", equalTo(LETTER));
	}

	static Stream<Arguments> invalidChanges()
	{
		return invalidFields().filter(arguments -> !Set.of("id", "accessToken").contains(arguments.get()[0]));
	}

	@ParameterizedTest
	@MethodSource("invalidChanges")
	void shouldRejectInvalidReplacement(String field, Object value)
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		Map<String, Object> changes = changesOpeningAt(inOneHour());
		changes.put(field, value);

		// when & then
		replace(created.getString("id"), created.getString("manageToken"), changes)
			.statusCode(400).body("code", equalTo("VALIDATION"));
	}

	@Test
	void shouldRejectReplacementAboveTheLimit()
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		Map<String, Object> changes = changesOpeningAt(inOneHour());
		changes.put("letter", randomBlob(65537));

		// when & then
		replace(created.getString("id"), created.getString("manageToken"), changes).statusCode(413);
	}

	@Test
	void shouldDeliverSealedCiphertextOnlyToItsAuthor()
	{
		// given
		JsonPath created = post(letterOpeningAt(inOneHour())).statusCode(201).extract().jsonPath();
		String id = created.getString("id");

		// when & then
		given().header("X-Manage-Token", created.getString("manageToken")).get("/api/letters/{id}/letter", id)
			.then().statusCode(200).header("Cache-Control", "no-store").body("letter", equalTo(LETTER));
		given().header("X-Manage-Token", ACCESS_TOKEN).get("/api/letters/{id}/letter", id)
			.then().statusCode(404).body(not(containsString(LETTER)));
		given().header("X-Access-Token", ACCESS_TOKEN).get("/api/letters/{id}/letter", id)
			.then().statusCode(404).body(not(containsString(LETTER)));
	}

	static Stream<Arguments> invalidFields()
	{
		return Stream.of(
			Arguments.of("id", null),
			Arguments.of("id", "not-a-uuid"),
			Arguments.of("envelope", null),
			Arguments.of("envelope", ""),
			Arguments.of("envelope", "abc=" + randomBlob(60)),
			Arguments.of("envelope", randomBlob(27)),
			Arguments.of("letter", null),
			Arguments.of("letter", "++//" + randomBlob(60)),
			Arguments.of("letter", "A".repeat(65)),
			Arguments.of("accessToken", null),
			Arguments.of("accessToken", randomBlob(31)),
			Arguments.of("accessToken", randomBlob(33)),
			Arguments.of("openAt", null),
			Arguments.of("openAt", "tomorrow"),
			Arguments.of("openAt", Instant.now().plus(3651, ChronoUnit.DAYS).toString()),
			Arguments.of("openAt", Instant.MAX.toString()),
			Arguments.of("openAt", Instant.MIN.toString()),
			Arguments.of("retentionDays", 0),
			Arguments.of("retentionDays", 366),
			Arguments.of("retentionDays", "many"));
	}

	@ParameterizedTest
	@MethodSource("invalidFields")
	void shouldRejectInvalidField(String field, Object value)
	{
		// given
		Map<String, Object> body = letterOpeningAt(inOneHour());
		body.put(field, value);

		// when & then
		post(body)
			.statusCode(400)
			.header("Cache-Control", "no-store")
			.body("code", equalTo("VALIDATION"))
			.body("message", notNullValue());
		assertEquals(0, countLetters());
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "null", "{", "[]", "\"text\"" })
	void shouldRejectMalformedBody(String body)
	{
		// when & then
		given().contentType(ContentType.JSON).body(body).post("/api/letters")
			.then().statusCode(400).body("code", equalTo("VALIDATION"));
	}

	@Test
	void shouldAnswerUnsupportedRequestsWithErrorBody()
	{
		// when & then
		given().contentType(ContentType.TEXT).body("x").post("/api/letters")
			.then().statusCode(415).body("code", equalTo("VALIDATION"));
		given().put("/api/letters")
			.then().statusCode(405).body("code", equalTo("VALIDATION"));
	}

	@Test
	void shouldAcceptCiphertextUpToTheLimit()
	{
		// given
		Map<String, Object> body = letterOpeningAt(inOneHour());
		body.put("envelope", randomBlob(65536));
		body.put("letter", randomBlob(65536));

		// when & then
		post(body).statusCode(201);
	}

	@ParameterizedTest
	@ValueSource(strings = { "envelope", "letter" })
	void shouldRejectCiphertextAboveTheLimit(String field)
	{
		// given
		Map<String, Object> body = letterOpeningAt(inOneHour());
		body.put(field, randomBlob(65537));

		// when & then
		post(body).statusCode(413).body("code", equalTo("TOO_LARGE"));
	}

	@Test
	void shouldRejectBodyAboveTheHttpLimitWithErrorBody()
	{
		// given
		Map<String, Object> body = letterOpeningAt(inOneHour());
		body.put("letter", randomBlob(400_000));

		// when & then
		post(body)
			.statusCode(413)
			.header("Cache-Control", "no-store")
			.header("X-Content-Type-Options", "nosniff")
			.body("code", equalTo("TOO_LARGE"));
	}

	@Test
	void shouldRejectChunkedBodyAboveTheHttpLimit() throws Exception
	{
		// given
		byte[] body = ("{\"letter\":\"" + randomBlob(400_000) + "\"}").getBytes(StandardCharsets.UTF_8);
		HttpRequest request = HttpRequest.newBuilder(URI.create(RestAssured.baseURI + ":" + RestAssured.port + "/api/letters"))
			.version(HttpClient.Version.HTTP_1_1)
			.header("Content-Type", "application/json")
			.POST(BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(body)))
			.build();

		// when
		HttpResponse<Void> response;
		try (HttpClient client = HttpClient.newHttpClient())
		{
			response = client.send(request, BodyHandlers.discarding());
		}

		// then
		assertEquals(413, response.statusCode());
	}

	@Test
	void shouldRemoveExpiredLettersOnCleanup()
	{
		// given
		create(Instant.now());
		create(Instant.now().plus(20, ChronoUnit.DAYS));
		clock.advance(Duration.ofDays(31));

		// when
		cleanup.deleteExpired();

		// then
		assertEquals(1, countLetters());
	}

	private static Map<String, Object> changesOpeningAt(Instant openAt)
	{
		Map<String, Object> changes = new HashMap<>();
		changes.put("envelope", randomBlob(1052));
		changes.put("letter", randomBlob(2076));
		changes.put("openAt", openAt.toString());
		changes.put("retentionDays", 7);
		changes.put("burnAfterReading", true);
		return changes;
	}

	private static ValidatableResponse replace(String id, String manageToken, Map<String, Object> changes)
	{
		return given().contentType(ContentType.JSON).header("X-Manage-Token", manageToken).body(changes)
			.put("/api/letters/{id}", id).then();
	}

	private long countLetters()
	{
		return QuarkusTransaction.requiringNew().call(repository::count);
	}

	private static String create(Instant openAt)
	{
		return post(letterOpeningAt(openAt)).statusCode(201).extract().path("id");
	}

	private static Instant inOneHour()
	{
		return Instant.now().plus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
	}

	private static byte[] sha256(String token) throws Exception
	{
		return MessageDigest.getInstance("SHA-256").digest(Base64.getUrlDecoder().decode(token));
	}
}
