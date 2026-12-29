package de.mymiggi.securebrief.page;

import io.quarkus.qute.i18n.Message;
import io.quarkus.qute.i18n.MessageBundle;

@MessageBundle
interface AppMessages
{

	@Message("Brief: a letter that waits")
	String siteTitle();

	@Message("Write a letter that is encrypted in your browser and opens when you choose.")
	String siteDescription();

	@Message("Three sealed envelopes in front of a snowy window")
	String sitePreviewAlt();

	@Message("Write something worth waiting for")
	String writeHeadline();

	@Message("Your letter is encrypted in your browser and stays sealed until the moment you choose. No account needed.")
	String writeIntro();

	@Message("For")
	String toLabel();

	@Message("Name")
	String toPlaceholder();

	@Message("Your letter")
	String textLabel();

	@Message("Start writing here …")
	String textPlaceholder();

	@Message("From")
	String fromLabel();

	@Message("Your name")
	String fromPlaceholder();

	@Message("Handwriting")
	String fontLegend();

	@Message("Paper")
	String paperLegend();

	@Message("Ink")
	String inkLegend();

	@Message("Writing size")
	String sizeLabel();

	@Message("Cream")
	String paperCream();

	@Message("Butter")
	String paperButter();

	@Message("Rose")
	String paperRose();

	@Message("Sage")
	String paperSage();

	@Message("Sky")
	String paperSky();

	@Message("Kraft")
	String paperKraft();

	@Message("Midnight blue")
	String inkNight();

	@Message("Sepia")
	String inkSepia();

	@Message("Burgundy")
	String inkWine();

	@Message("Forest green")
	String inkForest();

	@Message("Violet")
	String inkViolet();

	@Message("Opens on")
	String openAtLabel();

	@Message("Readable afterwards for")
	String retentionLabel();

	@Message("Delete after the first reading")
	String burnLabel();

	@Message("Seal letter")
	String sealButton();

	@Message("Sealing …")
	String sealing();

	@Message("Your letter is sealed")
	String sealedHeadline();

	@Message("It can be opened from")
	String sealedOpens();

	@Message("It can be opened right away.")
	String sealedOpensNow();

	@Message("Secret link")
	String linkLabel();

	@Message("The key is part of this link and we do not have it. If you lose the link, we cannot recover it. Anyone who has it can read the letter once it opens.")
	String linkHint();

	@Message("Copy link")
	String copyButton();

	@Message("Copied")
	String copied();

	@Message("Share")
	String shareButton();

	@Message("Withdraw letter")
	String withdrawButton();

	@Message("Only possible while this page stays open.")
	String withdrawHint();

	@Message("Delete this letter for good?")
	String withdrawConfirm();

	@Message("The letter has been deleted. The link no longer works.")
	String withdrawn();

	@Message("Write another letter")
	String anotherButton();

	@Message("How private is this?")
	String howTitle();

	@Message("Names and text are encrypted in your browser. The server only ever sees them encrypted and cannot read them.")
	String howEncrypted();

	@Message("The key is the part of the link after the # sign. Browsers never send that part to the server.")
	String howKey();

	@Message("The server enforces the opening date: it does not hand out the encrypted text before then.")
	String howTime();

	@Message("When you seal a letter, Cloudflare Turnstile checks that you are not a bot. Your browser loads a script from Cloudflare for that, and Cloudflare sees your IP address and details about your browser. We do not send it your letter or key, but as with our own code, you have to trust that script.")
	String howBotCheck();

	@Message("Cloudflare's Turnstile Privacy Addendum")
	String botCheckPrivacyLink();

	@Message("For nerds 🤓")
	String nerdTitle();

	@Message("Your browser rolls 16 random bytes. That is the whole secret, and it is all the link contains. The ID, the access token and both keys are derived from it with HKDF-SHA-256, one label per job:")
	String nerdIntro();

	@Message("Letter ID. The server files your letter under it.")
	String nerdId();

	@Message("Access token. Proves that you have the link.")
	String nerdAccess();

	@Message("Key for names and paper. Stays in the browser.")
	String nerdEnvelope();

	@Message("Key for the letter itself. Stays in the browser.")
	String nerdLetter();

	@Message("Envelope and letter are sealed separately with AES-256-GCM, each with a fresh 96-bit IV and its label as additional data. If a single bit changes, decryption fails.")
	String nerdSeal();

	@Message("Before that, the content is padded to a multiple of 1024 bytes. The server can only guess roughly how much you had to say.")
	String nerdPadding();

	@Message("Guessing the key? 128 bits at a trillion tries per second take about 400 million times the age of the universe on average. Losing the link is far more likely.")
	String nerdBruteForce();

	@Message("The catch: this code comes from our server, so you have to trust that it is the published one. And the opening date is a promise by the server, not mathematics.")
	String nerdTrust();

	@Message("This letter is open already and can no longer be changed.")
	String errorOpen();

	@Message("This letter is no longer here.")
	String errorGone();

	@Message("Your letters")
	String shelfLink();

	@Message("Remember in this browser")
	String rememberButton();

	@Message("Lets you edit or delete it later. The key is then stored on this device.")
	String rememberHint();

	@Message("Remembered in this browser:")
	String remembered();

	@Message("You can edit or delete it there. The key is stored on this device for that.")
	String rememberedHint();

	@Message("Do not remember")
	String forgetButton();

	@Message("This browser does not allow storing the letter.")
	String rememberFailed();

	@Message("Edit your letter")
	String editHeadline();

	@Message("The link stays the same. You can change the letter as long as it is sealed.")
	String editIntro();

	@Message("Seal again")
	String editSeal();

	@Message("Write a new letter")
	String shelfNew();

	@Message("Nothing here yet. Letters you seal are remembered in this browser.")
	String shelfEmpty();

	@Message("Still sealed")
	String shelfSealed();

	@Message("Click an envelope to edit the letter")
	String shelfEditHint();

	@Message("Readable now")
	String shelfOpen();

	@Message("No longer there")
	String shelfGone();

	@Message("This list exists only in this browser, including the keys. Anyone with access to this device can open the letters. Clearing your browser data removes the list too.")
	String shelfNote();

	@Message("Forget list")
	String shelfForget();

	@Message("Delete the list and its keys from this browser? The letters stay on the server until they expire, but you can no longer edit or delete them.")
	String shelfForgetConfirm();

	@Message("letter is waiting.")
	String shelfWaitingOne();

	@Message("letters are waiting.")
	String shelfWaitingMany();

	@Message("Next to open:")
	String shelfNext();

	@Message("Opens in")
	String shelfOpensIn();

	@Message("Readable for")
	String shelfReadableFor();

	@Message("Opens")
	String shelfOpensAt();

	@Message("Open since")
	String shelfOpenSince();

	@Message("Edit letter")
	String shelfEdit();

	@Message("Delete letter")
	String shelfDelete();

	@Message("Remove from list")
	String shelfRemove();

	@Message("The letter has been deleted.")
	String shelfDeleted();

	@Message("The letter has been updated. The link stays the same.")
	String shelfUpdated();

	@Message("Read and then deleted")
	String goneRead();

	@Message("Expired")
	String goneExpired();

	@Message("Deleted")
	String goneDeleted();

	@Message("Source code")
	String sourceLink();

	@Message("Your letter is still empty.")
	String errorEmpty();

	@Message("Please pick a valid date and time.")
	String errorDate();

	@Message("That date is too far in the future.")
	String errorDateFar();

	@Message("This letter is too long. Please shorten it a little.")
	String errorTooLarge();

	@Message("Characters left: %s")
	String lengthLeft();

	@Message("Characters over the limit: %s")
	String lengthOver();

	@Message("We could not confirm that you are not a bot. Try again, and check whether an ad blocker blocks challenges.cloudflare.com.")
	String errorBot();

	@Message("Too many requests from your connection. Try again in")
	String errorRate();

	@Message("That did not work. Check your connection and try again.")
	String errorGeneric();

	@Message("A letter for you")
	String letterTitle();

	@Message("Someone wrote you a letter, sealed and encrypted.")
	String letterDescription();

	@Message("An envelope with a red wax seal in front of a snowy window")
	String letterPreviewAlt();

	@Message("Fetching your letter …")
	String loading();

	@Message("For you")
	String forYou();

	@Message("For")
	String letterFor();

	@Message("from")
	String letterFrom();

	@Message("Sealed until")
	String sealedUntil();

	@Message("Your letter may be opened now.")
	String readyHint();

	@Message("This letter is deleted from the server once you have read it.")
	String burnHint();

	@Message("Break the seal")
	String breakSeal();

	@Message("Print")
	String printButton();

	@Message("Write a letter yourself")
	String replyButton();

	@Message("Readable until")
	String readableUntil();

	@Message("This letter has been deleted from the server. It disappears when you close this page.")
	String burned();

	@Message("The letter could not be deleted from the server. It stays readable until it expires.")
	String burnFailed();

	@Message("There is no letter here")
	String goneTitle();

	@Message("It has expired, has already been read, or the link is incomplete.")
	String goneText();

	@Message("The key does not fit")
	String keyTitle();

	@Message("Part of the link is missing or was changed. Ask the sender for the complete link.")
	String keyText();

	@Message("The letter could not be loaded")
	String errorTitle();

	@Message("Try again")
	String retryButton();

	@Message("This page needs JavaScript, because your letter is encrypted and decrypted in your browser.")
	String noScript();
}
