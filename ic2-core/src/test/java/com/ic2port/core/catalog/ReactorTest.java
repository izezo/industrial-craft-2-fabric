package com.ic2port.core.catalog;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.core.reactor.ReactorNode;
import com.ic2port.core.reactor.ReactorState;

/** Reactor thermal and electrical contract checks. */
public final class ReactorTest {
    public static void main(String[] args) {
        // A single fuel rod produces power and heat.
        ReactorLayout single = new ReactorLayout();
        single.set(0, "uranium_fuel_rod");
        ReactorState state = new ReactorState(ReactorNode.defaultSpec(), single);
        check(state.active(), "a reactor with a fuel rod is active");
        check(state.euPerTick() == 5, "one fuel rod produces its baseline EU");
        check(state.heatPerTick() == 4, "one fuel rod produces its baseline heat");
        check(state.coolingPerTick() == 0, "no vents means no cooling");

        long heatBefore = state.heat();
        long eu = state.tick(false);
        check(eu == 5, "a tick returns the reactor output");
        check(state.heat() == heatBefore + 4, "heat accumulates without cooling");

        // Vents remove heat each tick.
        ReactorLayout cooled = new ReactorLayout();
        cooled.set(0, "uranium_fuel_rod");
        cooled.set(1, "heat_vent");
        ReactorState cooledState = new ReactorState(ReactorNode.defaultSpec(), cooled);
        cooledState.tick(true);
        check(cooledState.heat() == 0, "a vent offsets the rod's heat");

        // Adjacent fuel rods pulse: denser layouts produce more per rod.
        ReactorLayout pair = new ReactorLayout();
        pair.set(0, "uranium_fuel_rod");
        pair.set(1, "uranium_fuel_rod");
        check(pair.adjacentFuelRods(0) == 1, "adjacent fuel rods are detected");
        ReactorState pairState = new ReactorState(ReactorNode.defaultSpec(), pair);
        check(pairState.euPerTick() == 20, "adjacent rods pulse above their 10 EU base output");

        ReactorLayout mox = new ReactorLayout();
        mox.set(0, "mox_fuel_rod");
        ReactorState moxState = new ReactorState(ReactorNode.defaultSpec(), mox);
        check(moxState.euPerTick() == 5, "MOX starts at base output when cold");
        moxState.restore(moxState.maxHeat() / 2, 0, false);
        check(moxState.euPerTick() == 15, "MOX scales 1 + 4*(heat/maxHeat) to 3x at 50% hull heat");
        moxState.restore(moxState.maxHeat(), 0, true);
        check(moxState.euPerTick() == 25, "MOX reaches 5x base output at 100% hull heat");

        // Fluid mode doubles MOX heat above 50% hull heat, and containment plating counts properly
        ReactorLayout moxFluid = new ReactorLayout();
        moxFluid.set(0, "mox_fuel_rod");
        moxFluid.set(1, "containment_reactor_plating");
        ReactorState moxFluidState = new ReactorState(ReactorNode.defaultSpec(), moxFluid);
        moxFluidState.setFluidMode(true);
        long coldHeat = moxFluidState.heatPerTick();
        moxFluidState.restore(moxFluidState.maxHeat() / 2, 0, false);
        check(moxFluidState.heatPerTick() == coldHeat * 2, "MOX emits 2x heat in fluid mode >= 50% hull");
        check(moxFluid.containmentPlatingCount() == 1, "containment plating count tracked");

        ReactorLayout componentCooling = new ReactorLayout();
        componentCooling.set(0, "component_heat_vent");
        componentCooling.set(1, "heat_storage");
        componentCooling.set(2, "component_heat_exchanger");
        check(componentCooling.coolingPerTick() == 4,
                "component_heat_vent cools adjacent heat-storing component (+4) and exchanger dissipates 0");
        componentCooling.clear(1);
        check(componentCooling.coolingPerTick() == 0,
                "component_heat_vent stops cooling when no adjacent heat-storing component remains");

        ReactorLayout transfer = new ReactorLayout();
        transfer.set(0, "heat_exchanger");
        transfer.set(1, "heat_storage");
        transfer.set(2, "uranium_fuel_rod");
        transfer.getState(1).restore(0, 40);
        ReactorState transferState = new ReactorState(ReactorNode.defaultSpec(), transfer);
        com.ic2port.core.reactor.HeatDistribution.distribute(transfer, transferState);
        check(transfer.getState(1).storedHeat() < 40,
                "exchanger removes heat from adjacent components");
        check(transferState.heat() > 0, "heat exchanger transfers heat to reactor hull");

        ReactorLayout reflectorHeat = new ReactorLayout();
        reflectorHeat.set(0, "heat_exchanger");
        reflectorHeat.set(1, "neutron_reflector");
        reflectorHeat.getState(0).restore(0, 100);
        ReactorState reflectorState = new ReactorState(ReactorNode.defaultSpec(), reflectorHeat);
        com.ic2port.core.reactor.HeatDistribution.distribute(reflectorHeat, reflectorState);
        check(reflectorHeat.getState(1).storedHeat() == 0,
                "heat exchanger does not transfer heat into neutron_reflector");

        ReactorLayout compExch = new ReactorLayout();
        compExch.set(0, "component_heat_exchanger");
        compExch.getState(0).restore(0, 40);
        ReactorState compExchState = new ReactorState(ReactorNode.defaultSpec(), compExch);
        com.ic2port.core.reactor.HeatDistribution.distribute(compExch, compExchState);
        check(compExchState.heat() == 0, "component_heat_exchanger has hullRate=0 and does not push heat into hull");

        ReactorLayout condensator = new ReactorLayout();
        condensator.set(0, "uranium_fuel_rod");
        condensator.set(1, "lzh_condensator");
        ReactorState condensatorState = new ReactorState(ReactorNode.defaultSpec(), condensator);
        com.ic2port.core.reactor.HeatDistribution.distributeFuelHeat(condensator, condensatorState, false);
        check(condensatorState.heat() == 0 && condensator.getState(1).storedHeat() == 4,
                "condensator absorbs adjacent fuel rod heat without heating hull");

        // Plating raises the heat ceiling.
        ReactorLayout plated = new ReactorLayout();
        plated.set(0, "uranium_fuel_rod");
        plated.set(9, "component_reactor_plating");
        ReactorState platedState = new ReactorState(ReactorNode.defaultSpec(), plated);
        check(platedState.maxHeat() == ReactorNode.defaultSpec().maxHeat() + 1_000,
                "plating raises the heat ceiling");

        // Loss of cooling eventually melts the reactor.
        ReactorLayout meltdown = new ReactorLayout();
        meltdown.set(0, "quad_uranium_fuel_rod");
        ReactorState melting = new ReactorState(ReactorNode.defaultSpec(), meltdown);
        int ticks = 0;
        while (!melting.melted() && ticks < 100_000) {
            melting.tick(false);
            ticks++;
        }
        check(melting.melted(), "an uncooled reactor melts down");
        check(melting.tick(false) == 0, "a melted reactor produces nothing");

        ReactorLayout depletion = new ReactorLayout();
        depletion.set(0, "uranium_fuel_rod");
        depletion.set(1, "overclocked_heat_vent");
        ReactorState depletionState = new ReactorState(ReactorNode.defaultSpec(), depletion);
        for (int tick = 0; tick < 20_000; tick++) depletionState.tick(true);
        check("depleted_uranium_fuel_rod".equals(depletion.get(0)),
                "spent fuel rod remains in the grid as a depleted rod");
        check(depletion.euPerTick() == 0, "depleted fuel no longer produces energy");

        // The node buffers output and exposes HV packets.
        ReactorLayout nodeLayout = new ReactorLayout();
        nodeLayout.set(0, "uranium_fuel_rod");
        ReactorState nodeState = new ReactorState(ReactorNode.defaultSpec(), nodeLayout);
        ReactorNode node = new ReactorNode(nodeState, VoltageTier.HV, 1_000);
        check(node.tick(true) == 5, "reactor output enters its buffer");
        check(node.packetLimit() == VoltageTier.HV.packetLimit(), "reactor emits HV packets");
        check(node.offer(1_000) == 5, "reactor offers its buffered energy");

        // 6x3..6x9 chamber expansion & coolant cells & fluid mode
        ReactorLayout chambered = new ReactorLayout();
        chambered.setChambers(0); // 3 columns active
        chambered.set(0, "uranium_fuel_rod");
        chambered.set(5, "uranium_fuel_rod"); // column 5 is inactive with 0 chambers
        check(chambered.fuelRodCount() == 1, "columns >= 3 are inactive without reactor chambers");
        chambered.setChambers(6); // all 9 columns active (54 slots, 6x9)
        check(chambered.fuelRodCount() == 2 && ReactorLayout.SLOTS == 54, "6 chambers unlock full 6x9 grid");

        ReactorLayout coolantTest = new ReactorLayout();
        coolantTest.set(0, "uranium_fuel_rod");
        coolantTest.set(1, "heat_vent");
        ReactorState coolantState = new ReactorState(ReactorNode.defaultSpec(), coolantTest);
        coolantState.setFluidMode(true);
        long fluidEu = coolantState.tick(true);
        check(fluidEu == 0 && coolantState.lastFluidHeat() == 8, "fluid reactor mode redirects 2x vented heat and 0 EU");

        // Stage 16: Exact 2-phase fuel-to-component heat placement & component_heat_vent dissipation
        ReactorLayout phaseLayout = new ReactorLayout();
        phaseLayout.set(0, "uranium_fuel_rod");
        phaseLayout.set(1, "coolant_10k");
        phaseLayout.set(2, "component_heat_vent");
        ReactorState phaseState = new ReactorState(ReactorNode.defaultSpec(), phaseLayout);
        com.ic2port.core.reactor.HeatDistribution.distributeFuelHeat(phaseLayout, phaseState, false);
        check(phaseLayout.getState(1).storedHeat() == 4 && phaseState.heat() == 0,
                "Phase 1 sends fuel heat into adjacent coolant rather than reactor hull");
        com.ic2port.core.reactor.HeatDistribution.distribute(phaseLayout, phaseState);
        check(phaseLayout.getState(1).storedHeat() == 0,
                "Phase 2 component_heat_vent removes stored heat from adjacent coolant");

        // Stage 16: Phase 2 percentage equalization across heat_exchanger
        ReactorLayout eqLayout = new ReactorLayout();
        eqLayout.set(0, "coolant_10k");
        eqLayout.set(1, "heat_exchanger");
        eqLayout.getState(0).restore(0, 1000); // 10%
        ReactorState eqState = new ReactorState(ReactorNode.defaultSpec(), eqLayout);
        com.ic2port.core.reactor.HeatDistribution.distributeTwoPhase(eqLayout, eqState, false);
        check(eqLayout.getState(0).storedHeat() < 1000 && eqLayout.getState(1).storedHeat() > 0,
                "Phase 2 exchanger equalizes heat percentage between component and self");

        // Stage T1: dual/quad uranium & MOX rods + neutron reflector pulse boost + all overheat thresholds
        ReactorLayout dualQuad = new ReactorLayout();
        dualQuad.set(0, "dual_uranium_fuel_rod");
        dualQuad.set(1, "neutron_reflector");
        ReactorState dualState = new ReactorState(ReactorNode.defaultSpec(), dualQuad);
        check(dualState.euPerTick() > 20, "reflector boosts adjacent dual fuel rod output");

        ReactorLayout quadMox = new ReactorLayout();
        quadMox.set(0, "quad_mox_fuel_rod");
        ReactorState quadMoxState = new ReactorState(ReactorNode.defaultSpec(), quadMox);
        long baseMoxEu = quadMoxState.euPerTick();
        quadMoxState.restore(quadMoxState.maxHeat() * 85L / 100L, 0, false);
        check(quadMoxState.euPerTick() > baseMoxEu * 4L, "quad MOX scales output near 85% hull heat");
        check(quadMoxState.heat() >= quadMoxState.maxHeat() * 85L / 100L, "85% hull heat threshold reachable");

        // Component breakage when condensator exceeds maxDamage
        ReactorLayout breakLayout = new ReactorLayout();
        breakLayout.set(0, "rsh_condensator");
        com.ic2port.core.reactor.ComponentState cs = breakLayout.getState(0);
        com.ic2port.core.reactor.ReactorComponents.Component compDef =
                com.ic2port.core.reactor.ReactorComponents.find("rsh_condensator");
        check(compDef != null && compDef.maxDamage() > 0, "rsh_condensator has finite durability");
        cs.addDamage(compDef.maxDamage());
        check(cs.broken(), "condensator reports broken() at maxDamage");

        // Overclocked heat vent melts/breaks once storedHeat reaches maxDamage
        ReactorLayout ventMelt = new ReactorLayout();
        ventMelt.set(0, "overclocked_heat_vent");
        ReactorState ventState = new ReactorState(ReactorNode.defaultSpec(), ventMelt);
        for (int i = 0; i < 70; i++) {
            if (ventState.heat() < 1_000L) ventState.restore(5_000L, 0, false);
            com.ic2port.core.reactor.HeatDistribution.distribute(ventMelt, ventState);
            if (ventMelt.get(0) == null) break;
        }
        check(ventMelt.get(0) == null, "overclocked_heat_vent breaks once storedHeat hits maxDamage");

        // Round 3: fluidMode keeps internal heat vents operating
        ReactorLayout fluidVentLayout = new ReactorLayout();
        fluidVentLayout.set(0, "uranium_fuel_rod");
        fluidVentLayout.set(1, "advanced_heat_vent");
        fluidVentLayout.getState(1).restore(0, 100);
        ReactorState fluidVentState = new ReactorState(ReactorNode.defaultSpec(), fluidVentLayout);
        fluidVentState.setFluidMode(true);
        fluidVentState.tick(true);
        check(fluidVentLayout.getState(1).storedHeat() < 100,
                "fluid mode still lets heat vents dissipate component heat");

        // Phase 1 regressions: combined heat+damage non-FUEL breakage, Phase-1 melt removal, tick-20000/reflector order
        ReactorLayout hxBreak = new ReactorLayout();
        hxBreak.set(0, "heat_exchanger");
        com.ic2port.core.reactor.ComponentState hxState = hxBreak.getState(0);
        com.ic2port.core.reactor.ReactorComponents.Component hxDef =
                com.ic2port.core.reactor.ReactorComponents.find("heat_exchanger");
        hxState.addDamage(hxDef.maxDamage() / 2);
        hxState.setHeat(hxDef.maxDamage() - hxState.damage());
        check(hxState.broken(), "non-FUEL broken() accounts for damage + storedHeat >= maxDamage");

        ReactorLayout phase1Melt = new ReactorLayout();
        phase1Melt.set(0, "overclocked_heat_vent");
        phase1Melt.set(1, "rsh_condensator");
        com.ic2port.core.reactor.ReactorComponents.Component condDef =
                com.ic2port.core.reactor.ReactorComponents.find("rsh_condensator");
        phase1Melt.getState(0).setHeat(
                com.ic2port.core.reactor.ReactorComponents.find("overclocked_heat_vent").maxDamage());
        phase1Melt.getState(1).addDamage(condDef.maxDamage());
        ReactorState p1State = new ReactorState(ReactorNode.defaultSpec(), phase1Melt);
        p1State.restore(1000L, 0, false);
        com.ic2port.core.reactor.HeatDistribution.distribute(phase1Melt, p1State);
        check(phase1Melt.get(0) == null, "Phase 1 removes melted heat vent");
        check("rsh_condensator".equals(phase1Melt.get(1)) && phase1Melt.getState(1).broken(),
                "Phase 1 keeps broken condensator instead of deleting it");

        ReactorLayout reflOrder = new ReactorLayout();
        reflOrder.set(0, "uranium_fuel_rod");
        reflOrder.set(1, "neutron_reflector");
        com.ic2port.core.reactor.ReactorComponents.Component reflDef =
                com.ic2port.core.reactor.ReactorComponents.find("neutron_reflector");
        reflOrder.getState(1).addDamage(reflDef.maxDamage() - 1);
        ReactorState reflState = new ReactorState(ReactorNode.defaultSpec(), reflOrder);
        long expectedEu = reflOrder.euPerTick();
        long tickEu = reflState.tick(true);
        check(tickEu == expectedEu && tickEu == 10L && reflOrder.get(1) == null,
                "ReactorState ticks components after calculating EU and removes spent reflector on that tick");

        ReactorLayout exactEnd = new ReactorLayout();
        exactEnd.set(0, "uranium_fuel_rod");
        com.ic2port.core.reactor.ReactorComponents.Component rodDef =
                com.ic2port.core.reactor.ReactorComponents.find("uranium_fuel_rod");
        exactEnd.getState(0).addDamage(rodDef.durability() - 1);
        ReactorState exactEndState = new ReactorState(ReactorNode.defaultSpec(), exactEnd);
        long lastTickEu = exactEndState.tick(true);
        check(lastTickEu > 0L && "depleted_uranium_fuel_rod".equals(exactEnd.get(0)),
                "fuel rod produces EU on final durability tick before converting to depleted rod");

        // HIGH-1 regression: non-adjacent reactor_heat_vent cannot mask Phase-1 hull heat exceeding maxHeat.
        ReactorLayout bypassLayout = new ReactorLayout();
        bypassLayout.set(0, "quad_uranium_fuel_rod");
        bypassLayout.set(8, "reactor_heat_vent");
        ReactorState bypassState = new ReactorState(ReactorNode.defaultSpec(), bypassLayout);
        int bypassTicks = 0;
        while (!bypassState.melted() && bypassTicks < 10_000) {
            bypassState.tick(true);
            bypassTicks++;
        }
        check(bypassState.melted() && bypassState.tick(true) == 0,
                "reactor with uncooled quad rod and distant reactor_heat_vent still melts down");

        // LOW-2 regression: ReactorNode.depositPerTickEu clamps negative values when multiplier == 1.0.
        ReactorNode negGuardNode = new ReactorNode(new ReactorState(ReactorNode.defaultSpec()), VoltageTier.HV, 1_000);
        negGuardNode.restore(100);
        check(negGuardNode.depositPerTickEu(-50, 1.0) == 0 && negGuardNode.stored() == 100,
                "ReactorNode.depositPerTickEu ignores negative input at multiplier 1.0");

        System.out.println("ReactorTest: OK");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
