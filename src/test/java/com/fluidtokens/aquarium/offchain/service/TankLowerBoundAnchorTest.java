package com.fluidtokens.aquarium.offchain.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * FAB-261: {@link ScheduledTransactionService#anchorSlot} — the slot the tank transaction's lower bound
 * and the cycle's due-check are anchored to. A node validates at its tip and refuses a lower bound past
 * it, so the anchor is the earlier of the wall clock and the last committed block; zero means no block
 * yet and leaves the wall clock in charge. The built transaction and the cycle's guard are exercised
 * through the production wiring in {@code TankProductionWiringTest}.
 */
class TankLowerBoundAnchorTest {

    private static final long WALL_CLOCK = 150_000_000L;

    @Test
    void aTipBehindTheWallClockIsTheAnchor() {
        assertEquals(WALL_CLOCK - 60, ScheduledTransactionService.anchorSlot(WALL_CLOCK, WALL_CLOCK - 60));
    }

    @Test
    void withNoCommittedBlockTheWallClockIsTheAnchor() {
        assertEquals(WALL_CLOCK, ScheduledTransactionService.anchorSlot(WALL_CLOCK, 0L),
                "zero is \"unknown\": anchoring at it would put the lower bound at the epoch");
        assertEquals(WALL_CLOCK, ScheduledTransactionService.anchorSlot(WALL_CLOCK, -1L));
    }

    @Test
    void aTipAheadOfTheWallClockNeverPushesTheAnchorForward() {
        assertEquals(WALL_CLOCK, ScheduledTransactionService.anchorSlot(WALL_CLOCK, WALL_CLOCK + 5),
                "a local clock running behind the chain must not move the bound later than it was");
    }

    @Test
    void aSlotBetweenTheTipAndTheWallClockLiesAfterTheAnchor() {
        long tip = WALL_CLOCK - 60;
        long between = tip + 10;
        assertTrue(between > ScheduledTransactionService.anchorSlot(WALL_CLOCK, tip),
                "with the tip behind the wall clock, a slot after the tip is after the anchor");
        assertTrue(between <= ScheduledTransactionService.anchorSlot(WALL_CLOCK, 0L),
                "while with no committed block the same slot is not after the anchor");
    }
}
