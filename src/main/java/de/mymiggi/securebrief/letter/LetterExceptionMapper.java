package de.mymiggi.securebrief.letter;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

class LetterExceptionMapper
{
	@ServerExceptionMapper
	public Response mapLetterException(LetterException exception)
	{
		return Response.status(exception.body().code().status())
			.type(MediaType.APPLICATION_JSON_TYPE)
			.entity(exception.body())
			.build();
	}
}
