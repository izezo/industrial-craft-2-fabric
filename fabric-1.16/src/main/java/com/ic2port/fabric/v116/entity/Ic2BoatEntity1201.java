package com.ic2port.fabric.v116.entity;

import com.ic2port.fabric.v116.ModItems1201;
import com.ic2port.fabric.v116.item.ChargeableItem1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.tag.FluidTags;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v116.item.ElectricArmorItem1201;
import com.ic2port.fabric.v116.item.TreetapItem1201;
import com.ic2port.fabric.v116.item.UtilityToolItem1201;
import net.minecraft.util.math.Vec3d;

/** IC2 Boat entity supporting rubber (fragile), carbon (durable/fast), and electric (lava-proof/EU-powered) variants. */
public final class Ic2BoatEntity1201 extends BoatEntity {
    public static final String KIND_RUBBER = "rubber";
    public static final String KIND_CARBON = "carbon";
    public static final String KIND_ELECTRIC = "electric";

    private static final TrackedData<String> BOAT_KIND = DataTracker.registerData(
            Ic2BoatEntity1201.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> POWERED = DataTracker.registerData(
            Ic2BoatEntity1201.class, TrackedDataHandlerRegistry.BOOLEAN);
    private double prevServerX;
    private double prevServerZ;
    private double lastStepSpeed;
    private boolean hasPrevServerPos;
    private int poweredGraceTicks;

    public Ic2BoatEntity1201(EntityType<? extends BoatEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(BOAT_KIND, KIND_RUBBER);
        dataTracker.startTracking(POWERED, false);
    }

    public String boatKind() {
        String k = dataTracker.get(BOAT_KIND);
        if (KIND_CARBON.equals(k) || KIND_ELECTRIC.equals(k)) return k;
        return KIND_RUBBER;
    }

    public void setBoatKind(String kind) {
        if (KIND_CARBON.equals(kind) || KIND_ELECTRIC.equals(kind)) {
            dataTracker.set(BOAT_KIND, kind);
        } else {
            dataTracker.set(BOAT_KIND, KIND_RUBBER);
        }
    }

    public boolean canFloatOnLava() {
        return KIND_ELECTRIC.equals(boatKind());
    }

    @Override
    public boolean isFireImmune() {
        return canFloatOnLava() || super.isFireImmune();
    }

    @Override
    public Item asItem() {
        Item item = ModItems1201.byId(boatKind() + "_boat");
        return item != null ? item : super.asItem();
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, net.minecraft.block.BlockState state, net.minecraft.util.math.BlockPos landedPosition) {
        if (isTouchingWater() || isInLava()) {
            fallDistance = 0.0f;
            if (onGround) fallDistance = 0.0f;
            return;
        }
        if (!onGround && heightDifference < 0.0) {
            fallDistance = (float) (fallDistance - heightDifference);
        }
        if (onGround && fallDistance > 3.0f && !this.world.isClient && !this.removed) {
            if (this.world.getGameRules().getBoolean(GameRules.DO_ENTITY_DROPS)) {
                String kind = boatKind();
                if (KIND_RUBBER.equals(kind)) {
                    Item broken = ModItems1201.byId("broken_rubber_boat");
                    if (broken != null) dropItem(broken);
                } else {
                    dropItem(asItem());
                }
            }
            remove();
        }
        if (onGround) fallDistance = 0.0f;
    }

    @Override
    public void tick() {
        net.minecraft.util.math.Vec3d preVel = getVelocity();
        double preVelSq = preVel.x * preVel.x + preVel.z * preVel.z;
        super.tick();
        World world = this.world;
        String kind = boatKind();
        double stepSpeed = hasPrevServerPos ? Math.hypot(getX() - prevServerX, getZ() - prevServerZ) : 0.0;
        if (!world.isClient && KIND_RUBBER.equals(kind) && horizontalCollision
                && ((lastStepSpeed > 0.35 && stepSpeed < 0.08) || preVelSq > 0.14)) {
            if (world.getGameRules().getBoolean(GameRules.DO_ENTITY_DROPS)) {
                Item broken = ModItems1201.byId("broken_rubber_boat");
                if (broken != null) dropItem(broken);
            }
            remove();
            return;
        }
        if (KIND_ELECTRIC.equals(kind)) {
            if (isOnFire()) extinguish();
            if (isInLava()) fallDistance = 0.0f;
            if (isInLava() && !isSubmergedIn(FluidTags.LAVA) && !isSubmergedInWater()) {
                for (Entity passenger : getPassengerList()) {
                    if (passenger.isOnFire()) passenger.extinguish();
                }
            }
        }
        //? if >=1.19.4 {
        /*if (hasPassengers() && getControllingPassenger() instanceof PlayerEntity rider) {
        *///?} else {
        if (hasPassengers() && getPrimaryPassenger() instanceof PlayerEntity) { PlayerEntity rider = (PlayerEntity) (getPrimaryPassenger()); 
        //?}
            if (KIND_CARBON.equals(kind)) {
                if (isTouchingWater()) {
                    Vec3d v = getVelocity().multiply(1.03, 1.0, 1.03);
                    double maxSq = 0.35 * 0.35;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxSq) {
                        double scale = Math.sqrt(maxSq / hSq);
                        v = new Vec3d(v.x * scale, v.y, v.z * scale);
                    }
                    setVelocity(v);
                }
            } else if (KIND_ELECTRIC.equals(kind)) {
                boolean onLiquid = isTouchingWater() || isInLava();
                boolean riderInput = isPaddleMoving(0) || isPaddleMoving(1)
                        || Math.abs(rider.forwardSpeed) > 0.01f
                        || Math.abs(rider.sidewaysSpeed) > 0.01f;
                boolean moving = riderInput && (onLiquid || getVelocity().lengthSquared() > 0.00001);
                boolean powered;
                if (world.isClient) {
                    powered = dataTracker.get(POWERED);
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
                    dataTracker.set(POWERED, powered);
                }
                if (onLiquid) {
                    if (powered) {
                        Vec3d v = getVelocity().multiply(1.06, 1.0, 1.06);
                        double maxSq = 0.68 * 0.68;
                        double hSq = v.x * v.x + v.z * v.z;
                        if (hSq > maxSq) {
                            double scale = Math.sqrt(maxSq / hSq);
                            v = new Vec3d(v.x * scale, v.y, v.z * scale);
                        }
                        setVelocity(v);
                    } else if (moving) {
                        // Unpowered electric boat moves slowly (cap speed instead of collapsing to 0 each tick)
                        Vec3d v = getVelocity();
                        double maxUnpoweredSq = 0.12 * 0.12;
                        double hSq = v.x * v.x + v.z * v.z;
                        if (hSq > maxUnpoweredSq) {
                            double scale = Math.sqrt(maxUnpoweredSq / hSq);
                            setVelocity(v.x * scale, v.y, v.z * scale);
                        }
                    }
                } else {
                    Vec3d v = getVelocity();
                    double maxLandSq = 0.45 * 0.45;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxLandSq) {
                        double scale = Math.sqrt(maxLandSq / hSq);
                        setVelocity(v.x * scale, v.y, v.z * scale);
                    }
                }
            }
        } else if (!world.isClient) {
            poweredGraceTicks = 0;
            if (dataTracker.get(POWERED)) {
                dataTracker.set(POWERED, false);
            }
        }
        if (!world.isClient) {
            prevServerX = getX();
            prevServerZ = getZ();
            lastStepSpeed = stepSpeed;
            hasPrevServerPos = true;
        }
    }

    private static boolean drainPlayerEu(PlayerEntity player, long amount) {
        // Prefer worn energy packs (BatPack / AdvBatPack / EnergyPack / Lappack)
        for (int i = 0; i < player.inventory.armor.size(); i++) {
            ItemStack armor = player.inventory.armor.get(i);
            if (armor.getItem() instanceof ElectricArmorItem1201
                    && ((ElectricArmorItem1201) (armor.getItem())).spec().hasEffect(ArmorCatalog.Effect.PACK_CHARGE)
                    && ChargeableItem1201.charge(armor) >= amount
                    && ChargeableItem1201.extract(armor, amount) >= amount) { ElectricArmorItem1201 e = (ElectricArmorItem1201) (armor.getItem()); 
                return true;
            }
        }
        // Fallback to carried batteries/crystals (never drain tools/weapons/armors)
        for (int i = 0; i < player.inventory.size(); i++) {
            ItemStack st = player.inventory.getStack(i);
            if (!(st.getItem() instanceof ChargeableItem1201)) continue;
            if (st.getItem() instanceof TreetapItem1201) continue;
            if (st.getItem() instanceof UtilityToolItem1201
                    && ((UtilityToolItem1201) (st.getItem())).kind() != UtilityToolItem1201.Kind.TOOLBOX) { UtilityToolItem1201 u = (UtilityToolItem1201) (st.getItem()); continue; }
            if (ChargeableItem1201.charge(st) >= amount
                    && ChargeableItem1201.extract(st, amount) >= amount) return true;
        }
        return false;
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("Ic2BoatKind", boatKind());
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Ic2BoatKind")) setBoatKind(nbt.getString("Ic2BoatKind"));
    }
}
