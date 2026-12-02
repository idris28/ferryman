package dev.ferryman.llm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Anthropic first-party API prices in US$ per million tokens (as of 2026-11).
 * Cache writes cost 1.25x input (5-minute cache), cache reads 0.05x input.
 *
 * <p>A model not in the table is priced like the most expensive one, so the budget never under-counts.
 */
public final class Pricing {

    record Price(BigDecimal input, BigDecimal output) {}

    private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000);
    private static final BigDecimal CACHE_WRITE = new BigDecimal("1.25");
    private static final BigDecimal CACHE_READ = new BigDecimal("0.05");

    private static final Map<String, Price> PRICES = new LinkedHashMap<>();

    static final Price MOST_EXPENSIVE = price("10.00", "50.00");

    static {
        PRICES.put("claude-fable-5-2", price("8.00", "40.00"));
        PRICES.put("claude-mythos-5-2", price("8.00", "40.00"));
        PRICES.put("claude-fable-5-1", price("10.00", "50.00"));
        PRICES.put("claude-fable-5", price("10.00", "50.00"));
        PRICES.put("claude-opus-5-5", price("4.00", "20.00"));
        PRICES.put("claude-opus-5", price("5.00", "25.00"));
        PRICES.put("claude-opus-4-8", price("5.00", "25.00"));
        PRICES.put("claude-opus-4-7", price("5.00", "25.00"));
        PRICES.put("claude-opus-4-6", price("5.00", "25.00"));
        PRICES.put("claude-sonnet-5-5", price("2.00", "10.00"));
        PRICES.put("claude-sonnet-5", price("2.00", "10.00"));
        PRICES.put("claude-sonnet-4-6", price("3.00", "15.00"));
        PRICES.put("claude-haiku-5-5", price("0.10", "0.50"));
        PRICES.put("claude-haiku-4-5", price("1.00", "5.00"));
    }

    private Pricing() {}

    /** What {@code usage} costs on {@code model}, rounded up to a millionth of a dollar. */
    public static BigDecimal cost(String model, TokenUsage usage) {
        Price price = priceOf(model);
        BigDecimal perToken = price.input();
        BigDecimal total = perToken.multiply(BigDecimal.valueOf(usage.input()))
                .add(perToken.multiply(CACHE_WRITE).multiply(BigDecimal.valueOf(usage.cacheWrite())))
                .add(perToken.multiply(CACHE_READ).multiply(BigDecimal.valueOf(usage.cacheRead())))
                .add(price.output().multiply(BigDecimal.valueOf(usage.output())));
        return total.divide(MILLION, 6, RoundingMode.UP);
    }

    /**
     * The most a call can cost: {@code inputTokens} at the input price and the full {@code maxOutputTokens} at
     * the output price. Used to check the budget before a call is made.
     */
    public static BigDecimal maxCost(String model, long inputTokens, long maxOutputTokens) {
        return cost(model, new TokenUsage(inputTokens, 0, 0, maxOutputTokens));
    }

    /** A cautious token estimate for text: about 3 characters per token (code and JSON run denser than prose). */
    public static long estimateTokens(String text) {
        return text.length() / 3 + 1;
    }

    /** Exact model id; current ids carry no date suffix. Anything else is priced like the most expensive model. */
    static Price priceOf(String model) {
        return PRICES.getOrDefault(model, MOST_EXPENSIVE);
    }

    private static Price price(String input, String output) {
        return new Price(new BigDecimal(input), new BigDecimal(output));
    }
}
