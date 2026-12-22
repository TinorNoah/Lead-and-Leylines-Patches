package dev.leadandleylines.patches.appliedsticks;

import appeng.api.config.Actionable;
import appeng.api.features.GridLinkables;
import appeng.api.features.IGridLinkableHandler;
import appeng.api.ids.AEComponents;
import appeng.api.implementations.blockentities.IWirelessAccessPoint;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import mrbysco.constructionstick.ConstructionStick;
import mrbysco.constructionstick.api.IContainerHandler;
import mrbysco.constructionstick.containers.ContainerTrace;
import mrbysco.constructionstick.items.stick.ItemStick;
import mrbysco.constructionstick.items.stick.ItemStickBasic;
import mrbysco.constructionstick.registry.ModItems;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.registries.DeferredItem;

public final class AppliedSticksAE2 {
    public static final TagKey<Item> CONSTRUCTION_STICKS =
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("constructionstick", "construction_sticks"));

    private static final IGridLinkableHandler LINKABLE_HANDLER = new LinkableHandler();

    private AppliedSticksAE2() {}

    public static void register() {
        for (DeferredItem<ItemStick> stick : ModItems.STICKS) {
            GridLinkables.register(stick.get(), LINKABLE_HANDLER);
        }
        ConstructionStick.containerManager.register(new HandlerAE2());
    }

    public static boolean isLinkedToGrid(ItemStack stick) {
        return stick.getItem() instanceof ItemStickBasic && stick.has(AEComponents.WIRELESS_LINK_TARGET);
    }

    public static MEStorage getStorage(ItemStack stick, Player player) {
        GlobalPos pos = stick.get(AEComponents.WIRELESS_LINK_TARGET);
        if (pos == null || !(player instanceof ServerPlayer serverPlayer)) {
            return null;
        }
        MinecraftServer server = serverPlayer.getServer();
        if (server == null) {
            return null;
        }
        ServerLevel targetLevel = server.getLevel(pos.dimension());
        if (targetLevel == null || !targetLevel.isLoaded(pos.pos())) {
            return null;
        }
        BlockEntity blockEntity = targetLevel.getBlockEntity(pos.pos());
        if (!(blockEntity instanceof IWirelessAccessPoint accessPoint)) {
            return null;
        }
        IGrid grid = accessPoint.getGrid();
        if (grid == null) {
            return null;
        }
        return grid.getStorageService().getInventory();
    }

    private static final class LinkableHandler implements IGridLinkableHandler {
        @Override
        public boolean canLink(ItemStack stack) {
            return stack.getItem() instanceof ItemStickBasic;
        }

        @Override
        public void link(ItemStack itemStack, GlobalPos pos) {
            itemStack.set(AEComponents.WIRELESS_LINK_TARGET, pos);
        }

        @Override
        public void unlink(ItemStack itemStack) {
            itemStack.remove(AEComponents.WIRELESS_LINK_TARGET);
        }
    }

    private static final class HandlerAE2 implements IContainerHandler {
        @Override
        public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
            if (!inventoryStack.is(CONSTRUCTION_STICKS)) {
                return false;
            }
            boolean isHeld =
                ItemStack.isSameItemSameComponents(inventoryStack, player.getMainHandItem())
                    || ItemStack.isSameItemSameComponents(inventoryStack, player.getOffhandItem());
            return isHeld && isLinkedToGrid(inventoryStack) && getStorage(inventoryStack, player) != null;
        }

        @Override
        public int getSignature(Player player, ItemStack itemStack) {
            return 0;
        }

        @Override
        public int countItems(Player player, ContainerTrace containerTrace, ItemStack itemStack, ItemStack inventoryStack) {
            MEStorage storage = getStorage(inventoryStack, player);
            if (storage == null) {
                return 0;
            }
            AEItemKey key = AEItemKey.of(itemStack);
            if (key == null) {
                return 0;
            }
            long available = storage.extract(key, Integer.MAX_VALUE, Actionable.SIMULATE, IActionSource.ofPlayer(player));
            return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, available));
        }

        @Override
        public int useItems(Player player, ContainerTrace containerTrace, ItemStack itemStack, ItemStack inventoryStack, int count) {
            MEStorage storage = getStorage(inventoryStack, player);
            if (storage == null) {
                return count;
            }
            AEItemKey key = AEItemKey.of(itemStack);
            if (key == null) {
                return count;
            }
            IActionSource source = IActionSource.ofPlayer(player);
            long canExtract = storage.extract(key, count, Actionable.SIMULATE, source);
            if (canExtract <= 0) {
                return count;
            }
            long extracted = storage.extract(key, canExtract, Actionable.MODULATE, source);
            return count - (int) extracted;
        }
    }
}
