package com.ic2port.fabric.v115;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v115.item.ChargeableItem1201;
import com.ic2port.fabric.v115.item.ElectricArmorItem1201;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.SpecialRecipeSerializer;
//? if >=1.19.3 {
/*/^ crc ^/
*///?}
//? if >=1.19.4 {
/*import net.minecraft.registry.DynamicRegistryManager;
*///?}
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.item.ArmorItem;

/**
 * Special crafting recipe combining an electric chestplate, a jetpack,
 * and a {@code jetpack_attachment_plate} to set {@code jetpackAttached=true}.
 */
public final class JetpackAttachRecipe1201 extends SpecialCraftingRecipe {
    public static final RecipeSerializer<JetpackAttachRecipe1201> SERIALIZER =
            new SpecialRecipeSerializer<>(JetpackAttachRecipe1201::new);

    //? if >=1.19.3 {
    /*public JetpackAttachRecipe1201(Identifier id, CraftingRecipeCategory category) {
        super(id, category);
    }
    *///?} else {
    public JetpackAttachRecipe1201(Identifier id) {
        super(id);
    }
    //?}

    @Override
    public boolean matches(CraftingInventory inventory, World world) {
        return findIngredients(inventory) != null;
    }

    //? if >=1.19.4 {
    /*@Override
    public ItemStack craft(CraftingInventory inventory, DynamicRegistryManager registryManager) {
        return doCraft(inventory);
    }
    *///?} else {
    @Override
    public ItemStack craft(CraftingInventory inventory) {
        return doCraft(inventory);
    }
    //?}

    private ItemStack doCraft(CraftingInventory inventory) {
        MatchedIngredients matched = findIngredients(inventory);
        if (matched == null) return ItemStack.EMPTY;
        ItemStack result = matched.chest.copy();
        result.setCount(1);
        ElectricArmorItem1201.setJetpackAttached(result, true);
        String jetpackPath = Reg119.ITEM.getId(matched.jetpack.getItem()).getPath();
        int fuel = ElectricArmorItem1201.getFuel(matched.jetpack);
        if (fuel > 0) ElectricArmorItem1201.addFuel(result, fuel);
        if ("electric_jetpack".equals(jetpackPath)) {
            result.getOrCreateTag().putBoolean("jetpackElectric", true);
            long jEu = ChargeableItem1201.charge(matched.jetpack);
            if (jEu > 0) {
                if (result.getItem() instanceof ElectricArmorItem1201 && ((ElectricArmorItem1201) (result.getItem())).spec().isElectric()) { ElectricArmorItem1201 armor = (ElectricArmorItem1201) (result.getItem()); 
                    ElectricArmorItem1201.setCharge(result, ElectricArmorItem1201.charge(result) + jEu);
                } else {
                    ChargeableItem1201.setCharge(result, jEu);
                }
            }
        } else {
            result.getOrCreateTag().putBoolean("jetpackElectric", false);
        }
        return result;
    }

    private static final class MatchedIngredients {
    private final ItemStack chest;
    private final ItemStack jetpack;
    private MatchedIngredients(ItemStack chest, ItemStack jetpack) {
        this.chest = chest;
        this.jetpack = jetpack;
    }
    public ItemStack chest() { return this.chest; }
    public ItemStack jetpack() { return this.jetpack; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MatchedIngredients)) return false;
        MatchedIngredients that = (MatchedIngredients) o;
        return java.util.Objects.equals(this.chest, that.chest) && java.util.Objects.equals(this.jetpack, that.jetpack);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.chest, this.jetpack); }
    @Override public String toString() { return "MatchedIngredients[chest=" + this.chest + ", jetpack=" + this.jetpack + "]"; }
}

    private static MatchedIngredients findIngredients(CraftingInventory inv) {
        ItemStack chest = null;
        ItemStack jetpack = null;
        String jetpackPath = null;
        boolean hasPlate = false;
        for (int i = 0; i < inv.getInvSize(); i++) {
            ItemStack st = inv.getInvStack(i);
            if (st.isEmpty()) continue;
            Identifier itemId = Reg119.ITEM.getId(st.getItem());
            boolean isIc2 = "ic2port".equals(itemId.getNamespace());
            String path = itemId.getPath();
            if (isIc2 && ("jetpack_attachment_plate".equals(path) || "electric_jetpack_attachment_plate".equals(path))) {
                if (hasPlate) return null;
                hasPlate = true;
            } else if (isIc2 && ("jetpack".equals(path) || "electric_jetpack".equals(path))) {
                if (jetpack != null) return null;
                jetpack = st;
                jetpackPath = path;
            } else if (st.getItem() instanceof ArmorItem
                    && com.ic2port.fabric.v115.util.Armor119.isChestplate(((ArmorItem) (st.getItem())))
                    && !(isIc2 && ("quantum_chestplate".equals(path)
                            || "hazmat_chestplate".equals(path)
                            || "hazmat_suit_piece".equals(path)))
                    && !ElectricArmorItem1201.isJetpackAttached(st)) { ArmorItem armor = (ArmorItem) (st.getItem()); 
                if (st.getItem() instanceof ElectricArmorItem1201) { ElectricArmorItem1201 ea = (ElectricArmorItem1201) (st.getItem()); 
                    ArmorCatalog.ArmorSpec sp = ea.spec();
                    if (sp.hasEffect(ArmorCatalog.Effect.FLIGHT)
                            || sp.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                            || sp.hasEffect(ArmorCatalog.Effect.PACK_CHARGE)
                            || sp.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) {
                        return null;
                    }
                }
                if (chest != null) return null;
                chest = st;
            } else {
                return null;
            }
        }
        if (chest == null || jetpack == null || !hasPlate) return null;
        return new MatchedIngredients(chest, jetpack);
    }

    @Override public boolean fits(int width, int height) { return width * height >= 3; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
}
