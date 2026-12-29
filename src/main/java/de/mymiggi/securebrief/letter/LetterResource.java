package de.mymiggi.securebrief.letter;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.jboss.resteasy.reactive.ResponseStatus;

import io.smallrye.common.annotation.Blocking;

import de.mymiggi.securebrief.ratelimit.CreateRateLimited;
import de.mymiggi.securebrief.ratelimit.ReadRateLimited;
import de.mymiggi.securebrief.turnstile.BotChecked;

@Path("/api/letters")
@Produces(MediaType.APPLICATION_JSON)
@Blocking
class LetterResource
{
	private static final String ACCESS_TOKEN = "X-Access-Token";
	private static final String MANAGE_TOKEN = "X-Manage-Token";

	private final LetterService service;
	private final LetterMetrics metrics;

	public LetterResource(LetterService service, LetterMetrics metrics)
	{
		this.service = service;
		this.metrics = metrics;
	}

	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@ResponseStatus(201)
	@CreateRateLimited
	@BotChecked
	public CreatedLetter create(@NotNull @Valid CreateLetterRequest request)
	{
		CreatedLetter created = service.create(request);
		metrics.letterCreated();
		return created;
	}

	@GET
	@Path("/{id}")
	@ReadRateLimited
	public LetterStatus status(UUID id)
	{
		return service.status(id);
	}

	@POST
	@Path("/{id}/open")
	@ReadRateLimited
	public OpenedLetter open(UUID id, @HeaderParam(ACCESS_TOKEN) String accessToken)
	{
		return service.open(id, accessToken);
	}

	@POST
	@Path("/{id}/read")
	@ReadRateLimited
	public void confirmRead(UUID id, @HeaderParam(ACCESS_TOKEN) String accessToken)
	{
		service.confirmRead(id, accessToken);
	}

	@GET
	@Path("/{id}/letter")
	@ReadRateLimited
	public OpenedLetter ownLetter(UUID id, @HeaderParam(MANAGE_TOKEN) String manageToken)
	{
		return service.ownLetter(id, manageToken);
	}

	@PUT
	@Path("/{id}")
	@Consumes(MediaType.APPLICATION_JSON)
	@ReadRateLimited
	public UpdatedLetter update(
		UUID id,
		@HeaderParam(MANAGE_TOKEN) String manageToken,
		@NotNull @Valid UpdateLetterRequest request)
	{
		return service.update(id, manageToken, request);
	}

	@DELETE
	@Path("/{id}")
	@ReadRateLimited
	public void delete(UUID id, @HeaderParam(MANAGE_TOKEN) String manageToken)
	{
		service.delete(id, manageToken);
	}
}
