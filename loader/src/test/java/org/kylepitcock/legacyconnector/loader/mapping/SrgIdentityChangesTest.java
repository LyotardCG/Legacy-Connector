package org.kylepitcock.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** An SRG id keeps its older name unless 1.20.1 still gives it to the same member (same owner and descriptor). */
class SrgIdentityChangesTest {
    private static Path write(Path dir, String name, String text) throws IOException {
        Path p = dir.resolve(name);
        Files.writeString(p, text, StandardCharsets.UTF_8);
        return p;
    }

    @Test
    void renamesStayAndReassignedIdsAndLambdasAreListed(@TempDir Path dir) throws IOException {
        // 1.19.2: ArmorMaterial (obf bbx) has getDurabilityForSlot = m_7366_; Direction (obf gy) fromNormal = m_122378_; a lambda m_9000_
        Path oldTsrg = write(dir, "old.tsrg", """
                tsrg2 obf srg id
                bbx net/minecraft/src/C_1_ 1
                \ta (Lbbs;)I m_7366_ 7366
                \tb (Lbbs;)I m_7365_ 7365
                gy net/minecraft/src/C_2_ 2
                \ta (III)Lgy; m_122378_ 122378
                \tc ()V m_9000_ 9000
                \td I f_1_ 1
                """);
        Path oldClient = write(dir, "old.txt", """
                # comment
                net.minecraft.world.entity.EquipmentSlot -> bbs:
                net.minecraft.world.item.ArmorMaterial -> bbx:
                    int getDurabilityForSlot(net.minecraft.world.entity.EquipmentSlot) -> a
                    int getDefenseForSlot(net.minecraft.world.entity.EquipmentSlot) -> b
                net.minecraft.core.Direction -> gy:
                    net.minecraft.core.Direction fromNormal(int,int,int) -> a
                    void lambda$x$1() -> c
                    int data3d -> d
                """);
        // 1.20.1: m_7366_ is now getDefenseForType(ArmorItem.Type), m_122378_ fromDelta (same signature), the lambda renumbered, the field renamed
        Path newTsrg = write(dir, "new.tsrg", """
                tsrg2 obf srg id
                cdj net/minecraft/src/C_1_ 1
                \tb (Lcdk;)I m_7366_ 7366
                hz net/minecraft/src/C_2_ 2
                \ta (III)Lhz; m_122378_ 122378
                \tc ()V m_9000_ 9000
                \td I f_1_ 1
                """);
        Path newClient = write(dir, "new.txt", """
                net.minecraft.world.item.ArmorItem$Type -> cdk:
                net.minecraft.world.item.ArmorMaterial -> cdj:
                    int getDefenseForType(net.minecraft.world.item.ArmorItem$Type) -> b
                net.minecraft.core.Direction -> hz:
                    net.minecraft.core.Direction fromDelta(int,int,int) -> a
                    void lambda$x$3() -> c
                    int data3dValue -> d
                """);
        assertEquals(Set.of("m_7366_", "m_9000_"), SrgIdentityChanges.changed(oldTsrg, oldClient, newTsrg, newClient));
    }
}
