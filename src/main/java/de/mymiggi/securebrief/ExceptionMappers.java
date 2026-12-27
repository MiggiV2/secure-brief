package de.mymiggi.securebrief;

import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import tools.jackson.databind.exc.MismatchedInputException;

public class ExceptionMappers
{
	private static final Logger LOG = Logger.getLogger(ExceptionMappers.class);

	@ServerExceptionMapper
	public Response mapLetterException(LetterException exception)
	{
		return toResponse(exception.body().code().status(), exception.body());
	}

	@ServerExceptionMapper
	public Response mapConstraintViolation(ConstraintViolationException exception)
	{
		String message = exception.getConstraintViolations().stream()
			.map(violation -> lastSegment(violation.getPropertyPath().toString()) + " " + violation.getMessage())
			.sorted()
			.collect(Collectors.joining(", "));
		return toResponse(400, new ErrorBody(ErrorCode.VALIDATION, message));
	}

	@ServerExceptionMapper
	public Response mapMismatchedInput(MismatchedInputException exception)
	{
		return toResponse(400, new ErrorBody(ErrorCode.VALIDATION, "Malformed request body"));
	}

	@ServerExceptionMapper
	public Response mapWebApplicationException(WebApplicationException exception)
	{
		int status = exception.getResponse().getStatus();
		ErrorCode code = ErrorCode.ofStatus(status);
		if (code == ErrorCode.NOT_FOUND)
		{
			return mapLetterException(LetterException.notFound());
		}
		return toResponse(status, new ErrorBody(code, exception.getResponse().getStatusInfo().getReasonPhrase()));
	}

	@ServerExceptionMapper
	public Response mapUnexpected(Exception exception)
	{
		LOG.error("Unexpected error", exception);
		return toResponse(500, new ErrorBody(ErrorCode.INTERNAL, "Internal error"));
	}

	private static String lastSegment(String path)
	{
		return path.substring(path.lastIndexOf('.') + 1);
	}

	private static Response toResponse(int status, ErrorBody body)
	{
		return Response.status(status).type(MediaType.APPLICATION_JSON_TYPE).entity(body).build();
	}
}
