package de.mymiggi.securebrief.ratelimit;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HexFormat;

final class ClientKey
{
	private static final String UNKNOWN = "unknown";
	private static final int IPV6_PREFIX_BYTES = 8;

	private ClientKey()
	{
	}

	static String of(String address)
	{
		if (address == null)
		{
			return UNKNOWN;
		}
		try
		{
			InetAddress parsed = InetAddress.ofLiteral(withoutZone(address));
			return parsed instanceof Inet6Address ? prefix(parsed) : parsed.getHostAddress();
		}
		catch (IllegalArgumentException _)
		{
			return UNKNOWN;
		}
	}

	private static String withoutZone(String address)
	{
		String literal = address.replace("[", "").replace("]", "");
		int zone = literal.indexOf('%');
		return zone < 0 ? literal : literal.substring(0, zone);
	}

	private static String prefix(InetAddress address)
	{
		return HexFormat.of().formatHex(Arrays.copyOf(address.getAddress(), IPV6_PREFIX_BYTES)) + "/64";
	}
}
