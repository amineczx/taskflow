package com.amine.taskflow.common.position;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Ordering with decimal positions: an item is moved between two others by taking the middle of their
 * positions, so a single row is written. After some fifty moves into the very same gap the column
 * runs out of decimals, and only then are the siblings renumbered.
 */
public final class Positions {

    public static final BigDecimal STEP = BigDecimal.valueOf(1000);
    private static final int SCALE = 18;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private Positions() {
    }

    /** The position after the last item; {@code last} is null for an empty container. */
    public static BigDecimal after(BigDecimal last) {
        return last == null ? STEP : last.add(STEP);
    }

    /** Strictly between the two neighbours (either may be null), or empty if there is no room left. */
    public static Optional<BigDecimal> between(BigDecimal previous, BigDecimal next) {
        if (next == null) {
            return Optional.of(after(previous));
        }
        BigDecimal low = previous == null ? BigDecimal.ZERO : previous;
        BigDecimal middle = low.add(next).divide(TWO, SCALE, RoundingMode.DOWN);
        boolean fits = middle.compareTo(low) > 0 && middle.compareTo(next) < 0;
        return fits ? Optional.of(middle) : Optional.empty();
    }

    /**
     * Computes the position of an item inserted at {@code index} among {@code siblings} (ordered, the
     * moved item excluded), renumbering them first if their gap is exhausted.
     */
    public static <T> BigDecimal insertAt(List<T> siblings, int index, Function<T, BigDecimal> position,
            BiConsumer<T, BigDecimal> reposition) {
        BigDecimal previous = index == 0 ? null : position.apply(siblings.get(index - 1));
        BigDecimal next = index == siblings.size() ? null : position.apply(siblings.get(index));
        return between(previous, next).orElseGet(() -> {
            for (int i = 0; i < siblings.size(); i++) {
                reposition.accept(siblings.get(i), STEP.multiply(BigDecimal.valueOf(i < index ? i + 1 : i + 2)));
            }
            return STEP.multiply(BigDecimal.valueOf(index + 1));
        });
    }
}
