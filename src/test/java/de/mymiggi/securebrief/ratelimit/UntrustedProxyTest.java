package de.mymiggi.securebrief.ratelimit;

import static io.restassured.RestAssured.given;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;

@QuarkusTest
@TestProfile(UntrustedProxyProfile.class)
class UntrustedProxyTest
{
	@Test
	void shouldIgnoreForgedForwardedHeaderOfUntrustedPeer()
	{
		// given
		for (int call = 1; call <= 3; call++)
		{
			readWithForgedAddress("203.0.113." + call, 404);
		}

		// when & then
		readWithForgedAddress("203.0.113.4", 429);
	}

	private static void readWithForgedAddress(String address, int expectedStatus)
	{
		given().header("X-Forwarded-For", address).get("/api/letters/{id}", UUID.randomUUID())
			.then().statusCode(expectedStatus);
	}
}
