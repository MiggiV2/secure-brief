package de.mymiggi.securebrief.letter;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityExistsException;
import jakarta.transaction.Transactional;

@ApplicationScoped
class LetterService
{
	private static final int IV_AND_TAG_BYTES = 28;

	private final LetterRepository repository;
	private final Tokens tokens;
	private final Clock clock;
	private final LetterConfig limits;

	public LetterService(LetterRepository repository, Tokens tokens, Clock clock, LetterConfig limits)
	{
		this.repository = repository;
		this.tokens = tokens;
		this.clock = clock;
		this.limits = limits;
	}

	@Transactional
	public CreatedLetter create(CreateLetterRequest request)
	{
		requireCiphertext("envelope", request.envelope());
		requireCiphertext("letter", request.letter());

		Instant now = clock.instant();
		requireOpenAtInRange(request.openAt(), now);

		String manageToken = tokens.generate();
		Letter letter = new Letter();
		letter.id = request.id();
		letter.envelope = request.envelope();
		letter.letter = request.letter();
		letter.accessTokenHash = tokens.hash(request.accessToken());
		letter.manageTokenHash = tokens.hash(manageToken);
		letter.openAt = request.openAt().truncatedTo(ChronoUnit.MILLIS);
		letter.expiresAt = expiresAt(letter.openAt, now, retentionDays(request.retentionDays()));
		letter.burnAfterReading = Boolean.TRUE.equals(request.burnAfterReading());
		insert(letter);
		return new CreatedLetter(letter.id, manageToken, letter.openAt, letter.expiresAt);
	}

	private void insert(Letter letter)
	{
		try
		{
			repository.persistAndFlush(letter);
		}
		catch (EntityExistsException _)
		{
			throw LetterException.alreadyExists();
		}
	}

	@Transactional
	public LetterStatus status(UUID id)
	{
		Instant now = clock.instant();
		Letter letter = find(id, now);
		LetterState state = letter.isOpenAt(now) ? LetterState.OPEN : LetterState.SEALED;
		return new LetterStatus(state, letter.openAt, letter.expiresAt, now, letter.burnAfterReading, letter.envelope);
	}

	@Transactional
	public OpenedLetter open(UUID id, String accessToken)
	{
		Instant now = clock.instant();
		Letter letter = findAccessible(id, accessToken, now);
		if (!letter.isOpenAt(now))
		{
			throw LetterException.sealedUntil(letter.openAt);
		}
		return new OpenedLetter(letter.letter);
	}

	@Transactional
	public void confirmRead(UUID id, String accessToken)
	{
		Instant now = clock.instant();
		Letter letter = findAccessible(id, accessToken, now);
		if (letter.burnAfterReading && letter.isOpenAt(now))
		{
			repository.deleteLetter(id);
		}
	}

	@Transactional
	public OpenedLetter ownLetter(UUID id, String manageToken)
	{
		Letter letter = find(id, clock.instant());
		requireOwner(letter, manageToken);
		return new OpenedLetter(letter.letter);
	}

	@Transactional
	public UpdatedLetter update(UUID id, String manageToken, UpdateLetterRequest request)
	{
		requireCiphertext("envelope", request.envelope());
		requireCiphertext("letter", request.letter());

		Instant now = clock.instant();
		requireOpenAtInRange(request.openAt(), now);
		int retentionDays = retentionDays(request.retentionDays());

		Letter letter = repository.findUnexpiredForUpdate(id, now).orElseThrow(LetterException::notFound);
		requireOwner(letter, manageToken);
		if (letter.isOpenAt(clock.instant()))
		{
			throw LetterException.alreadyOpen();
		}
		letter.envelope = request.envelope();
		letter.letter = request.letter();
		letter.openAt = request.openAt().truncatedTo(ChronoUnit.MILLIS);
		letter.expiresAt = expiresAt(letter.openAt, now, retentionDays);
		letter.burnAfterReading = Boolean.TRUE.equals(request.burnAfterReading());
		return new UpdatedLetter(letter.openAt, letter.expiresAt);
	}

	@Transactional
	public void delete(UUID id, String manageToken)
	{
		requireOwner(find(id, clock.instant()), manageToken);
		repository.deleteLetter(id);
	}

	private void requireOwner(Letter letter, String manageToken)
	{
		if (!tokens.matches(manageToken, letter.manageTokenHash))
		{
			throw LetterException.notFound();
		}
	}

	private Letter find(UUID id, Instant now)
	{
		return repository.findUnexpired(id, now).orElseThrow(LetterException::notFound);
	}

	private Letter findAccessible(UUID id, String accessToken, Instant now)
	{
		Letter letter = find(id, now);
		if (!tokens.matches(accessToken, letter.accessTokenHash))
		{
			throw LetterException.notFound();
		}
		return letter;
	}

	private void requireCiphertext(String field, String blob)
	{
		if (blob.length() * 3L / 4 > limits.maxCiphertextBytes())
		{
			throw LetterException.tooLarge();
		}
		if (blob.length() % 4 == 1 || Base64.getUrlDecoder().decode(blob).length <= IV_AND_TAG_BYTES)
		{
			throw LetterException.invalid(field + " is not a valid ciphertext");
		}
	}

	private void requireOpenAtInRange(Instant openAt, Instant now)
	{
		if (openAt.isBefore(Instant.EPOCH) || openAt.isAfter(now.plus(limits.maxOpenDelay())))
		{
			throw LetterException.invalid("openAt is out of range");
		}
	}

	private int retentionDays(Integer requested)
	{
		if (requested == null)
		{
			return limits.defaultRetentionDays();
		}
		if (requested > limits.maxRetentionDays())
		{
			throw LetterException.invalid("retentionDays must be at most " + limits.maxRetentionDays());
		}
		return requested;
	}

	private static Instant expiresAt(Instant openAt, Instant now, int retentionDays)
	{
		Instant start = openAt.isAfter(now) ? openAt : now.truncatedTo(ChronoUnit.MILLIS);
		return start.plus(Duration.ofDays(retentionDays));
	}
}
