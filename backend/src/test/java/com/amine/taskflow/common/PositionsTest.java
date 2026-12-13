package com.amine.taskflow.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.amine.taskflow.common.position.Positions;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PositionsTest {

    @Test
    void anItemGoesBetweenItsNeighbours() {
        assertThat(Positions.between(BigDecimal.ONE, BigDecimal.valueOf(2))).get().asString()
                .startsWith("1.5");
        assertThat(Positions.between(null, BigDecimal.ONE)).get().asString().startsWith("0.5");
        assertThat(Positions.between(BigDecimal.TEN, null)).contains(BigDecimal.TEN.add(Positions.STEP));
        assertThat(Positions.between(null, null)).contains(Positions.STEP);
    }

    @Test
    void noRoomIsLeftBetweenTwoAdjacentDecimals() {
        BigDecimal low = BigDecimal.ONE;
        BigDecimal high = low.add(BigDecimal.ONE.movePointLeft(18));

        assertThat(Positions.between(low, high)).isEmpty();
    }
}
