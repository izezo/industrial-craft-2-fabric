package com.ic2port.core.energy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Kirchhoff conductance-weighted power flow solver for IC2 energy components.
 *
 * <p>Computes effective conductance between sources and reachable sinks from edge
 * resistances (R = max(0.001, lossMilliEu / 1000.0)), solving nodal voltages via
 * Gaussian elimination for small/medium components (&lt;= 64 nodes) or bounded
 * Gauss-Seidel relaxation for large components (&gt; 64 nodes).</p>
 */
public final class EnergyGridSolver {
    private static final int EXACT_SOLVE_NODE_LIMIT = 64;
    private static final double DIRECT_LINK_OHM = 0.001;

    private long cachedTopologyVersion = -1L;
    private String cachedBlockedSignature = "";
    private final Map<String, Map<String, Double>> cachedWeightsBySource = new HashMap<String, Map<String, Double>>();

    /** Immutable directed/undirected weighted graph edge used by the solver. */
    public static final class Edge {
        private final String to;
        private final long lossMilliEu;
        private final boolean directed;

        public Edge(String to, long lossMilliEu, boolean directed) {
            this.to = to;
            this.lossMilliEu = Math.max(0L, lossMilliEu);
            this.directed = directed;
        }

        public String to() { return to; }
        public long lossMilliEu() { return lossMilliEu; }
        public boolean directed() { return directed; }
    }

    /** Edge resistance in EU-loss ohms, clamped away from zero for direct links. */
    public static double resistanceFromMilliEu(long lossMilliEu) {
        return Math.max(DIRECT_LINK_OHM, lossMilliEu / 1000.0);
    }

    /** Edge conductance G = 1 / R. */
    public static double conductanceFromMilliEu(long lossMilliEu) {
        return 1.0 / resistanceFromMilliEu(lossMilliEu);
    }

    /** Parallel equivalent conductance G_eq = sum(1 / R_i). */
    public static double equivalentConductance(double... branchLossesEu) {
        if (branchLossesEu == null || branchLossesEu.length == 0) return 0.0;
        double sum = 0.0;
        for (int i = 0; i < branchLossesEu.length; i++) {
            double r = Math.max(DIRECT_LINK_OHM, branchLossesEu[i]);
            sum += 1.0 / r;
        }
        return sum;
    }

    /** Normalized current division ratios I_i / I_total for parallel branches. */
    public static Map<String, Double> solveCurrentShares(List<String> pathIds, List<Long> pathLossMilliEu) {
        if (pathIds == null || pathLossMilliEu == null || pathIds.size() != pathLossMilliEu.size()) {
            throw new IllegalArgumentException("pathIds and pathLossMilliEu must have equal size");
        }
        Map<String, Double> result = new LinkedHashMap<String, Double>();
        if (pathIds.isEmpty()) return result;
        double totalG = 0.0;
        double[] conductances = new double[pathIds.size()];
        for (int i = 0; i < pathIds.size(); i++) {
            conductances[i] = conductanceFromMilliEu(pathLossMilliEu.get(i));
            totalG += conductances[i];
        }
        for (int i = 0; i < pathIds.size(); i++) {
            result.put(pathIds.get(i), totalG > 0.0 ? conductances[i] / totalG : (1.0 / pathIds.size()));
        }
        return Collections.unmodifiableMap(result);
    }

    public void invalidate() {
        cachedTopologyVersion = -1L;
        cachedBlockedSignature = "";
        cachedWeightsBySource.clear();
    }

    private static String buildCacheKey(List<String> componentIds, Map<String, List<Edge>> adjacency, Set<String> blockedNodeIds) {
        StringBuilder sb = new StringBuilder();
        if (blockedNodeIds != null && !blockedNodeIds.isEmpty()) {
            List<String> sortedBlocked = new ArrayList<String>(blockedNodeIds);
            Collections.sort(sortedBlocked);
            sb.append("B:").append(sortedBlocked).append(';');
        }
        if (componentIds != null && adjacency != null) {
            List<String> sortedIds = new ArrayList<String>(componentIds);
            Collections.sort(sortedIds);
            for (int i = 0; i < sortedIds.size(); i++) {
                String id = sortedIds.get(i);
                List<Edge> edges = adjacency.get(id);
                if (edges == null || edges.isEmpty()) continue;
                sb.append(id).append('>');
                for (int j = 0; j < edges.size(); j++) {
                    Edge e = edges.get(j);
                    sb.append(e.to()).append(':').append(e.lossMilliEu()).append(':').append(e.directed() ? 'D' : 'U').append(',');
                }
            }
        }
        return sb.toString();
    }

    /**
     * Returns normalized conductance weights per reachable sink for {@code sourceId},
     * caching the solution against {@code topologyVersion}.
     */
    public Map<String, Double> sinkWeights(
            long topologyVersion,
            String sourceId,
            List<String> componentIds,
            Map<String, List<Edge>> adjacency,
            List<String> reachableSinkIds) {
        return sinkWeights(topologyVersion, sourceId, componentIds, adjacency, reachableSinkIds,
                Collections.<String>emptySet());
    }

    /**
     * Returns normalized conductance weights per reachable sink for {@code sourceId},
     * caching the solution against {@code topologyVersion} while treating {@code blockedNodeIds}
     * as non-conducting open terminals (e.g. other producers or unreachable buffers).
     */
    public Map<String, Double> sinkWeights(
            long topologyVersion,
            String sourceId,
            List<String> componentIds,
            Map<String, List<Edge>> adjacency,
            List<String> reachableSinkIds,
            Set<String> blockedNodeIds) {
        String blockedSig = buildCacheKey(componentIds, adjacency, blockedNodeIds);
        if (cachedTopologyVersion != topologyVersion || !cachedBlockedSignature.equals(blockedSig)) {
            cachedWeightsBySource.clear();
            cachedTopologyVersion = topologyVersion;
            cachedBlockedSignature = blockedSig;
        }
        Map<String, Double> cached = cachedWeightsBySource.get(sourceId);
        if (cached != null) return cached;

        Map<String, Double> computed = computeSinkWeights(
                sourceId, componentIds, adjacency, reachableSinkIds,
                blockedNodeIds == null ? Collections.<String>emptySet() : blockedNodeIds);
        cachedWeightsBySource.put(sourceId, computed);
        return computed;
    }

    private static Map<String, Double> computeSinkWeights(
            String sourceId,
            List<String> componentIds,
            Map<String, List<Edge>> adjacency,
            List<String> reachableSinkIds,
            Set<String> blockedNodeIds) {
        Map<String, Double> weights = new LinkedHashMap<String, Double>();
        if (reachableSinkIds == null || reachableSinkIds.isEmpty()) {
            return Collections.unmodifiableMap(weights);
        }
        if (reachableSinkIds.size() == 1) {
            weights.put(reachableSinkIds.get(0), 1.0);
            return Collections.unmodifiableMap(weights);
        }

        int n = componentIds.size();
        Map<String, Integer> indexOf = new HashMap<String, Integer>(n * 2);
        for (int i = 0; i < n; i++) indexOf.put(componentIds.get(i), i);
        Integer srcObj = indexOf.get(sourceId);
        if (srcObj == null) {
            double uniform = 1.0 / reachableSinkIds.size();
            for (int i = 0; i < reachableSinkIds.size(); i++) weights.put(reachableSinkIds.get(i), uniform);
            return Collections.unmodifiableMap(weights);
        }
        int srcIdx = srcObj.intValue();

        boolean[] isFixed = new boolean[n];
        double[] voltage = new double[n];
        isFixed[srcIdx] = true;
        voltage[srcIdx] = 1.0;

        boolean[] isSink = new boolean[n];
        for (int i = 0; i < reachableSinkIds.size(); i++) {
            Integer idx = indexOf.get(reachableSinkIds.get(i));
            if (idx != null && idx.intValue() != srcIdx) {
                isFixed[idx.intValue()] = true;
                isSink[idx.intValue()] = true;
                voltage[idx.intValue()] = 0.0;
            }
        }
        boolean[] isBlocked = new boolean[n];
        for (String blockedId : blockedNodeIds) {
            Integer idx = indexOf.get(blockedId);
            if (idx != null && idx.intValue() != srcIdx && !isSink[idx.intValue()]) {
                isFixed[idx.intValue()] = true;
                isBlocked[idx.intValue()] = true;
                voltage[idx.intValue()] = 0.0;
            }
        }

        List<List<Edge>> symAdj = symmetrizeAdjacency(n, componentIds, adjacency, indexOf, isBlocked);
        List<List<Edge>> incomingDirected = buildIncomingDirected(n, componentIds, adjacency, indexOf, isBlocked);
        if (n <= EXACT_SOLVE_NODE_LIMIT) {
            solveNodalExact(n, symAdj, incomingDirected, indexOf, isFixed, isBlocked, voltage);
        } else if (n <= 256) {
            solveNodalGaussSeidel(n, symAdj, incomingDirected, indexOf, isFixed, isBlocked, voltage, Math.max(128, n * 2));
        } else {
            double uniform = 1.0 / reachableSinkIds.size();
            for (int i = 0; i < reachableSinkIds.size(); i++) weights.put(reachableSinkIds.get(i), uniform);
            return Collections.unmodifiableMap(weights);
        }

        // Current entering each sink k is sum_{u -> k} G_{uk} * V[u] (since V[k] = 0).
        double[] sinkCurrent = new double[n];
        double totalCurrent = 0.0;
        for (int u = 0; u < n; u++) {
            if (isBlocked[u]) continue;
            double vu = voltage[u];
            if (vu <= 0.0) continue;
            List<Edge> edges = symAdj.get(u);
            if (edges == null) continue;
            for (int e = 0; e < edges.size(); e++) {
                Edge edge = edges.get(e);
                Integer vObj = indexOf.get(edge.to);
                if (vObj == null) continue;
                int v = vObj.intValue();
                if (isSink[v]) {
                    double current = conductanceFromMilliEu(edge.lossMilliEu) * vu;
                    sinkCurrent[v] += current;
                    totalCurrent += current;
                }
            }
        }

        if (totalCurrent <= 1e-12) {
            double uniform = 1.0 / reachableSinkIds.size();
            for (int i = 0; i < reachableSinkIds.size(); i++) weights.put(reachableSinkIds.get(i), uniform);
            return Collections.unmodifiableMap(weights);
        }

        for (int i = 0; i < reachableSinkIds.size(); i++) {
            String sinkId = reachableSinkIds.get(i);
            Integer idx = indexOf.get(sinkId);
            double share = idx == null ? 0.0 : sinkCurrent[idx.intValue()] / totalCurrent;
            weights.put(sinkId, share);
        }
        return Collections.unmodifiableMap(weights);
    }

    private static List<List<Edge>> symmetrizeAdjacency(
            int n,
            List<String> componentIds,
            Map<String, List<Edge>> adjacency,
            Map<String, Integer> indexOf,
            boolean[] isBlocked) {
        List<List<Edge>> sym = new ArrayList<List<Edge>>(n);
        for (int u = 0; u < n; u++) {
            if (isBlocked[u]) {
                sym.add(new ArrayList<Edge>(0));
                continue;
            }
            List<Edge> orig = adjacency.get(componentIds.get(u));
            List<Edge> filtered = new ArrayList<Edge>(orig == null ? 0 : orig.size());
            if (orig != null) {
                for (int e = 0; e < orig.size(); e++) {
                    Edge edge = orig.get(e);
                    Integer vObj = indexOf.get(edge.to);
                    if (vObj == null || isBlocked[vObj.intValue()]) continue;
                    filtered.add(edge);
                }
            }
            sym.add(filtered);
        }
        for (int u = 0; u < n; u++) {
            if (isBlocked[u]) continue;
            String uId = componentIds.get(u);
            List<Edge> orig = adjacency.get(uId);
            if (orig == null) continue;
            for (int e = 0; e < orig.size(); e++) {
                Edge edge = orig.get(e);
                Integer vObj = indexOf.get(edge.to);
                if (vObj == null) continue;
                int v = vObj.intValue();
                if (v == u || isBlocked[v]) continue;
                List<Edge> targetEdges = sym.get(v);
                boolean hasReverse = false;
                for (int j = 0; j < targetEdges.size(); j++) {
                    if (uId.equals(targetEdges.get(j).to)) {
                        hasReverse = true;
                        break;
                    }
                }
                if (!hasReverse && !edge.directed()) {
                    targetEdges.add(new Edge(uId, edge.lossMilliEu, false));
                }
            }
        }
        return sym;
    }

    private static List<List<Edge>> buildIncomingDirected(
            int n,
            List<String> componentIds,
            Map<String, List<Edge>> adjacency,
            Map<String, Integer> indexOf,
            boolean[] isBlocked) {
        List<List<Edge>> incoming = new ArrayList<List<Edge>>(n);
        for (int i = 0; i < n; i++) incoming.add(new ArrayList<Edge>(0));
        for (int u = 0; u < n; u++) {
            if (isBlocked[u]) continue;
            String uId = componentIds.get(u);
            List<Edge> orig = adjacency.get(uId);
            if (orig == null) continue;
            for (int e = 0; e < orig.size(); e++) {
                Edge edge = orig.get(e);
                if (!edge.directed()) continue;
                Integer vObj = indexOf.get(edge.to);
                if (vObj == null) continue;
                int v = vObj.intValue();
                if (v == u || isBlocked[v]) continue;
                incoming.get(v).add(new Edge(uId, edge.lossMilliEu, true));
            }
        }
        return incoming;
    }

    private static void solveNodalExact(
            int n,
            List<List<Edge>> symAdj,
            List<List<Edge>> incomingDirected,
            Map<String, Integer> indexOf,
            boolean[] isFixed,
            boolean[] isBlocked,
            double[] voltage) {
        int[] freeToGlobal = new int[n];
        int[] globalToFree = new int[n];
        Arrays.fill(globalToFree, -1);
        int freeCount = 0;
        for (int i = 0; i < n; i++) {
            if (!isFixed[i]) {
                globalToFree[i] = freeCount;
                freeToGlobal[freeCount++] = i;
            }
        }
        if (freeCount == 0) return;

        double[][] a = new double[freeCount][freeCount + 1];
        for (int r = 0; r < freeCount; r++) {
            int u = freeToGlobal[r];
            List<Edge> edges = symAdj.get(u);
            List<Edge> inEdges = incomingDirected.get(u);
            if (edges.isEmpty() && inEdges.isEmpty()) {
                a[r][r] = 1.0;
                continue;
            }
            double diag = 0.0;
            for (int e = 0; e < edges.size(); e++) {
                Edge edge = edges.get(e);
                Integer vObj = indexOf.get(edge.to);
                if (vObj == null) continue;
                int v = vObj.intValue();
                if (v == u || isBlocked[v]) continue;
                double g = conductanceFromMilliEu(edge.lossMilliEu);
                diag += g;
                if (isFixed[v]) {
                    a[r][freeCount] += g * voltage[v];
                } else {
                    a[r][globalToFree[v]] -= g;
                }
            }
            for (int e = 0; e < inEdges.size(); e++) {
                Edge edge = inEdges.get(e);
                Integer vObj = indexOf.get(edge.to);
                if (vObj == null) continue;
                int v = vObj.intValue();
                if (v == u || isBlocked[v]) continue;
                double g = conductanceFromMilliEu(edge.lossMilliEu);
                diag += g;
                if (isFixed[v]) {
                    a[r][freeCount] += g * voltage[v];
                } else {
                    a[r][globalToFree[v]] -= g;
                }
            }
            a[r][r] = diag > 0.0 ? diag : 1.0;
        }

        // Symmetric nodal equations solved by partial-pivoted Gaussian elimination.
        for (int col = 0; col < freeCount; col++) {
            int pivot = col;
            double bestAbs = Math.abs(a[col][col]);
            for (int row = col + 1; row < freeCount; row++) {
                double cand = Math.abs(a[row][col]);
                if (cand > bestAbs) {
                    bestAbs = cand;
                    pivot = row;
                }
            }
            if (pivot != col) {
                double[] tmp = a[col];
                a[col] = a[pivot];
                a[pivot] = tmp;
            }
            double diag = a[col][col];
            if (Math.abs(diag) < 1e-14) continue;
            for (int row = col + 1; row < freeCount; row++) {
                double factor = a[row][col] / diag;
                if (factor == 0.0) continue;
                for (int k = col; k <= freeCount; k++) {
                    a[row][k] -= factor * a[col][k];
                }
            }
        }

        for (int row = freeCount - 1; row >= 0; row--) {
            double diag = a[row][row];
            if (Math.abs(diag) < 1e-14) continue;
            double rhs = a[row][freeCount];
            for (int k = row + 1; k < freeCount; k++) {
                rhs -= a[row][k] * voltage[freeToGlobal[k]];
            }
            voltage[freeToGlobal[row]] = Math.max(0.0, Math.min(1.0, rhs / diag));
        }
    }

    private static void solveNodalGaussSeidel(
            int n,
            List<List<Edge>> symAdj,
            List<List<Edge>> incomingDirected,
            Map<String, Integer> indexOf,
            boolean[] isFixed,
            boolean[] isBlocked,
            double[] voltage,
            int iterations) {
        for (int iter = 0; iter < iterations; iter++) {
            for (int u = 0; u < n; u++) {
                if (isFixed[u] || isBlocked[u]) continue;
                List<Edge> edges = symAdj.get(u);
                List<Edge> inEdges = incomingDirected.get(u);
                if (edges.isEmpty() && inEdges.isEmpty()) continue;
                double num = 0.0;
                double den = 0.0;
                for (int e = 0; e < edges.size(); e++) {
                    Edge edge = edges.get(e);
                    Integer vObj = indexOf.get(edge.to);
                    if (vObj == null || isBlocked[vObj.intValue()]) continue;
                    int v = vObj.intValue();
                    double g = conductanceFromMilliEu(edge.lossMilliEu);
                    num += g * voltage[v];
                    den += g;
                }
                for (int e = 0; e < inEdges.size(); e++) {
                    Edge edge = inEdges.get(e);
                    Integer vObj = indexOf.get(edge.to);
                    if (vObj == null || isBlocked[vObj.intValue()]) continue;
                    int v = vObj.intValue();
                    double g = conductanceFromMilliEu(edge.lossMilliEu);
                    num += g * voltage[v];
                    den += g;
                }
                if (den > 0.0) voltage[u] = num / den;
            }
        }
    }
}
