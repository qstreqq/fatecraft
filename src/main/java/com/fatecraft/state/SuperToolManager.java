package com.fatecraft.state;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public final class SuperToolManager {
    private static final ThreadLocal<Boolean> MINING = ThreadLocal.withInitial(() -> false);

    private SuperToolManager() {}

    public static ItemStack createSuperPickaxe10x10() {
        ItemStack stack = new ItemStack(Items.NETHERITE_PICKAXE);
        stack.setHoverName(Component.literal("§d§lСупер-кирка Судьбы §7(10x10)"));
        stack.enchant(Enchantments.BLOCK_EFFICIENCY, 7);
        stack.enchant(Enchantments.UNBREAKING, 5);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean("FateSuperPickaxe10x10", true);
        tag.putString("FateTool", "super_pickaxe_10x10");
        // lore-like marker via custom name is enough; lore NBT is annoying to build safely here.
        return stack;
    }

    public static boolean isSuperPickaxe10x10(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("FateSuperPickaxe10x10");
    }

    public static ItemStack createUpgraderItem() {
        // Try common ids/namespaces. The real Upgrader mod id is "upgrader".
        String[] ids = {
                "upgrader:upgrader",
                "upgrader:upgrade_tool",
                "upgrader:upgrade",
                "upgrader:tool",
                "upgrader:wrench",
                "upgrader:hammer"
        };
        for (String id : ids) {
            Optional<Item> it = BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(id));
            if (it.isPresent() && it.get() != Items.AIR) {
                return new ItemStack(it.get());
            }
        }
        // Fallback: any item from upgrader namespace
        for (ResourceLocation key : BuiltInRegistries.ITEM.keySet()) {
            if ("upgrader".equals(key.getNamespace())) {
                Item item = BuiltInRegistries.ITEM.get(key);
                if (item != null && item != Items.AIR) {
                    return new ItemStack(item);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isUpgraderItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key != null && "upgrader".equals(key.getNamespace());
    }

    public static void onSuperPickaxeBreak(ServerLevel level, ServerPlayer player, BlockPos origin) {
        if (MINING.get()) return;
        ItemStack held = player.getMainHandItem();
        if (!isSuperPickaxe10x10(held)) return;

        MINING.set(true);
        try {
            Direction facing = player.getDirection();
            Direction.Axis axis = facing.getAxis();
            // Mine a 10x10 plane perpendicular to the player's look direction.
            // We'll use 10x10 centered-ish: -5..4 in both axes.
            int min = -5;
            int max = 4;

            for (int a = min; a <= max; a++) {
                for (int b = min; b <= max; b++) {
                    BlockPos pos;
                    if (axis == Direction.Axis.Y) {
                        // looking up/down -> mine XZ plane
                        pos = origin.offset(a, 0, b);
                    } else if (axis == Direction.Axis.X) {
                        // looking east/west -> mine YZ plane
                        pos = origin.offset(0, a, b);
                    } else {
                        // looking north/south -> mine XY plane
                        pos = origin.offset(a, b, 0);
                    }
                    if (pos.equals(origin)) continue;
                    mineIfPossible(level, player, pos, held);
                }
            }
        } finally {
            MINING.set(false);
        }
    }

    private static void mineIfPossible(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack tool) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0) return; // unbreakable
        // Avoid breaking bedrock/portal-like nonsense by hardness check; keep it fun.
        // Only break blocks pickaxe is reasonably meant for? User asked for "super pickaxe" so be generous.
        level.destroyBlock(pos, true, player);
    }
}
