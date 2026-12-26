package org.kylebeep.legacyconnector.core.numbers;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.FriendlyByteBuf;
import org.apache.commons.lang3.tuple.Pair;
import org.kylebeep.legacyconnector.forge.compat.network.Payloads;
import org.slf4j.LoggerFactory;

/** Sends a joining client the world's numbers, before the first packet of any mod: compressed and in pieces, a big pack has tens of thousands of names. */
public final class NumbersSync {
    static final int PIECE = 256 * 1024;
    /** Far more than any pack's names; a server cannot make the client keep more. */
    private static final int MOST = 64 * 1024 * 1024;

    public record Piece(int index, int count, byte[] data) {
        void write(FriendlyByteBuf out) {
            out.writeVarInt(index).writeVarInt(count).writeByteArray(data);
        }

        static Piece read(FriendlyByteBuf in) {
            return new Piece(in.readVarInt(), in.readVarInt(), in.readByteArray(PIECE));
        }
    }

    private NumbersSync() {}

    /** Forge 1.20.1 has no configuration phase: the pieces go out in the login handshake, also before the first packet of any mod. */
    public static void register() {
        Joiner joiner = new Joiner();
        Payloads.login(Piece.class, Piece::write, Piece::read, local -> {
            // a client in the same game reads the same tables
            CompoundTag table = local ? new CompoundTag() : SavedNumbers.toSend();
            List<Pair<String, Piece>> out = new ArrayList<>();
            if (!table.isEmpty()) for (Piece piece : pieces(table)) out.add(Pair.of("numbers " + piece.index(), piece));
            return out;
        }, (piece, connection) -> {
            try {
                CompoundTag table = joiner.add(piece);
                if (table != null) SavedNumbers.onServersTable(table);
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("LegacyConnector/Numbers").error("The server's numbers of old blocks and items cannot be read", e);
                connection.disconnect(net.minecraft.network.chat.Component.literal("Legacy Connector: the server's list of block and item numbers cannot be read"));
            }
        });
    }

    static List<Piece> pieces(CompoundTag table) {
        byte[] all;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            NbtIo.writeCompressed(table, out);
            all = out.toByteArray();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        int count = (all.length + PIECE - 1) / PIECE;
        List<Piece> pieces = new ArrayList<>();
        for (int i = 0; i < count; i++) pieces.add(new Piece(i, count, Arrays.copyOfRange(all, i * PIECE, Math.min(all.length, (i + 1) * PIECE))));
        return pieces;
    }

    /** Puts the pieces together again. */
    static final class Joiner {
        private final ByteArrayOutputStream got = new ByteArrayOutputStream();
        private int next;

        /** The table with its last piece, else null. */
        synchronized CompoundTag add(Piece piece) throws IOException {
            if (piece.index() == 0) { // also after a join that broke off
                got.reset();
                next = 0;
            }
            if (piece.index() != next || piece.count() <= next || got.size() + piece.data().length > MOST) throw new IOException("piece " + piece.index() + " of " + piece.count());
            next++;
            got.write(piece.data());
            if (next < piece.count()) return null;
            byte[] all = got.toByteArray();
            got.reset();
            next = 0;
            try (var in = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(new ByteArrayInputStream(all))))) {
                return NbtIo.read(in, new NbtAccounter(8L * MOST));
            }
        }
    }
}
