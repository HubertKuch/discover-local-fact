package dev.funnynews.api;

import java.time.Instant;

/** A fact in the language of the response. The order of facts in a response is their ranking. */
record FactView(long id, String text, String attribution, Instant validFrom, Instant validTo) {}
