package com.ic2port.core.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;

/**
 * A deterministic, Minecraft-independent energy graph.
 *
 * <p>Supports undirected links as well as directed output-to-input links (so
 * storage and transformer cascades do not oscillate), multi-sink packet
 * splitting when a sink takes less than a full packet, multi-packet emitters
 * (step-down transformers), and overvoltage detection.</p>
 */
public final class EnergyNetwork {
    public enum Role { PRODUCER, CONSUMER, BUFFER }

    /** One edge: a cable run of {@code blocks} blocks, or a direct link when null. */
    public static final class Link {
        private final CableSpec cable;
        private final int blocks;
        private final long mixedLossMilliEu;
        private final long mixedPacketSize;
        private final long mixedTierLimit;
        private final boolean directed;

        private Link(CableSpec cable, int blocks) {
            this(cable, blocks, 0, 0, 0, false);
        }

        private Link(long lossMilliEu, long packetSize, long tierLimit, int blocks, boolean directed) {
            this(null, blocks, lossMilliEu, packetSize, tierLimit, directed);
        }

        private Link(CableSpec cable, int blocks, long lossMilliEu, long packetSize, long tierLimit, boolean directed) {
            this.cable = cable;
            this.blocks = blocks;
            this.mixedLossMilliEu = lossMilliEu;
            this.mixedPacketSize = packetSize;
            this.mixedTierLimit = tierLimit;
            this.directed = directed;
        }

        /** A direct, lossless machine-to-machine connection. */
        public static Link direct() { return new Link(null, 0); }

        /** A cable run of one block. */
        public static Link cable(CableSpec cable) { return cable(cable, 1); }

        /** A cable run of {@code blocks} identical blocks. */
        public static Link cable(CableSpec cable, int blocks) {
            if (cable == null) throw new NullPointerException("cable is required");
            if (blocks <= 0) throw new IllegalArgumentException("blocks must be positive");
            return new Link(cable, blocks);
        }

        /**
         * A run of mixed cables: the caller has already summed the loss and kept
         * the smallest packet size along the path.
         */
        public static Link mixed(long lossMilliEu, long packetSize, long tierLimit, int blocks) {
            if (lossMilliEu < 0 || packetSize <= 0 || tierLimit <= 0 || blocks <= 0) {
                throw new IllegalArgumentException("mixed link values are outside bounds");
            }
            return new Link(lossMilliEu, packetSize, tierLimit, blocks, false);
        }

        public Link asDirected() {
            return new Link(cable, blocks, mixedLossMilliEu, mixedPacketSize, mixedTierLimit, true);
        }

        public CableSpec cable() { return cable; }
        public int blocks() { return blocks; }
        public boolean directed() { return directed; }

        long lossMilliEu() {
            return cable == null ? mixedLossMilliEu : saturatingMultiply(cable.lossPerBlockMilliEu(), blocks);
        }
        long packetSize() {
            return cable == null ? (mixedPacketSize == 0 ? Long.MAX_VALUE : mixedPacketSize) : cable.packetSize();
        }
        long tierLimit() {
            return cable == null ? (mixedTierLimit == 0 ? Long.MAX_VALUE : mixedTierLimit)
                    : cable.tier().packetLimit();
        }
    }

    public static final class TransferEdge {
        private final String sourceId;
        private final String sinkId;
        private final long amount;

        public TransferEdge(String sourceId, String sinkId, long amount) {
            this.sourceId = sourceId;
            this.sinkId = sinkId;
            this.amount = amount;
        }

        public String sourceId() { return sourceId; }
        public String sinkId() { return sinkId; }
        public long amount() { return amount; }
    }

    public static final class OvervoltageEvent {
        public enum Kind { CABLE_OVERLOAD, SINK_OVERLOAD }

        private final Kind kind;
        private final String sourceId;
        private final String sinkId;
        private final long offeredPacket;
        private final long maxAllowed;

        public OvervoltageEvent(Kind kind, String sourceId, String sinkId, long offeredPacket, long maxAllowed) {
            this.kind = kind;
            this.sourceId = sourceId;
            this.sinkId = sinkId;
            this.offeredPacket = offeredPacket;
            this.maxAllowed = maxAllowed;
        }

        public Kind kind() { return kind; }
        public String sourceId() { return sourceId; }
        public String sinkId() { return sinkId; }
        public long offeredPacket() { return offeredPacket; }
        public long maxAllowed() { return maxAllowed; }
    }

    private static final class Member {
        private final String id;
        private final EnergyNode node;
        private final Role role;
        private final int maxPacketsPerTick;
        private final Map<String, Link> links = new HashMap<String, Link>();
        private final Set<String> reverseNeighbors = new HashSet<String>();

        private Member(String id, EnergyNode node, Role role, int maxPacketsPerTick) {
            this.id = id;
            this.node = node;
            this.role = role;
            this.maxPacketsPerTick = Math.max(1, maxPacketsPerTick);
        }
    }

    /** Immutable counters and events for diagnostics, world effects, and tests. */
    public static final class TickResult {
        private final long accepted;
        private final int transfers;
        private final int visitedNodes;
        private final List<TransferEdge> activeEdges;
        private final List<OvervoltageEvent> overvoltageEvents;

        private TickResult(long accepted, int transfers, int visitedNodes,
                List<TransferEdge> activeEdges, List<OvervoltageEvent> overvoltageEvents) {
            this.accepted = accepted;
            this.transfers = transfers;
            this.visitedNodes = visitedNodes;
            this.activeEdges = Collections.unmodifiableList(activeEdges);
            this.overvoltageEvents = Collections.unmodifiableList(overvoltageEvents);
        }

        public long accepted() { return accepted; }
        public int transfers() { return transfers; }
        public int visitedNodes() { return visitedNodes; }
        public List<TransferEdge> activeEdges() { return activeEdges; }
        public List<OvervoltageEvent> overvoltageEvents() { return overvoltageEvents; }
    }

    private static final class PathCost {
        private final long lossMilliEu;
        private final long minPacket;
        private final long minTierLimit;
        private final boolean usedDirected;

        private PathCost(long lossMilliEu, long minPacket, long minTierLimit, boolean usedDirected) {
            this.lossMilliEu = lossMilliEu;
            this.minPacket = minPacket;
            this.minTierLimit = minTierLimit;
            this.usedDirected = usedDirected;
        }
    }

    private static final class Frontier implements Comparable<Frontier> {
        private final String id;
        private final long lossMilliEu;
        private final long minPacket;
        private final long minTierLimit;
        private final boolean usedDirected;

        private Frontier(String id, long lossMilliEu, long minPacket, long minTierLimit, boolean usedDirected) {
            this.id = id;
            this.lossMilliEu = lossMilliEu;
            this.minPacket = minPacket;
            this.minTierLimit = minTierLimit;
            this.usedDirected = usedDirected;
        }

        @Override public int compareTo(Frontier other) {
            if (lossMilliEu != other.lossMilliEu) return lossMilliEu < other.lossMilliEu ? -1 : 1;
            return id.compareTo(other.id);
        }
    }

    private static final class CachedComponent {
        private final List<Member> members;
        private final List<Member> sources;
        private final List<Member> sinks;
        private final List<String> componentIds;
        private Map<String, List<EnergyGridSolver.Edge>> adjacency;
        private final Map<String, CachedSourceRoutes> routesBySource = new HashMap<String, CachedSourceRoutes>();

        private CachedComponent(List<Member> members, List<Member> sources,
                List<Member> sinks, List<String> componentIds) {
            this.members = members;
            this.sources = sources;
            this.sinks = sinks;
            this.componentIds = componentIds;
        }
    }

    private static final class CachedSourceRoutes {
        private final Map<String, PathCost> costs;
        private final List<String> reachableSinkIds;
        private boolean weightsComputed;
        private long weightsPacketLimit = -1L;
        private boolean weightedSplit;
        private Map<String, Double> weights = Collections.emptyMap();
        private List<Member> weightedOrderedSinks = Collections.emptyList();

        private CachedSourceRoutes(Map<String, PathCost> costs, List<String> reachableSinkIds) {
            this.costs = costs;
            this.reachableSinkIds = reachableSinkIds;
        }
    }

    private final int maxNodes;
    private final Map<String, Member> members = new TreeMap<String, Member>();
    private final Map<String, String> lastSinkBySource = new HashMap<String, String>();
    private final EnergyGridSolver gridSolver = new EnergyGridSolver();
    private long topologyVersion;
    private long cachedTopologyVersion = -1L;
    private List<CachedComponent> cachedComponents = Collections.emptyList();
    private int cachedVisitedCount;
    private boolean overvoltageTracking;
    private boolean kirchhoffRouting;

    public EnergyNetwork() { this(4096); }

    public EnergyNetwork(int maxNodes) {
        if (maxNodes <= 0) throw new IllegalArgumentException("maxNodes must be positive");
        this.maxNodes = maxNodes;
    }

    public void setOvervoltageTracking(boolean overvoltageTracking) {
        this.overvoltageTracking = overvoltageTracking;
    }

    public boolean overvoltageTracking() { return overvoltageTracking; }
    public void setKirchhoffRouting(boolean kirchhoffRouting) { this.kirchhoffRouting = kirchhoffRouting; }
    public boolean kirchhoffRouting() { return kirchhoffRouting; }
    public long topologyVersion() { return topologyVersion; }
    public int size() { return members.size(); }

    /** Registered node ids, sorted, for adapters that need to persist the graph. */
    public List<String> ids() { return new ArrayList<String>(members.keySet()); }

    public void register(String id, EnergyNode node, Role role) {
        register(id, node, role, 1);
    }

    public void register(String id, EnergyNode node, Role role, int maxPacketsPerTick) {
        if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
        if (node == null || role == null) throw new NullPointerException("node and role are required");
        if (members.containsKey(id)) throw new IllegalArgumentException("duplicate node id: " + id);
        if (members.size() >= maxNodes) throw new IllegalStateException("energy network node limit exceeded");
        members.put(id, new Member(id, node, role, maxPacketsPerTick));
        topologyVersion++;
    }

    public void remove(String id) {
        Member removed = members.remove(id);
        if (removed == null) return;
        lastSinkBySource.remove(id);
        lastSinkBySource.values().removeAll(Collections.singleton(id));
        for (String link : new ArrayList<String>(removed.links.keySet())) {
            Member other = members.get(link);
            if (other != null) {
                other.links.remove(id);
                other.reverseNeighbors.remove(id);
            }
        }
        for (String rev : new ArrayList<String>(removed.reverseNeighbors)) {
            Member other = members.get(rev);
            if (other != null) {
                other.links.remove(id);
            }
        }
        topologyVersion++;
    }

    /** Connects two nodes directly with no cable between them (lossless, undirected). */
    public void connect(String first, String second) {
        connect(first, second, Link.direct());
    }

    public void connect(String first, String second, CableSpec cable) {
        connect(first, second, Link.cable(cable));
    }

    public void connect(String first, String second, Link link) {
        if (first == null || second == null || first.equals(second)) {
            throw new IllegalArgumentException("distinct node ids are required");
        }
        if (link == null) throw new NullPointerException("link is required");
        Member a = require(first);
        Member b = require(second);
        boolean known = a.links.containsKey(second) & b.links.containsKey(first);
        Link prevA = a.links.put(second, link);
        Link prevB = b.links.put(first, link);
        a.reverseNeighbors.add(second);
        b.reverseNeighbors.add(first);
        if (!known || !linkEquals(prevA, link) || !linkEquals(prevB, link)) topologyVersion++;
    }

    /** Connects {@code from} to {@code to} along a directed output-to-input link. */
    public void connectDirected(String from, String to) {
        connectDirected(from, to, Link.direct());
    }

    public void connectDirected(String from, String to, Link link) {
        if (from == null || to == null || from.equals(to)) {
            throw new IllegalArgumentException("distinct node ids are required");
        }
        if (link == null) throw new NullPointerException("link is required");
        Member a = require(from);
        Member b = require(to);
        Link directedLink = link.asDirected();
        boolean known = a.links.containsKey(to);
        Link prevA = a.links.put(to, directedLink);
        Link existingReverse = b.links.get(from);
        Link prevReverse = (existingReverse != null && !existingReverse.directed()) ? b.links.remove(from) : null;
        if (prevReverse != null || !b.links.containsKey(from)) {
            a.reverseNeighbors.remove(to);
        }
        b.reverseNeighbors.add(from);
        if (!known || prevReverse != null || !linkEquals(prevA, directedLink)) topologyVersion++;
    }

    private static boolean linkEquals(Link a, Link b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        return a.directed() == b.directed()
                && a.lossMilliEu() == b.lossMilliEu()
                && a.packetSize() == b.packetSize()
                && a.tierLimit() == b.tierLimit();
    }

    public void disconnect(String first, String second) {
        Member a = members.get(first);
        Member b = members.get(second);
        if (a == null || b == null) return;
        boolean changed = a.links.containsKey(second) | b.links.containsKey(first);
        a.links.remove(second);
        b.links.remove(first);
        a.reverseNeighbors.remove(second);
        b.reverseNeighbors.remove(first);
        if (changed) topologyVersion++;
    }

    /**
     * Runs one bounded transfer pass.
     */
    public TickResult tick() {
        ensureTopologyCache();
        long accepted = 0;
        int transfers = 0;
        int visited = cachedVisitedCount;
        List<TransferEdge> activeEdges = new ArrayList<TransferEdge>();
        List<OvervoltageEvent> overvoltageEvents = new ArrayList<OvervoltageEvent>();
        for (int compIdx = 0; compIdx < cachedComponents.size(); compIdx++) {
            CachedComponent cachedComp = cachedComponents.get(compIdx);
            List<Member> sources = cachedComp.sources;
            List<Member> sinks = cachedComp.sinks;
            for (int srcIdx = 0; srcIdx < sources.size(); srcIdx++) {
                Member source = sources.get(srcIdx);
                CachedSourceRoutes routes = cachedComp.routesBySource.get(source.id);
                if (routes == null) {
                    Map<String, PathCost> costs = pathCosts(source.id);
                    List<String> reachableSinkIds = new ArrayList<String>(sinks.size());
                    for (int si = 0; si < sinks.size(); si++) {
                        Member candidate = sinks.get(si);
                        if (source == candidate) continue;
                        PathCost cost = costs.get(candidate.id);
                        if (cost == null) continue;
                        if (!cost.usedDirected && source.role == Role.BUFFER && candidate.role == Role.BUFFER) continue;
                        reachableSinkIds.add(candidate.id);
                    }
                    routes = new CachedSourceRoutes(costs, reachableSinkIds);
                    cachedComp.routesBySource.put(source.id, routes);
                }
                Map<String, PathCost> costs = routes.costs;
                List<String> reachableSinkIds = routes.reachableSinkIds;
                Map<String, Double> weights = Collections.emptyMap();
                boolean weightedSplit = false;
                List<Member> weightedOrdered = Collections.emptyList();
                long sourcePacketLimit = source.node.packetLimit();
                if (reachableSinkIds.size() > 1 && cachedComp.members.size() <= 256
                        && (kirchhoffRouting || sourcePacketLimit > VoltageTier.LV.packetLimit())) {
                    if (!routes.weightsComputed || routes.weightsPacketLimit != sourcePacketLimit) {
                        if (cachedComp.adjacency == null) {
                            cachedComp.adjacency = buildSolverAdjacency(cachedComp.members);
                        }
                        Set<String> sinkIdSet = new HashSet<String>(reachableSinkIds);
                        Set<String> blockedNodeIds = new HashSet<String>();
                        for (int mi = 0; mi < cachedComp.members.size(); mi++) {
                            Member m = cachedComp.members.get(mi);
                            if (!m.id.equals(source.id) && !sinkIdSet.contains(m.id)) {
                                blockedNodeIds.add(m.id);
                            }
                        }
                        Map<String, Double> solved = gridSolver.sinkWeights(
                                topologyVersion, source.id, cachedComp.componentIds,
                                cachedComp.adjacency, reachableSinkIds, blockedNodeIds);
                        double minW = Double.MAX_VALUE;
                        double maxW = -1.0;
                        for (Double w : solved.values()) {
                            double val = w.doubleValue();
                            if (val < minW) minW = val;
                            if (val > maxW) maxW = val;
                        }
                        boolean split = (maxW - minW) > 1e-4;
                        routes.weights = solved;
                        routes.weightedSplit = split;
                        if (split) {
                            final Map<String, Double> weightMap = solved;
                            List<Member> ordered = new ArrayList<Member>(reachableSinkIds.size());
                            for (int si = 0; si < sinks.size(); si++) {
                                Member sink = sinks.get(si);
                                if (weightMap.containsKey(sink.id)) ordered.add(sink);
                            }
                            Collections.sort(ordered, new Comparator<Member>() {
                                @Override public int compare(Member left, Member right) {
                                    double lw = weightMap.get(left.id).doubleValue();
                                    double rw = weightMap.get(right.id).doubleValue();
                                    int cmp = Double.compare(rw, lw);
                                    return cmp != 0 ? cmp : left.id.compareTo(right.id);
                                }
                            });
                            routes.weightedOrderedSinks = ordered;
                        }
                        routes.weightsPacketLimit = sourcePacketLimit;
                        routes.weightsComputed = true;
                    }
                    weights = routes.weights;
                    weightedSplit = routes.weightedSplit;
                    weightedOrdered = routes.weightedOrderedSinks;
                }

                for (int packetPass = 0; packetPass < source.maxPacketsPerTick; packetPass++) {
                    long packetBudget = source.node.packetLimit();
                    if (packetBudget <= 0) break;
                    boolean anyInPass = false;
                    boolean overloaded = false;

                    boolean isStepUpTx = source.node instanceof TransformerNode
                            && ((TransformerNode) source.node).stepUp();
                    if (weightedSplit && !isStepUpTx) {
                        if (overvoltageTracking) {
                            for (int i = 0; i < weightedOrdered.size(); i++) {
                                Member sink = weightedOrdered.get(i);
                                if (sink.node.demand() <= 0) continue;
                                if (checkOvervoltage(source, sink, costs.get(sink.id), overvoltageEvents)) {
                                    overloaded = true;
                                    break;
                                }
                            }
                        }
                        Map<String, Long> deliveredToSink = new HashMap<String, Long>();
                        Set<String> lossCharged = new HashSet<String>();
                        long available = peekAvailable(source.node, packetBudget);
                        long initialBudget = Math.min(packetBudget, available);
                        int startIdx = nextSinkIndex(source.id, weightedOrdered);
                        int sinkCount = weightedOrdered.size();
                        for (int passPhase = 0; passPhase < 2 && packetBudget > 0 && !overloaded; passPhase++) {
                            for (int offset = 0; offset < sinkCount && packetBudget > 0; offset++) {
                                Member sink = weightedOrdered.get((startIdx + offset) % sinkCount);
                                PathCost cost = costs.get(sink.id);
                                long baseLoss = cost.lossMilliEu / 1000;
                                boolean alreadyChargedLoss = lossCharged.contains(sink.id);
                                long loss = alreadyChargedLoss ? 0L : baseLoss;
                                long alreadyDelivered = deliveredToSink.getOrDefault(sink.id, 0L);
                                long remainingSinkLimit = sink.node.inputPacketLimit() - alreadyDelivered;
                                long remainingPathLimit = cost.minPacket - alreadyDelivered - (alreadyChargedLoss ? baseLoss : 0L);
                                long effectiveLimit = Math.min(remainingSinkLimit, remainingPathLimit);
                                if (effectiveLimit <= loss) continue;
                                long phaseLimit = packetBudget;
                                if (passPhase == 0) {
                                    double w = weights.get(sink.id).doubleValue();
                                    long allocated = Math.round(initialBudget * w);
                                    if (w <= 0.0 || allocated <= loss) continue;
                                    phaseLimit = Math.min(packetBudget, allocated);
                                }
                                long packet = Math.min(phaseLimit, effectiveLimit);
                                if (packet <= loss) continue;
                                long moved = EnergyTransfer.transfer(source.node, sink.node, packet, loss);
                                if (moved > 0) {
                                    accepted += moved;
                                    transfers++;
                                    anyInPass = true;
                                    activeEdges.add(new TransferEdge(source.id, sink.id, moved));
                                    lastSinkBySource.put(source.id, sink.id);
                                    deliveredToSink.put(sink.id, alreadyDelivered + moved);
                                    lossCharged.add(sink.id);
                                    long consumed = moved + loss;
                                    packetBudget = consumed >= packetBudget ? 0 : packetBudget - consumed;
                                }
                            }
                        }
                    } else {
                        if (overvoltageTracking) {
                            long snapAvail = peekAvailable(source.node, source.node.packetLimit());
                            for (int i = 0; i < sinks.size(); i++) {
                                Member preSink = sinks.get(i);
                                if (source == preSink || preSink.node.demand() <= 0) continue;
                                PathCost preCost = costs.get(preSink.id);
                                if (preCost == null || (!preCost.usedDirected && source.role == Role.BUFFER && preSink.role == Role.BUFFER)) continue;
                                if (checkOvervoltage(source, preSink, preCost, snapAvail, overvoltageEvents)) {
                                    overloaded = true;
                                    break;
                                }
                            }
                            if (overloaded) break;
                        }
                        int start = nextSinkIndex(source.id, sinks);
                        for (int offset = 0; offset < sinks.size() && packetBudget > 0; offset++) {
                            Member sink = sinks.get((start + offset) % sinks.size());
                            if (source == sink) continue;
                            PathCost cost = costs.get(sink.id);
                            if (cost == null) continue;
                            // Undirected buffers never charge other undirected buffers so
                            // two storages do not bounce energy back and forth. Directed
                            // output-to-input links (e.g. BatBox -> MFE) are allowed.
                            if (!cost.usedDirected && source.role == Role.BUFFER && sink.role == Role.BUFFER) continue;

                            long loss = cost.lossMilliEu / 1000;
                            long packet = Math.min(packetBudget,
                                    Math.min(sink.node.inputPacketLimit(), cost.minPacket));
                            if (packet <= loss) continue;
                            long moved = EnergyTransfer.transfer(source.node, sink.node, packet, loss);
                            if (moved > 0) {
                                accepted += moved;
                                transfers++;
                                anyInPass = true;
                                activeEdges.add(new TransferEdge(source.id, sink.id, moved));
                                lastSinkBySource.put(source.id, sink.id);
                                long consumed = moved + loss;
                                packetBudget = consumed >= packetBudget ? 0 : packetBudget - consumed;
                            }
                        }
                    }
                    if (!anyInPass || overloaded) break;
                }
            }
        }
        return new TickResult(accepted, transfers, visited, activeEdges, overvoltageEvents);
    }

    private void ensureTopologyCache() {
        if (cachedTopologyVersion == topologyVersion) return;
        List<CachedComponent> components = new ArrayList<CachedComponent>();
        Set<String> seen = new HashSet<String>();
        int visited = 0;
        for (String root : members.keySet()) {
            if (!seen.add(root)) continue;
            List<Member> comp = component(root, seen);
            visited += comp.size();
            List<Member> sources = new ArrayList<Member>();
            List<Member> sinks = new ArrayList<Member>();
            List<String> componentIds = new ArrayList<String>(comp.size());
            for (int i = 0; i < comp.size(); i++) {
                Member member = comp.get(i);
                componentIds.add(member.id);
                if (member.role == Role.PRODUCER || member.role == Role.BUFFER) sources.add(member);
                if (member.role == Role.CONSUMER || member.role == Role.BUFFER) sinks.add(member);
            }
            components.add(new CachedComponent(comp, sources, sinks, componentIds));
        }
        cachedComponents = components;
        cachedVisitedCount = visited;
        cachedTopologyVersion = topologyVersion;
    }

    private static Map<String, List<EnergyGridSolver.Edge>> buildSolverAdjacency(List<Member> component) {
        Map<String, List<EnergyGridSolver.Edge>> adj = new HashMap<String, List<EnergyGridSolver.Edge>>(component.size() * 2);
        for (Member m : component) {
            List<EnergyGridSolver.Edge> list = new ArrayList<EnergyGridSolver.Edge>(m.links.size());
            for (Map.Entry<String, Link> entry : sortedLinks(m)) {
                Link link = entry.getValue();
                list.add(new EnergyGridSolver.Edge(entry.getKey(), link.lossMilliEu(), link.directed()));
            }
            adj.put(m.id, list);
        }
        return adj;
    }

    private static boolean checkOvervoltage(
            Member source,
            Member sink,
            PathCost cost,
            List<OvervoltageEvent> overvoltageEvents) {
        long sourceLimit = source.node.packetLimit();
        return checkOvervoltage(source, sink, cost, peekAvailable(source.node, sourceLimit), overvoltageEvents);
    }

    private static boolean checkOvervoltage(
            Member source,
            Member sink,
            PathCost cost,
            long available,
            List<OvervoltageEvent> overvoltageEvents) {
        long sourceLimit = source.node.packetLimit();
        long sinkLimit = sink.node.inputPacketLimit();
        if (sourceLimit <= cost.minTierLimit && sourceLimit <= sinkLimit) return false;
        long voltageCheck = (source.role == Role.BUFFER && available > 0) ? sourceLimit : available;
        if (voltageCheck > cost.minTierLimit) {
            overvoltageEvents.add(new OvervoltageEvent(
                    OvervoltageEvent.Kind.CABLE_OVERLOAD,
                    source.id, sink.id, voltageCheck, cost.minTierLimit));
            return true;
        }
        if (voltageCheck > sinkLimit) {
            overvoltageEvents.add(new OvervoltageEvent(
                    OvervoltageEvent.Kind.SINK_OVERLOAD,
                    source.id, sink.id, voltageCheck, sinkLimit));
            return true;
        }
        return false;
    }

    private static long peekAvailable(EnergyNode node, long maxAmount) {
        long peek = node.peekAvailable();
        if (peek != Long.MAX_VALUE) {
            return Math.max(0L, Math.min(peek, maxAmount));
        }
        long offered = node.offer(maxAmount);
        if (offered > 0) node.refund(offered);
        return offered;
    }

    /** Least-loss path cost from {@code sourceId} to every reachable member. */
    private Map<String, PathCost> pathCosts(String sourceId) {
        Map<String, PathCost> best = new HashMap<String, PathCost>();
        PriorityQueue<Frontier> queue = new PriorityQueue<Frontier>();
        best.put(sourceId, new PathCost(0, Long.MAX_VALUE, Long.MAX_VALUE, false));
        queue.add(new Frontier(sourceId, 0, Long.MAX_VALUE, Long.MAX_VALUE, false));
        while (!queue.isEmpty()) {
            Frontier head = queue.poll();
            PathCost known = best.get(head.id);
            if (known == null || head.lossMilliEu > known.lossMilliEu) continue;
            Member member = members.get(head.id);
            if (member == null) continue;
            if (!head.id.equals(sourceId)
                    && (member.role == Role.BUFFER || member.role == Role.CONSUMER || member.role == Role.PRODUCER)) {
                continue;
            }
            for (Map.Entry<String, Link> entry : sortedLinks(member)) {
                Link link = entry.getValue();
                long nextLoss = saturatingAdd(head.lossMilliEu, link.lossMilliEu());
                long nextPacket = Math.min(head.minPacket,
                        Math.min(link.packetSize(), link.tierLimit()));
                long nextTierLimit = Math.min(head.minTierLimit, link.tierLimit());
                boolean nextDirected = head.usedDirected || link.directed();
                PathCost current = best.get(entry.getKey());
                if (current == null || nextLoss < current.lossMilliEu
                        || (nextLoss == current.lossMilliEu && nextPacket > current.minPacket)
                        || (nextLoss == current.lossMilliEu && nextPacket == current.minPacket && nextTierLimit > current.minTierLimit)
                        || (nextLoss == current.lossMilliEu && nextPacket == current.minPacket && nextTierLimit == current.minTierLimit && !nextDirected && current.usedDirected)) {
                    best.put(entry.getKey(), new PathCost(nextLoss, nextPacket, nextTierLimit, nextDirected));
                    queue.add(new Frontier(entry.getKey(), nextLoss, nextPacket, nextTierLimit, nextDirected));
                }
            }
        }
        best.remove(sourceId);
        return best;
    }

    private static List<Map.Entry<String, Link>> sortedLinks(Member member) {
        List<Map.Entry<String, Link>> links = new ArrayList<Map.Entry<String, Link>>(member.links.entrySet());
        Collections.sort(links, new Comparator<Map.Entry<String, Link>>() {
            @Override public int compare(Map.Entry<String, Link> left, Map.Entry<String, Link> right) {
                return left.getKey().compareTo(right.getKey());
            }
        });
        return links;
    }

    private int nextSinkIndex(String sourceId, List<Member> sinks) {
        if (sinks.isEmpty()) return 0;
        String lastSink = lastSinkBySource.get(sourceId);
        if (lastSink == null) return 0;
        for (int i = 0; i < sinks.size(); i++) {
            if (sinks.get(i).id.equals(lastSink)) return (i + 1) % sinks.size();
        }
        return 0;
    }

    private Member require(String id) {
        Member member = members.get(id);
        if (member == null) throw new IllegalArgumentException("unknown node id: " + id);
        return member;
    }

    private static long saturatingAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) return Long.MAX_VALUE;
        return left + right;
    }

    private static long saturatingMultiply(long left, long right) {
        if (left == 0 || right == 0) return 0;
        if (left > Long.MAX_VALUE / right) return Long.MAX_VALUE;
        return left * right;
    }

    private List<Member> component(String root, Set<String> seen) {
        List<Member> result = new ArrayList<Member>();
        Queue<String> pending = new ArrayDeque<String>();
        pending.add(root);
        while (!pending.isEmpty()) {
            Member member = require(pending.remove());
            result.add(member);
            List<String> neighbors = new ArrayList<String>(member.links.keySet());
            neighbors.addAll(member.reverseNeighbors);
            Collections.sort(neighbors);
            for (String link : neighbors) if (seen.add(link)) pending.add(link);
        }
        Collections.sort(result, new Comparator<Member>() {
            @Override public int compare(Member left, Member right) { return left.id.compareTo(right.id); }
        });
        return result;
    }
}
