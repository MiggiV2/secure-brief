package de.mymiggi.securebrief.turnstile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

public class FakeSiteverify implements QuarkusTestResourceLifecycleManager
{
	private HttpServer server;

	@Override
	public Map<String, String> start()
	{
		try
		{
			server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}
		server.createContext("/turnstile/v0/siteverify", FakeSiteverify::answer);
		server.start();
		return Map.of("quarkus.rest-client.turnstile.url", "http://localhost:" + server.getAddress().getPort());
	}

	@Override
	public void stop()
	{
		if (server != null)
		{
			server.stop(0);
		}
	}

	private static void answer(HttpExchange exchange) throws IOException
	{
		String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
		Set<String> fields = Set.of(form.split("&"));
		if (fields.contains("response=outage"))
		{
			respond(exchange, 500, "{}");
		}
		else if (fields.contains("response=garbage"))
		{
			respond(exchange, 200, "<html></html>");
		}
		else if (fields.equals(Set.of("secret=test-secret", "response=human")))
		{
			respond(exchange, 200, """
				{"success": true, "error-codes": [], "hostname": "brief.example", "action": "create-letter"}""");
		}
		else
		{
			respond(exchange, 200, """
				{"success": false, "error-codes": ["invalid-input-response"]}""");
		}
	}

	private static void respond(HttpExchange exchange, int status, String body) throws IOException
	{
		byte[] content = body.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/json");
		exchange.sendResponseHeaders(status, content.length);
		exchange.getResponseBody().write(content);
		exchange.close();
	}
}
