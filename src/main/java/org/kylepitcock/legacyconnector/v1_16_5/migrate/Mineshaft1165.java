package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;

/**
 * 1.16's {@code MineshaftPieces.Piece.getPlanksBlock()} and {@code getFenceBlock()}: the planks and fence of the piece's mineshaft type (1.18 moved
 * them to {@code MineshaftStructure.Type}). Mods read them through their own invokers (Supplementaries' mineshaft accessor, used by its corridor
 * support mixin: without them world generation stopped at the first mineshaft). The piece class and its {@code type} field are not public.
 */
public final class Mineshaft1165 {
    private Mineshaft1165() {}

    private static final VarHandle TYPE;

    static {
        try {
            Class<?> piece = Class.forName("net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces$MineShaftPiece");
            TYPE = MethodHandles.privateLookupIn(piece, MethodHandles.lookup()).findVarHandle(piece, "type", MineshaftStructure.Type.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static MineshaftStructure.Type type(StructurePiece piece) {
        return (MineshaftStructure.Type) TYPE.get(piece);
    }

    public static BlockState getPlanksBlock(StructurePiece piece) {
        return type(piece).getPlanksState();
    }

    public static BlockState getFenceBlock(StructurePiece piece) {
        return type(piece).getFenceState();
    }
}
