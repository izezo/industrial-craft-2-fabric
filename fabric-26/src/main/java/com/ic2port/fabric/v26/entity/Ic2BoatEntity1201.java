package com.ic2port.fabric.v26.entity;

import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.TreetapItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** IC2 Boat entity supporting rubber (fragile), carbon (durable/fast), and electric (lava-proof/EU-powered) variants. */
public final class Ic2BoatEntity1201 extends Boat {
    public static final String KIND_RUBBER = "rubber";
    public static final String KIND_CARBON = "carbon";
    public static final String KIND_ELECTRIC = "electric";

    private static final EntityDataAccessor<String> BOAT_KIND = SynchedEntityData.defineId(
            Ic2BoatEntity1201.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> POWERED = SynchedEntityData.defineId(
            Ic2BoatEntity1201.class, EntityDataSerializers.BOOLEAN);
    private double prevServerX;
    private double prevServerZ;
    private double lastStepSpeed;
    private boolean hasPrevServerPos;
    private int poweredGraceTicks;

    public Ic2BoatEntity1201(EntityType<? extends Boat> entityType, Level world) {
        super(entityType, world, () -> ModItems1201.byId("rubber_boat"));
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BOAT_KIND, KIND_RUBBER);
        builder.define(POWERED, false);
    }

    public String boatKind() {
        String k = entityData.get(BOAT_KIND);
        if (KIND_CARBON.equals(k) || KIND_ELECTRIC.equals(k)) return k;
        return KIND_RUBBER;
    }

    public void setBoatKind(String kind) {
        if (KIND_CARBON.equals(kind) || KIND_ELECTRIC.equals(kind)) {
            entityData.set(BOAT_KIND, kind);
        } else {
            entityData.set(BOAT_KIND, KIND_RUBBER);
        }
    }

    public boolean canFloatOnLava() {
        return KIND_ELECTRIC.equals(boatKind());
    }

    @Override
    public boolean fireImmune() {
        return canFloatOnLava() || super.fireImmune();
    }

    public Item boatItem() {
        Item item = ModItems1201.byId(boatKind() + "_boat");
        return item != null ? item : super.getDropItem();
    }

    //? if <26.4 {
    @Override
    protected void checkFallDamage(double heightDifference, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos landedPosition) {
        if (isInWater() || isInLava()) {
            fallDistance = 0.0f;
            if (onGround) resetFallDistance();
            return;
        }
        if (!onGround && heightDifference < 0.0) {
            fallDistance = (float) (fallDistance - heightDifference);
        }
    //? } else {
    /*@Override
    protected void checkFallDamage(boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos landedPosition) {
        if (isInWater() || isInLava()) {
            fallDistance = 0.0f;
            if (onGround) resetFallDistance();
            return;
        }*///? }
        if (onGround && fallDistance > 3.0f && com.ic2port.fabric.v26.util.World121.entityWorld(this) instanceof net.minecraft.server.level.ServerLevel swd && !isRemoved()) {
            if (com.ic2port.fabric.v26.util.World121.doEntityDrops(swd)) {
                String kind = boatKind();
                if (KIND_RUBBER.equals(kind)) {
                    Item broken = ModItems1201.byId("broken_rubber_boat");
                    if (broken != null) spawnAtLocation(swd, broken);
                } else {
                    spawnAtLocation(swd, boatItem());
                }
            }
            discard();
        }
        if (onGround) resetFallDistance();
    }

    @Override
    public void tick() {
        double preVelSq = getDeltaMovement().horizontalDistanceSqr();
        super.tick();
        Level world = com.ic2port.fabric.v26.util.World121.entityWorld(this);
        String kind = boatKind();
        double stepSpeed = hasPrevServerPos ? Math.hypot(getX() - prevServerX, getZ() - prevServerZ) : 0.0;
        if (!world.isClientSide() && KIND_RUBBER.equals(kind) && horizontalCollision
                && ((lastStepSpeed > 0.35 && stepSpeed < 0.08) || preVelSq > 0.14)) {
            if (world instanceof net.minecraft.server.level.ServerLevel swd && com.ic2port.fabric.v26.util.World121.doEntityDrops(swd)) {
                Item broken = ModItems1201.byId("broken_rubber_boat");
                if (broken != null) spawnAtLocation(swd, broken);
            }
            discard();
            return;
        }
        if (KIND_ELECTRIC.equals(kind)) {
            if (isOnFire()) clearFire();
            if (isInLava()) fallDistance = 0.0f;
            if (isInLava() && !isEyeInFluid(FluidTags.LAVA) && !isUnderWater()) {
                for (Entity passenger : getPassengers()) {
                    if (passenger.isOnFire()) passenger.clearFire();
                }
            }
        }
        if (isVehicle() && getControllingPassenger() instanceof Player rider) {
            if (KIND_CARBON.equals(kind)) {
                if (isInWater()) {
                    var v = getDeltaMovement().multiply(1.03, 1.0, 1.03);
                    double maxSq = 0.35 * 0.35;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxSq) {
                        double scale = Math.sqrt(maxSq / hSq);
                        v = new Vec3(v.x * scale, v.y, v.z * scale);
                    }
                    setDeltaMovement(v);
                }
            } else if (KIND_ELECTRIC.equals(kind)) {
                boolean onLiquid = isInWater() || isInLava();
                boolean riderInput = getPaddleState(0) || getPaddleState(1)
                        || Math.abs(rider.zza) > 0.01f
                        || Math.abs(rider.xxa) > 0.01f;
                boolean moving = riderInput && (onLiquid || getDeltaMovement().horizontalDistanceSqr() > 0.00001);
                boolean powered;
                if (world.isClientSide()) {
                    powered = entityData.get(POWERED);
                } else {
                    if (onLiquid && riderInput) {
                        if (drainPlayerEu(rider, 4)) {
                            poweredGraceTicks = 4;
                            powered = true;
                        } else {
                            poweredGraceTicks = 0;
                            powered = false;
                        }
                    } else if (onLiquid && poweredGraceTicks > 0) {
                        poweredGraceTicks--;
                        powered = poweredGraceTicks > 0;
                    } else {
                        powered = false;
                    }
                    entityData.set(POWERED, powered);
                }
                if (onLiquid) {
                    if (powered) {
                        var v = getDeltaMovement().multiply(1.06, 1.0, 1.06);
                        double maxSq = 0.68 * 0.68;
                        double hSq = v.x * v.x + v.z * v.z;
                        if (hSq > maxSq) {
                            double scale = Math.sqrt(maxSq / hSq);
                            v = new Vec3(v.x * scale, v.y, v.z * scale);
                        }
                        setDeltaMovement(v);
                    } else if (moving) {
                        // Unpowered electric boat moves slowly (cap speed instead of collapsing to 0 each tick)
                        var v = getDeltaMovement();
                        double maxUnpoweredSq = 0.12 * 0.12;
                        double hSq = v.x * v.x + v.z * v.z;
                        if (hSq > maxUnpoweredSq) {
                            double scale = Math.sqrt(maxUnpoweredSq / hSq);
                            setDeltaMovement(v.x * scale, v.y, v.z * scale);
                        }
                    }
                } else {
                    var v = getDeltaMovement();
                    double maxLandSq = 0.45 * 0.45;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxLandSq) {
                        double scale = Math.sqrt(maxLandSq / hSq);
                        setDeltaMovement(v.x * scale, v.y, v.z * scale);
                    }
                }
            }
        } else if (!world.isClientSide()) {
            poweredGraceTicks = 0;
            if (entityData.get(POWERED)) {
                entityData.set(POWERED, false);
            }
        }
        if (!world.isClientSide()) {
            prevServerX = getX();
            prevServerZ = getZ();
            lastStepSpeed = stepSpeed;
            hasPrevServerPos = true;
        }
    }

    private static boolean drainPlayerEu(Player player, long amount) {
        // Prefer worn energy packs (BatPack / AdvBatPack / EnergyPack / Lappack)
        for (net.minecraft.world.entity.EquipmentSlot eq : new net.minecraft.world.entity.EquipmentSlot[]{
                net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            ItemStack armor = player.getItemBySlot(eq);
            if (armor.getItem() instanceof ElectricArmorItem1201 e
                    && e.spec().hasEffect(ArmorCatalog.Effect.PACK_CHARGE)
                    && ChargeableItem1201.charge(armor) >= amount
                    && ChargeableItem1201.extract(armor, amount) >= amount) {
                return true;
            }
        }
        // Fallback to carried batteries/crystals (never drain tools/weapons/armors)
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!(st.getItem() instanceof ChargeableItem1201)) continue;
            if (st.getItem() instanceof TreetapItem1201) continue;
            if (st.getItem() instanceof UtilityToolItem1201 u
                    && u.kind() != UtilityToolItem1201.Kind.TOOLBOX) continue;
            if (ChargeableItem1201.charge(st) >= amount
                    && ChargeableItem1201.extract(st, amount) >= amount) return true;
        }
        return false;
    }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput view) {
        super.addAdditionalSaveData(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2EntityNbt(_ic2Nbt);
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2EntityNbt(CompoundTag nbt) {nbt.putString("Ic2BoatKind", boatKind());
    }

    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput view) {
        super.readAdditionalSaveData(view);
        readIc2EntityNbt(com.ic2port.fabric.v26.util.View121.toNbt(view));
    }
    private void readIc2EntityNbt(CompoundTag nbt) {if (nbt.contains("Ic2BoatKind")) setBoatKind(com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "Ic2BoatKind"));
    }
}
