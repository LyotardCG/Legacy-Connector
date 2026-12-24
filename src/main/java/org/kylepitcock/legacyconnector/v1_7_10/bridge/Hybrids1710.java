package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import org.kylepitcock.legacyconnector.core.crossversion.Hybrid;

/**
 * Registers the hybrid blocks of other versions' add-ons that extend a 1.7.10 mod's block ({@link Hybrid}: a 1.12.2 add-on's red string block
 * that extends 1.7.10 Botania's). In 1.12.2 such a block was registered by the add-on's registry event under the add-on's name, and the parent
 * class did not register itself; a 1.7.10 parent's own registration (Botania's {@code setBlockName} calls {@code GameRegistry.registerBlock})
 * is held back, and the block registers here when the other version's registry gets it. A name already a 1.7.10 block's is a registry override
 * (Botania Tweaks' agglomeration plate as {@code botania:terraplate}): the block takes that block's place, id and item, as a 1.7.10 block
 * replacing a registered block does ({@link BlockBridge#adoptModBlock}).
 */
final class Hybrids1710 implements Hybrid.Host {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/CrossVersion");
    private static final ThreadLocal<Boolean> REGISTERING = ThreadLocal.withInitial(() -> false);
    /** The name each held-back hybrid's parent registered it under (Botania's {@code setBlockName("terraPlate")}). */
    private static final java.util.Map<Object, String> HELD = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Whether 1.7.10's registry leaves {@code o} alone: a hybrid object, outside {@link #register}; the name asked for is kept. */
    static boolean heldBack(Object o, String name) {
        if (!(o instanceof Hybrid) || REGISTERING.get()) return false;
        if (name != null) HELD.put(o, name);
        return true;
    }

    /**
     * The name the hybrid's parent gave it: the name its parent's own registration asked for, in the namespace of the mod whose class the
     * parent is ({@code botania:terraPlate}). The parent's release for the other version named its blocks the same way (1.12.2 Botania's block
     * constructor set {@code botania:<name>}), which is what the add-on's code reads or overrides.
     */
    @Override
    public String defaultName(Object hybrid) {
        String name = HELD.get(hybrid);
        if (name == null || name.isEmpty()) return null;
        if (name.indexOf(':') > 0) return name;
        Class<?> parent = hybrid.getClass();
        while (parent != null && Hybrid.class.isAssignableFrom(parent)) parent = parent.getSuperclass();
        var owner = parent == null ? null : BlockBridge.ownerByPackage(parent);
        return owner == null || owner.legacyId == null ? null : owner.legacyId + ":" + name;
    }

    @Override
    public Object register(Object hybrid, String namespace, String path) {
        if (!(hybrid instanceof Block block)) return null;
        if (block.mcc$modern != null) return BlockBridge.modernBlock(block);
        Block taken = BlockBridge.byLooseName(namespace, path);
        if (taken != null && taken != block && BlockBridge.adoptModBlock(block, taken)) return BlockBridge.modernBlock(block);
        REGISTERING.set(true);
        try {
            BlockBridge.register(block, null, path, namespace, new Object[0]);
        } finally {
            REGISTERING.set(false);
        }
        return block.mcc$modern == null ? null : BlockBridge.modernBlock(block);
    }

    @Override
    public int registerUnclaimed() {
        java.util.List<java.util.Map.Entry<Object, String>> held;
        synchronized (HELD) {
            held = new java.util.ArrayList<>(HELD.entrySet());
        }
        int n = 0;
        for (var e : held) {
            if (!(e.getKey() instanceof Block block) || block.mcc$modern != null) continue;
            String name = defaultName(block);
            int colon = name == null ? -1 : name.indexOf(':');
            if (colon <= 0) continue;
            // only a block the parent's own block fields hold now: the parent's later release registered from those fields (an add-on that
            // swapped one in preInit); a hybrid only the add-on holds (ExtraBotany's creative-tab flower) was never registered there either
            Block taken = BlockBridge.byLooseName(name.substring(0, colon), name.substring(colon + 1));
            if (taken == null || taken == block || !heldBy(BlockBridge.constructedBy(taken), block)) continue;
            if (register(block, name.substring(0, colon), name.substring(colon + 1)) == null) continue;
            n++;
            LOG.info("Registered {} as {} in the place of the block registered there: a field of {} holds it now, which its parent's release for "
                    + "the add-on's version registered", block.getClass().getName(), name, BlockBridge.constructedBy(taken).getName());
        }
        return n;
    }

    /** Whether a static field of {@code holder} holds {@code value}. */
    private static boolean heldBy(Class<?> holder, Object value) {
        if (holder == null) return false;
        for (java.lang.reflect.Field f : holder.getDeclaredFields()) {
            if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive() || !f.getType().isInstance(value)) continue;
            try {
                f.setAccessible(true);
                if (f.get(null) == value) return true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                // a field this layer cannot read: not evidence
            }
        }
        return false;
    }

    @Override
    public Object registerItemBlock(Object hybridBlock, String namespace, String path) {
        if (!(hybridBlock instanceof Block block) || block.mcc$modern == null) return null;
        return BlockBridge.plainItemBlock(block);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void registerTileClass(Class<?> tileClass, String id) {
        if (legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity.class.isAssignableFrom(tileClass)) {
            legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity.addMapping(
                    (Class<? extends legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity>) tileClass, id);
        }
    }

    @Override
    public void translationKey(Object hybrid, String key) {
        // the parent's setBlockName may register the block again: held back (heldBack), so only the name is set
        if (hybrid instanceof Block block) block.setBlockName(key);
    }

    @Override
    public Hybrid.Hosted hostTile(Object outer, Object tile) {
        if (!(outer instanceof net.minecraft.world.level.block.entity.BlockEntity be) || !(tile instanceof legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity te)) return null;
        return org.kylepitcock.legacyconnector.v1_7_10.adapter.ForeignHost1710.of(be, te);
    }
}
