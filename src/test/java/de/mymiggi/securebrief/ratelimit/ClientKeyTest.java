package de.mymiggi.securebrief.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class ClientKeyTest
{
	@Test
	void shouldNormalizeAddresses()
	{
		// when & then
		assertEquals("198.51.100.1", ClientKey.of("198.51.100.1"));
		assertEquals("198.51.100.1", ClientKey.of("::ffff:198.51.100.1"));
		assertEquals(ClientKey.of("2001:db8::1"), ClientKey.of("[2001:0db8:0:0:ffff::9]"));
		assertEquals(ClientKey.of("fe80::1%eth0"), ClientKey.of("fe80::2"));
		assertNotEquals(ClientKey.of("2001:db8:0:1::1"), ClientKey.of("2001:db8:0:2::1"));
	}

	@Test
	void shouldShareOneKeyForUnparsableAddresses()
	{
		// when & then
		assertEquals(ClientKey.of("unknown"), ClientKey.of("_hidden"));
		assertEquals(ClientKey.of("unknown"), ClientKey.of(null));
	}
}
