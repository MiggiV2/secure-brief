package de.mymiggi.securebrief.ratelimit;

import java.time.Instant;

record RateWindow(Instant endsAt, int calls)
{
}
