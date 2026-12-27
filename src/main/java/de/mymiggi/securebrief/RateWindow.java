package de.mymiggi.securebrief;

import java.time.Instant;

record RateWindow(Instant endsAt, int calls)
{
}
