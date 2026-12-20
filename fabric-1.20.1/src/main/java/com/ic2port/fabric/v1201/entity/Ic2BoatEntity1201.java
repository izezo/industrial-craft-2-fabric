package com.ic2port.fabric.v1201.entity;

import com.ic2port.fabric.v1201.ModItems1201;
import com.ic2port.fabric.v1201.item.ChargeableItem1201;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v1201.item.ElectricArmorItem1201;
import com.ic2port.fabric.v1201.item.TreetapItem1201;
import com.ic2port.fabric.v1201.item.UtilityToolItem1201;
import net.minecraft.util.math.Vec3d;

/** IC2 Boat entity supporting rubber (fragile), carbon (fireproof/fast), and electric (EU-powered) variants. */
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

    @Override
    public boolean isFireImmune() {
        String k = boatKind();
        return KIND_ELECTRIC.equals(k) || KIND_CARBON.equals(k) || super.isFireImmune();
    }

    @Override
    public Item asItem() {
        Item item = ModItems1201.byId(boatKind() + "_boat");
        return item != null ? item : super.asItem();
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, net.minecraft.block.BlockState state, net.minecraft.util.math.BlockPos landedPosition) {
        if (onGround && fallDistance > 3.0f && !getWorld().isClient && !isRemoved()) {
            String kind = boatKind();
            if (KIND_RUBBER.equals(kind)) {
                Item broken = ModItems1201.byId("broken_rubber_boat");
                if (broken != null) dropItem(broken);
                discard();
            } else {
                dropItem(asItem());
                discard();
            }
        }
        if (onGround) onLanding();
    }

    @Override
    public void tick() {
        double preVelSq = getVelocity().horizontalLengthSquared();
        super.tick();
        World world = getWorld();
        String kind = boatKind();
        double stepSpeed = hasPrevServerPos ? Math.hypot(getX() - prevServerX, getZ() - prevServerZ) : 0.0;
        if (!world.isClient && KIND_RUBBER.equals(kind) && horizontalCollision
                && ((lastStepSpeed > 0.35 && stepSpeed < 0.08) || preVelSq > 0.14)) {
            Item broken = ModItems1201.byId("broken_rubber_boat");
            if (broken != null) dropItem(broken);
            discard();
            return;
        }
        if ((KIND_ELECTRIC.equals(kind) || KIND_CARBON.equals(kind)) && isInLava()) {
            var v = getVelocity();
            setVelocity(v.x, Math.min(0.08, v.y + 0.06), v.z);
        }
        if (hasPassengers() && getControllingPassenger() instanceof PlayerEntity rider) {
            if (KIND_CARBON.equals(kind)) {
                if (rider.isOnFire()) rider.extinguish();
                if (isTouchingWater()) {
                    var v = getVelocity().multiply(1.03, 1.0, 1.03);
                    double maxSq = 0.35 * 0.35;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxSq) {
                        double scale = Math.sqrt(maxSq / hSq);
                        v = new Vec3d(v.x * scale, v.y, v.z * scale);
                    }
                    setVelocity(v);
                }
            } else if (KIND_ELECTRIC.equals(kind)) {
                if (rider.isOnFire()) rider.extinguish();
                boolean moving = (!world.isClient && hasPrevServerPos && stepSpeed > 0.002)
                        || getVelocity().horizontalLengthSquared() > 0.00001
                        || Math.abs(rider.forwardSpeed) > 0.01f
                        || Math.abs(rider.sidewaysSpeed) > 0.01f;
                boolean powered;
                if (world.isClient) {
                    powered = dataTracker.get(POWERED);
                } else {
                    if (moving) {
                        if (drainPlayerEu(rider, 4)) {
                            poweredGraceTicks = 4;
                            powered = true;
                        } else {
                            poweredGraceTicks = 0;
                            powered = false;
                        }
                    } else if (poweredGraceTicks > 0) {
                        poweredGraceTicks--;
                        powered = poweredGraceTicks > 0;
                    } else {
                        powered = false;
                    }
                    dataTracker.set(POWERED, powered);
                }
                if (powered) {
                    var v = getVelocity().multiply(1.06, 1.0, 1.06);
                    double maxSq = 0.68 * 0.68;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxSq) {
                        double scale = Math.sqrt(maxSq / hSq);
                        v = new Vec3d(v.x * scale, v.y, v.z * scale);
                    }
                    setVelocity(v);
                } else if (moving) {
                    // Unpowered electric boat accelerates at 0.25x normal speed
                    var v = getVelocity();
                    setVelocity(v.x * 0.25, v.y, v.z * 0.25);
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
        for (int i = 0; i < player.getInventory().armor.size(); i++) {
            ItemStack armor = player.getInventory().armor.get(i);
            if (armor.getItem() instanceof ElectricArmorItem1201 e
                    && e.spec().hasEffect(ArmorCatalog.Effect.PACK_CHARGE)
                    && ChargeableItem1201.charge(armor) >= amount
                    && ChargeableItem1201.extract(armor, amount) >= amount) {
                return true;
            }
        }
        // Fallback to carried batteries/crystals (never drain tools/weapons/armors)
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!(st.getItem() instanceof ChargeableItem1201)) continue;
            if (st.getItem() instanceof TreetapItem1201) continue;
            if (st.getItem() instanceof UtilityToolItem1201 u
                    && u.kind() != UtilityToolItem1201.Kind.TOOLBOX) continue;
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
