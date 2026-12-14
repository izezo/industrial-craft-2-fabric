package com.ic2port.core.energy;

/** Platform-neutral contract for a producer/consumer/storage tile. */
public interface EnergyNode {
    VoltageTier tier();

    /** Maximum packet this node accepts or emits in one transfer. */
    long packetLimit();

    /**
     * Maximum packet this node accepts in one transfer. Most nodes have the
     * same input and output limit; transformers override this because their
     * input and output voltage tiers differ.
     */
    default long inputPacketLimit() { return packetLimit(); }

    /** Maximum energy this node can currently accept in its internal buffer. */
    default long demand() { return inputPacketLimit(); }

    long offer(long requested);

    long accept(long offered);

    /** Returns energy to a source after a partial destination acceptance. */
    void refund(long amount);
}
