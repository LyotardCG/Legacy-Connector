package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** The forward stage A1 rows of round 10, area "other-mc" (blocks labelled {@code r10-other-mc}): they compose into the 1.16.5 chain's tables. */
class Stage1165OtherMcRowsTest {
    private static final String M = "org/kylepitcock/legacyconnector/v1_16_5/migrate/";
    private final Mc1201Tables t = Mc1201Tables.forSource("1.16.5");

    private Mc1201Tables.Call call(String key) {
        Mc1201Tables.Call c = t.calls.get(key);
        assertNotNull(c, key);
        return c;
    }

    @Test
    void crashReportRows() {
        assertEquals(M + "CrashReports1165", call("net/minecraft/CrashReport.saveToFile(Ljava/io/File;)Z").helper());
        assertEquals("getSystemDetails", call("net/minecraft/CrashReport.getSystemDetails()Lnet/minecraft/CrashReportCategory;").helperName());
        assertEquals("formatLocation", call("net/minecraft/CrashReportCategory.formatLocation(DDD)Ljava/lang/String;").helperName());
    }

    @Test
    void packRows() {
        assertEquals("getPackVersion", call("net/minecraft/WorldVersion.getPackVersion()I").helperName());
        assertEquals("newVanillaPack", call("net/minecraft/server/packs/VanillaPackResources.<init>([Ljava/lang/String;)V").helperName());
        assertEquals("newPackRepository", call("net/minecraft/server/packs/repository/PackRepository.<init>("
                + "Lorg/kylepitcock/legacyconnector/v1_19_2/migrate/PackConstructor1192;[Lorg/kylepitcock/legacyconnector/v1_19_2/migrate/RepositorySource1192;)V")
                .helperName());
        assertNotNull(call("net/minecraft/server/packs/FilePackResources.<init>(Ljava/io/File;)V@special"));
        assertEquals(M + "FolderRepositorySource1165", t.classes.get("net/minecraft/server/packs/repository/FolderRepositorySource"));
    }

    @Test
    void chunkStatusRows() {
        String status = "net/minecraft/world/level/chunk/status/ChunkStatus";
        assertEquals("SPAWN", t.fields.get(status + ".HEIGHTMAPS:L" + status + ";").newName());
        assertEquals("getStatusAroundFullChunk", call(status + ".getStatusAroundFullChunk(I)L" + status + ";").helperName());
        assertEquals("runUpdates", call("net/minecraft/world/level/lighting/LevelLightEngine.runUpdates(IZZ)I").helperName());
        assertEquals(M + "OtherMc1165.notSet", t.fields.get("net/minecraft/world/level/GameType.NOT_SET:Lnet/minecraft/world/level/GameType;").post());
    }

    @Test
    void standInsAndSingleMembers() {
        assertEquals(M + "TurtleNodeEvaluator1165", t.classes.get("net/minecraft/world/level/pathfinder/TurtleNodeEvaluator"));
        assertEquals(M + "ShulkerSharedHelper1165", t.classes.get("net/minecraft/world/ShulkerSharedHelper"));
        assertEquals("net/minecraft/recipebook/ServerPlaceRecipe", t.classes.get("net/minecraft/recipebook/ServerPlaceSmeltingRecipe"));
        assertEquals("getRightRot", call("com/mojang/math/Transformation.getRightRot()Lorg/joml/Quaternionf;").helperName());
        assertEquals("requires", call("net/minecraft/data/recipes/ShapelessRecipeBuilder.requires("
                + "Lorg/kylepitcock/legacyconnector/v1_17_1/migrate/Tag1171;)Lnet/minecraft/data/recipes/ShapelessRecipeBuilder;").helperName());
    }
}
