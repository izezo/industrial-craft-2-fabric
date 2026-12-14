package com.ic2port.core.energy;

/**
 * Deterministic one-hop transfer. Platform adapters decide when to call this
 * method; the core never reaches into Minecraft worlds or block entities.
 */
public final class EnergyTransfer {
    private EnergyTransfer() { }

    public static long transfer(EnergyNode source, EnergyNode target, long requested) {
        return transfer(source, target, requested, 0);
    }

    /**
     * Transfers one packet, burning {@code loss} EU in the cable between source
     * and target. The source emits up to the packet size, the cable consumes
     * the loss, and only the remainder reaches the destination. Loss is not
     * refunded; any amount the destination refuses is.
     */
    public static long transfer(EnergyNode source, EnergyNode target, long requested, long loss) {
        if (source == null || target == null) {
            throw new NullPointerException("source and target are required");
        }
        if (requested < 0) {
            throw new IllegalArgumentException("requested must not be negative");
        }
        if (loss < 0) {
            throw new IllegalArgumentException("loss must not be negative");
        }
        if (source == target || requested == 0) return 0;
        long sourceLimit = source.packetLimit();
        long targetLimit = target.inputPacketLimit();
        if (sourceLimit < 0 || targetLimit < 0) {
            throw new IllegalStateException("energy node reported a negative packet limit");
        }
        long packet = Math.min(requested, Math.min(sourceLimit, targetLimit));
        if (packet == 0) return 0;
        long offered = source.offer(packet);
        if (offered < 0) throw new IllegalStateException("energy node offered a negative amount");
        if (offered > packet) {
            source.refund(offered);
            throw new IllegalStateException("energy node offered more than the packet limit");
        }
        long burned = Math.min(offered, loss);
        long deliverable = offered - burned;
        if (deliverable == 0) {
            source.refund(offered);
            return 0;
        }
        long accepted = target.accept(deliverable);
        if (accepted < 0) {
            throw new IllegalStateException("energy node accepted a negative amount");
        }
        if (accepted > deliverable) {
            throw new IllegalStateException("energy node accepted more than the source offered");
        }
        if (accepted == 0) {
            // No energy actually delivered: refund full offered packet so idle full machines
            // do not drain generators/storages forever through cable losses.
            source.refund(offered);
            return 0;
        }
        if (accepted < deliverable) {
            // Nodes must not lose energy when a destination accepts less than
            // offered. Every node implements refund so this remains true for
            // generators, buffers and future network implementations.
            source.refund(deliverable - accepted);
        }
        return accepted;
    }
}
