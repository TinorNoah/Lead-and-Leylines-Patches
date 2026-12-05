package dev.leadandleylines.patches;

import com.bawnorton.mixinsquared.canceller.MixinCancellerRegistrar;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class LeylinesMixinPlugin implements IMixinConfigPlugin {
    private static final String BACKPACK_AMMO_HUD_MIXIN =
        "dev.leadandleylines.patches.mixin.TaczBackpackAmmoHudMixin";
    private static final String REPLICATION_TAB_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientReplicationCreativeTabRegistryMixin";
    private static final String CELESTECH_WIKI_MIXIN =
        "dev.leadandleylines.patches.mixin.CelestechWikiNullRecipeResultMixin";
    private static final String SODIUM_VERTEX_WRITER_MIXIN =
        "dev.leadandleylines.patches.mixin.SodiumVertexBufferWriterCompatMixin";
    private static final String POINT_BLANK_HOTBAR_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientPointBlankHotbarCompatMixin";
    private static final String GUN_HUD = "com/tacz/guns/client/gui/overlay/GunHudOverlay";
    private static final String VERTEX_BUFFER_WRITER =
        "net/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter";
    private static final String VERTEX_PUSH_DESC =
        "(Lorg/lwjgl/system/MemoryStack;JILcom/mojang/blaze3d/vertex/VertexFormat;)V";
    // Military Backpack 2.1.0 injects at RETURN of this pre-1.2.0 TaCZ method, which 1.2.0 removed.
    private static final String INVENTORY_AMMO_NAME = "handleInventoryAmmo";
    private static final String INVENTORY_AMMO_DESC =
        "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Inventory;)V";
    private static final String CACHE_COUNT_DESC =
        "(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/item/ItemStack;"
            + "Lcom/tacz/guns/resource/pojo/data/gun/GunData;Lcom/tacz/guns/api/item/IGun;)V";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        LoadingModList mods = LoadingModList.get();
        return switch (mixinClassName) {
            case BACKPACK_AMMO_HUD_MIXIN ->
                mods.getModFileById("tacz") != null && mods.getModFileById("militarybackpack") != null;
            case REPLICATION_TAB_MIXIN -> mods.getModFileById("replication") != null;
            case CELESTECH_WIKI_MIXIN -> mods.getModFileById("celestech") != null;
            case SODIUM_VERTEX_WRITER_MIXIN -> mods.getModFileById("sodium") != null;
            case POINT_BLANK_HOTBAR_MIXIN -> PointBlankHotbarCanceller.shouldBridge();
            default -> true;
        };
    }

    // Runs before any mixin is merged or injected, so Military Backpack's injector finds the restored method.
    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.equals(SODIUM_VERTEX_WRITER_MIXIN)) {
            bridgeSodiumVertexBufferWriter(targetClass);
            return;
        }
        if (!mixinClassName.equals(BACKPACK_AMMO_HUD_MIXIN)) return;
        if (findMethod(targetClass, INVENTORY_AMMO_NAME, INVENTORY_AMMO_DESC) != null) return;

        MethodNode stub = new MethodNode(
            Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, INVENTORY_AMMO_NAME, INVENTORY_AMMO_DESC, null, null
        );
        stub.instructions.add(new InsnNode(Opcodes.RETURN));
        stub.maxLocals = 2;
        targetClass.methods.add(stub);

        // handleCacheCount refreshes the cached count only every 50 ms, so add backpack ammo right after that write.
        MethodNode cacheCount = findMethod(targetClass, "handleCacheCount", CACHE_COUNT_DESC);
        if (cacheCount == null) return;
        for (AbstractInsnNode insn : cacheCount.instructions) {
            if (insn instanceof FieldInsnNode field
                && field.getOpcode() == Opcodes.PUTSTATIC
                && field.owner.equals(GUN_HUD)
                && field.name.equals("cacheInventoryAmmoCount")) {
                InsnList call = new InsnList();
                call.add(new VarInsnNode(Opcodes.ALOAD, 1));
                call.add(new VarInsnNode(Opcodes.ALOAD, 0));
                call.add(new MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL,
                    "net/minecraft/world/entity/player/Player",
                    "getInventory",
                    "()Lnet/minecraft/world/entity/player/Inventory;",
                    false
                ));
                call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GUN_HUD, INVENTORY_AMMO_NAME, INVENTORY_AMMO_DESC, false));
                cacheCount.instructions.insert(field, call);
                cacheCount.maxStack = Math.max(cacheCount.maxStack, 2);
                return;
            }
        }
    }

    private static void bridgeSodiumVertexBufferWriter(ClassNode targetClass) {
        MethodNode sodiumPush = findMethod(targetClass, "sodium$push", VERTEX_PUSH_DESC);
        if (sodiumPush == null || findMethod(targetClass, "push", VERTEX_PUSH_DESC) != null) return;

        MethodNode pushBridge = new MethodNode(Opcodes.ACC_PUBLIC, "push", VERTEX_PUSH_DESC, null, null);
        pushBridge.instructions.add(delegateInterfaceCall("sodium$push"));
        pushBridge.maxStack = 6;
        pushBridge.maxLocals = 6;
        targetClass.methods.add(pushBridge);

        if ((sodiumPush.access & Opcodes.ACC_ABSTRACT) != 0 && sodiumPush.instructions.size() == 0) {
            sodiumPush.access &= ~Opcodes.ACC_ABSTRACT;
            sodiumPush.instructions.add(delegateInterfaceCall("push"));
            sodiumPush.maxStack = 6;
            sodiumPush.maxLocals = 6;
        }
    }

    private static InsnList delegateInterfaceCall(String methodName) {
        InsnList list = new InsnList();
        list.add(new VarInsnNode(Opcodes.ALOAD, 0));
        list.add(new VarInsnNode(Opcodes.ALOAD, 1));
        list.add(new VarInsnNode(Opcodes.LLOAD, 2));
        list.add(new VarInsnNode(Opcodes.ILOAD, 4));
        list.add(new VarInsnNode(Opcodes.ALOAD, 5));
        list.add(new MethodInsnNode(
            Opcodes.INVOKEINTERFACE, VERTEX_BUFFER_WRITER, methodName, VERTEX_PUSH_DESC, true
        ));
        list.add(new InsnNode(Opcodes.RETURN));
        return list;
    }

    private static MethodNode findMethod(ClassNode owner, String name, String desc) {
        for (MethodNode method : owner.methods) {
            if (method.name.equals(name) && method.desc.equals(desc)) return method;
        }
        return null;
    }

    @Override
    public void onLoad(String mixinPackage) {
        MixinCancellerRegistrar.register(new AppliedIndustrializationJadeCanceller());
        MixinCancellerRegistrar.register(new PointBlankHotbarCanceller());
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
