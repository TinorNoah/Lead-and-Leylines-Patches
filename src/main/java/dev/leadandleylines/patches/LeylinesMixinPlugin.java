package dev.leadandleylines.patches;

import com.bawnorton.mixinsquared.canceller.MixinCancellerRegistrar;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class LeylinesMixinPlugin implements IMixinConfigPlugin {
    private static final String REPLICATION_TAB_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientReplicationCreativeTabRegistryMixin";
    private static final String SODIUM_VERTEX_WRITER_MIXIN =
        "dev.leadandleylines.patches.mixin.SodiumVertexBufferWriterCompatMixin";
    private static final String TACZ_PACK_UPGRADER_MIXIN =
        "dev.leadandleylines.patches.mixin.TaczPackUpgraderRecipeDirMixin";
    private static final String KRYZENTH_ROYAL_ARMOR_MIXIN =
        "dev.leadandleylines.patches.mixin.ServerKryzenthRoyalArmorMixin";
    private static final String KRYZENTH_CAPE_LAYER_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientKryzenthCapeLayerMixin";
    private static final String MORECULLING_LAZY_SHAPE_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientMoreCullingLazyShapeCacheMixin";
    private static final String PATAKOS_CONFIG_PATH_MIXIN =
        "dev.leadandleylines.patches.mixin.PatakosBossesConfigPathMixin";
    private static final String TACTICAL_BREACHING_HEAT_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientTacticalBreachingHeatGuardMixin";
    private static final String TACTICAL_BREACHING_LOG_MIXIN =
        "dev.leadandleylines.patches.mixin.TacticalBreachingGunshotLogMixin";
    private static final String IRIS_SKIP_SPECULAR_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientIrisSkipBlocksSpecularMixin";
    private static final String SINGULO_ARSENAL_JEI_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientSinguloArsenalJeiNullResultMixin";
    private static final String MANA_SUB_ZERO_ARMOR_MIXIN =
        "dev.leadandleylines.patches.mixin.ClientManaSubZeroArmorRendererMixin";
    private static final String CREATE_COLLISION_AXIS_MIXIN =
        "dev.leadandleylines.patches.mixin.CreateCollisionAxisMixin";
    private static final String JDT_MACHINE_DROP_MIXIN =
        "dev.leadandleylines.patches.mixin.JustDireThingsMachineDropMixin";
    private static final String JDT_CATCHER_MIXIN =
        "dev.leadandleylines.patches.mixin.JustDireThingsCreatureCatcherMixin";
    private static final String JDT_ITEM_FILTER_MIXIN =
        "dev.leadandleylines.patches.mixin.JustDireThingsItemFilterMixin";
    private static final String JDT_SENSOR_MIXIN =
        "dev.leadandleylines.patches.mixin.JustDireThingsSensorLivingMixin";
    private static final String AE2_NOT_LOADED_MIXIN =
        "dev.leadandleylines.patches.mixin.Ae2NotLoadedMixin";
    private static final String AE2_LOOKUP_MIXIN =
        "dev.leadandleylines.patches.mixin.Ae2BlockEntityLookupMixin";
    private static final String EXTENDED_AE_MATRIX_MIXIN =
        "dev.leadandleylines.patches.mixin.ExtendedAeMatrixShapeUpdateMixin";
    private static final String JDT_CLICKER_MIXIN =
        "dev.leadandleylines.patches.mixin.JustDireThingsClickerSweepMixin";
    private static final String KRYZENTH_JEI_MIXIN =
        "dev.leadandleylines.patches.mixin.KryzenthJeiMobInfoMixin";
    private static final String ARS_SOURCE_CAP_MIXIN =
        "dev.leadandleylines.patches.mixin.ArsNouveauSourceCapMixin";
    private static final String WOVER_RACE_MIXIN =
        "dev.leadandleylines.patches.mixin.WoverNumericProviderRaceMixin";
    private static final String ARMAGEDDON_TOOL_LOCK_MIXIN =
        "dev.leadandleylines.patches.mixin.ArmageddonMachineToolLockMixin";
    private static final String APPEND_HOVER_TEXT_DESC =
        "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/List;Lnet/minecraft/world/item/TooltipFlag;)V";
    private static final String VERTEX_BUFFER_WRITER =
        "net/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter";
    private static final String VERTEX_PUSH_DESC =
        "(Lorg/lwjgl/system/MemoryStack;JILcom/mojang/blaze3d/vertex/VertexFormat;)V";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        LoadingModList mods = LoadingModList.get();
        return switch (mixinClassName) {
            case REPLICATION_TAB_MIXIN -> mods.getModFileById("replication") != null;
            case SODIUM_VERTEX_WRITER_MIXIN -> mods.getModFileById("sodium") != null;
            case TACZ_PACK_UPGRADER_MIXIN -> mods.getModFileById("taczpackupgrader") != null;
            case KRYZENTH_ROYAL_ARMOR_MIXIN -> mods.getModFileById("kryzenth") != null;
            case KRYZENTH_CAPE_LAYER_MIXIN, KRYZENTH_JEI_MIXIN -> mods.getModFileById("kryzenth") != null;
            case ARS_SOURCE_CAP_MIXIN -> mods.getModFileById("ars_nouveau") != null;
            case WOVER_RACE_MIXIN -> mods.getModFileById("wover") != null;
            case ARMAGEDDON_TOOL_LOCK_MIXIN -> mods.getModFileById("armageddon_mod") != null;
            case MORECULLING_LAZY_SHAPE_MIXIN -> mods.getModFileById("moreculling") != null;
            case PATAKOS_CONFIG_PATH_MIXIN -> mods.getModFileById("patakos_bosses") != null;
            case TACTICAL_BREACHING_HEAT_MIXIN -> mods.getModFileById("tacz_tactical_breaching") != null;
            case TACTICAL_BREACHING_LOG_MIXIN -> mods.getModFileById("tacz_tactical_breaching") != null;
            case IRIS_SKIP_SPECULAR_MIXIN -> mods.getModFileById("iris") != null;
            case SINGULO_ARSENAL_JEI_MIXIN -> mods.getModFileById("singulo_arsenal") != null;
            case MANA_SUB_ZERO_ARMOR_MIXIN -> mods.getModFileById("mana_sub_zero") != null;
            case CREATE_COLLISION_AXIS_MIXIN -> mods.getModFileById("create") != null;
            case AE2_NOT_LOADED_MIXIN, AE2_LOOKUP_MIXIN -> mods.getModFileById("ae2") != null;
            case EXTENDED_AE_MATRIX_MIXIN -> mods.getModFileById("extendedae") != null;
            case JDT_MACHINE_DROP_MIXIN, JDT_CATCHER_MIXIN, JDT_ITEM_FILTER_MIXIN, JDT_SENSOR_MIXIN, JDT_CLICKER_MIXIN ->
                mods.getModFileById("justdirethings") != null;
            default -> true;
        };
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.equals(SODIUM_VERTEX_WRITER_MIXIN)) {
            bridgeSodiumVertexBufferWriter(targetClass);
        } else if (mixinClassName.equals(KRYZENTH_ROYAL_ARMOR_MIXIN)) {
            stubAppendHoverText(targetClass);
        }
    }

    private static void stubAppendHoverText(ClassNode targetClass) {
        MethodNode method = findMethod(targetClass, "appendHoverText", APPEND_HOVER_TEXT_DESC);
        if (method == null) return;
        method.instructions.clear();
        if (method.tryCatchBlocks != null) method.tryCatchBlocks.clear();
        if (method.localVariables != null) method.localVariables.clear();
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 0;
        method.maxLocals = 5;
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
