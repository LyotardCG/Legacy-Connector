package legacyconnector.vb1_7_3.net.minecraft.achievement;

import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;

/** Original Beta identities needed by legacy parent chains and furnace output callbacks. */
public final class Achievements {
    public static int minColumn,minRow,maxColumn,maxRow;
    public static final java.util.List<Achievement> ACHIEVEMENTS=new java.util.ArrayList<>();
    public static final Achievement OPEN_INVENTORY=vanilla(0,"openInventory",0,0,340,null).localOnly();
    public static final Achievement MINE_WOOD=vanilla(1,"mineWood",2,1,17,OPEN_INVENTORY);
    public static final Achievement CRAFT_WORKBENCH=vanilla(2,"buildWorkBench",4,-1,58,MINE_WOOD);
    public static final Achievement CRAFT_PICKAXE=vanilla(3,"buildPickaxe",4,2,270,CRAFT_WORKBENCH);
    public static final Achievement CRAFT_FURNACE=vanilla(4,"buildFurnace",3,4,62,CRAFT_PICKAXE);
    public static final Achievement ACQUIRE_IRON=vanilla(5,"acquireIron",1,4,265,CRAFT_FURNACE);
    public static final Achievement CRAFT_HOE=vanilla(6,"buildHoe",2,-3,290,CRAFT_WORKBENCH);
    public static final Achievement CRAFT_BREAD=vanilla(7,"makeBread",-1,-3,297,CRAFT_HOE);
    public static final Achievement CRAFT_CAKE=vanilla(8,"bakeCake",0,-5,354,CRAFT_HOE);
    public static final Achievement CRAFT_STONE_PICKAXE=vanilla(9,"buildBetterPickaxe",6,2,274,CRAFT_PICKAXE);
    public static final Achievement COOK_FISH=vanilla(10,"cookFish",2,6,350,CRAFT_FURNACE);
    public static final Achievement CRAFT_RAIL=vanilla(11,"onARail",2,3,66,ACQUIRE_IRON).challenge();
    public static final Achievement CRAFT_SWORD=vanilla(12,"buildSword",6,-1,268,CRAFT_WORKBENCH);
    public static final Achievement KILL_ENEMY=vanilla(13,"killEnemy",8,-1,352,CRAFT_SWORD);
    public static final Achievement KILL_COW=vanilla(14,"killCow",7,-3,334,CRAFT_SWORD);
    public static final Achievement FLY_PIG=vanilla(15,"flyPig",8,-4,329,KILL_COW).challenge();
    /** Earlier names of this shim, kept for its callers. */
    public static final Achievement BUILD_WORKBENCH=CRAFT_WORKBENCH,BUILD_PICKAXE=CRAFT_PICKAXE,BUILD_FURNACE=CRAFT_FURNACE;
    static{
        // the modern game has these two (and the open inventory, its first advancement); awarding one awards the game's
        ACQUIRE_IRON.mcc$native="story/smelt_iron";
        CRAFT_STONE_PICKAXE.mcc$native="story/upgrade_tools";
        // it has none for the rest, and only mods can still award them; their names left the game's language files
        unmatched(MINE_WOOD,"Getting Wood","Hit a tree until it gives wood");
        unmatched(CRAFT_WORKBENCH,"Benchmarking","Make a workbench from planks");
        unmatched(CRAFT_PICKAXE,"Time to Mine!","Make a wooden pickaxe");
        unmatched(CRAFT_FURNACE,"Hot Topic","Make a furnace from cobblestone");
        unmatched(CRAFT_HOE,"Time to Farm!","Make a wooden hoe");
        unmatched(CRAFT_BREAD,"Bake Bread","Make bread from wheat");
        unmatched(CRAFT_CAKE,"The Lie","Make a cake");
        unmatched(COOK_FISH,"Delicious Fish","Cook a fish you caught");
        unmatched(CRAFT_RAIL,"On A Rail","Ride a minecart 1 km away from your starting point");
        unmatched(CRAFT_SWORD,"Time to Strike!","Make a wooden sword");
        unmatched(KILL_ENEMY,"Monster Hunter","Kill a monster");
        unmatched(KILL_COW,"Cow Tipper","Get leather from a cow");
        unmatched(FLY_PIG,"When Pigs Fly","Fly a pig off a cliff");
    }
    private static Achievement vanilla(int id,String name,int column,int row,int icon,Achievement parent){
        var a=new Achievement(id,name,column,row,new ItemStack(icon,1,0),parent,"legacyconnector");
        a.mcc$vanilla=true;
        return a.addStat();
    }
    private static void unmatched(Achievement achievement,String title,String description){
        achievement.mcc$unmatched=true;
        org.kylebeep.legacyconnector.vb1_7_3.AdvancementsB173.describe(achievement,title,description);
    }
    private Achievements(){}
}
