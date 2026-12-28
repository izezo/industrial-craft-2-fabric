package com.ic2port.core.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;

import java.util.List;

/** Reactor as an energy producer: buffers EU and exposes the reactor state. */
public final class ReactorNode implements EnergyNode {
    private final ReactorState state;
    private VoltageTier tier;
    private final long bufferCapacity;
    private long stored;
    private java.util.function.LongSupplier tickSource;
    private long lastOfferTick = Long.MIN_VALUE;
    private long offeredThisTick;

    public ReactorNode(ReactorState state, VoltageTier tier, long bufferCapacity) {
        if (state == null || tier == null) throw new NullPointerException("state and tier are required");
        if (bufferCapacity <= 0) throw new IllegalArgumentException("buffer must be positive");
        this.state = state;
        this.tier = tier;
        this.bufferCapacity = bufferCapacity;
    }

    public ReactorState state() { return state; }
    public long stored() { return stored; }
    public long bufferCapacity() { return bufferCapacity; }

    /** Ticks the reactor and stores its output. Returns the EU added to the buffer. */
    public long tick(boolean coolingAvailable) {
        return tick(coolingAvailable, 1.0);
    }

    /** Ticks the reactor with a configured EU multiplier and stores its output. */
    public long tick(boolean coolingAvailable, double euMultiplier) {
        long raw = state.tick(coolingAvailable);
        long produced = euMultiplier == 1.0 ? raw : Math.max(0L, Math.round(raw * Math.max(0.0, euMultiplier)));
        long accepted = Math.min(produced, bufferCapacity - stored);
        stored += accepted;
        return accepted;
    }

    public void restore(long amount) {
        stored = Math.max(0, Math.min(bufferCapacity, amount));
    }

    public void setPacketTier(VoltageTier tier) {
        if (tier != null) this.tier = tier;
    }

    public static VoltageTier tierForOutput(long euPerTick) {
        if (euPerTick <= 32L) return VoltageTier.LV;
        if (euPerTick <= 128L) return VoltageTier.MV;
        if (euPerTick <= 512L) return VoltageTier.HV;
        if (euPerTick <= 2048L) return VoltageTier.EV;
        return VoltageTier.IV;
    }

    /** Deposits a single-tick EU increment without advancing the 20-tick thermal pulse. */
    public long depositPerTickEu(long rawEuPerTick, double euMultiplier) {
        long clampedRaw = Math.max(0L, rawEuPerTick);
        long produced = euMultiplier == 1.0 ? clampedRaw
                : Math.max(0L, Math.round(clampedRaw * Math.max(0.0, euMultiplier)));
        long accepted = Math.min(produced, Math.max(0L, bufferCapacity - stored));
        stored += accepted;
        return accepted;
    }

    @Override public VoltageTier tier() { return tier; }
    @Override public long packetLimit() { return tier.packetLimit(); }

    public void setTickSource(java.util.function.LongSupplier tickSource) {
        this.tickSource = tickSource;
    }

    @Override public long offer(long requested) {
        if (requested < 0) throw new IllegalArgumentException("requested must not be negative");
        long maxOffer = packetLimit();
        long tick = tickSource != null ? tickSource.getAsLong() : -1L;
        if (tick >= 0L) {
            if (lastOfferTick != tick) {
                lastOfferTick = tick;
                offeredThisTick = 0L;
            }
            maxOffer = Math.max(0L, maxOffer - offeredThisTick);
        }
        long sent = Math.min(requested, Math.min(stored, maxOffer));
        stored -= sent;
        if (tick >= 0L) offeredThisTick += sent;
        return sent;
    }

    @Override public long accept(long offered) { return 0; }

    @Override public void refund(long amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must not be negative");
        if (tickSource != null) {
            offeredThisTick = Math.max(0L, offeredThisTick - amount);
        }
        long room = Math.max(0L, bufferCapacity - stored);
        stored += Math.min(amount, room);
    }

    public static ReactorSpec defaultSpec() {
        return new ReactorSpec("nuclear_reactor", VoltageTier.HV, 40, 16, 8, 10_000, 20_000);
    }

    public static ReactorLayout emptyLayout() { return new ReactorLayout(); }

    public static List<String> componentIds() {
        java.util.List<String> ids = new java.util.ArrayList<String>();
        for (ReactorComponents.Component component : ReactorComponents.all()) ids.add(component.id());
        return ids;
    }
}
