package dev.funnynews.fact;

/**
 * @param written facts added or changed, unchanged ones are not counted
 * @param deleted facts the module no longer returns
 */
public record ReplaceResult(int written, int deleted) {}
