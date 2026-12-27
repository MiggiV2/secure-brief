package de.mymiggi.securebrief.i18n;

import io.quarkus.qute.i18n.Message;
import io.quarkus.qute.i18n.MessageBundle;

@MessageBundle
public interface AppMessages
{

	@Message("Brief: a letter that waits")
	String siteTitle();

	@Message("Write a letter that is encrypted in your browser and opens when you choose.")
	String siteDescription();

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

	@Message("The key is part of this link and we do not have it. Copy the link now: it cannot be recovered later. Anyone who has it can read the letter once it opens.")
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

	@Message("Names and text are encrypted in your browser. The server only stores data it cannot read.")
	String howEncrypted();

	@Message("The key is the part of the link after the # sign. Browsers never send that part to the server.")
	String howKey();

	@Message("The server enforces the opening date: it does not hand out the encrypted text before then.")
	String howTime();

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

	@Message("Too many requests from your connection. Try again in")
	String errorRate();

	@Message("That did not work. Check your connection and try again.")
	String errorGeneric();

	@Message("A letter for you")
	String letterTitle();

	@Message("Someone wrote you a sealed letter.")
	String letterDescription();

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

	@Message("This letter can be read only once and is deleted afterwards.")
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
