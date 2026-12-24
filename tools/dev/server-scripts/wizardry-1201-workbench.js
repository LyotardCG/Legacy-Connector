// Electroblob's Wizardry Redux 0.8.11 (1.20.1, #531): spell books bound to a wand through the arcane workbench menu; the wand's NBT must keep them
// (also after a copy and a save/load round trip) and the spell selection the mouse wheel sends must change the selected spell.
// run: cat lib.js wizardry-1201-workbench.js > run.js; ./gradlew runServerSubTest -PselfTests=false -PautostopTicks=200 -PserverTickScriptFrom=60 -PserverTickScript=<abs run.js>
function out(s) { log.info("SERVERSCRIPT: " + s); }
function tg(st) { return T("org.kylepitcock.legacyconnector.v1_20_1.migrate.ItemStackNbt").getTag(st); }
function rl(s) { return T("net.minecraft.resources.ResourceLocation").parse(s); }
if (tick == 0) {
  try {
    var BR = T("net.minecraft.core.registries.BuiltInRegistries");
    var names = [];
    BR.ITEM.keySet().forEach(function (k) { if (k.getNamespace() == "ebwizardry" && /wand|spell_book/.test(k.getPath())) names.push(k.getPath()); });
    out("items: " + names.join(","));
    var level = server.overworld();
    var sp = realPlayer("EBW");
    var BP = T("net.minecraft.core.BlockPos");
    var pos = new BP(8, 100, 8);
    level.getChunk(0, 0);
    level.setBlock(pos, BR.BLOCK.get(rl("ebwizardry:arcane_workbench")).defaultBlockState(), 3);
    var be = level.getBlockEntity(pos);
    out("block entity " + be.getClass().getName());
    var IS = T("net.minecraft.world.item.ItemStack");
    var C = T("com.binaris.wizardry.content.menu.ArcaneWorkbenchMenu");
    var menu = new C(1, sp.getInventory(), be);
    out("slots " + menu.slots.size());
    var Services = T("com.binaris.wizardry.core.platform.Services");
    var U = T("com.binaris.wizardry.api.content.util.RegistryUtils");
    var H = T("com.binaris.wizardry.api.content.util.CastItemDataHelper");
    var wand = new IS(BR.ITEM.get(rl("ebwizardry:wand_advanced")), 1);
    menu.getSlot(C.CENTRE_SLOT).set(wand);
    out("wand in centre slot: " + menu.getSlot(C.CENTRE_SLOT).getItem() + " spells before " + H.getSpells(wand));
    var spells = ["ebwizardry:magic_missile", "ebwizardry:ignite", "ebwizardry:flame_ray"];
    var n = 0;
    spells.forEach(function (s) {
      var sp1 = Services.REGISTRY_UTIL.getSpell(rl(s));
      if (sp1 == null) { out("no spell " + s); return; }
      var book = U.setSpell(new IS(BR.ITEM.get(rl("ebwizardry:spell_book")), 1), sp1);
      menu.getSlot(n++).set(book);
    });
    menu.broadcastChanges();
    menu.onApplyButtonPressed(sp);
    var w2 = menu.getSlot(C.CENTRE_SLOT).getItem();
    out("after apply: spells " + H.getSpells(w2) + " tag=" + tg(w2));
    var cp = w2.copy();
    out("copy spells " + H.getSpells(cp) + " tag=" + tg(cp));
    var prov = server.registryAccess();
    var saved = w2.save(prov);
    out("saved " + saved);
    var back = IS.parse(prov, saved).orElse(IS.EMPTY);
    out("reloaded spells " + H.getSpells(back) + " tag=" + tg(back));
    // what the client would be sent: the slot's remote copy must differ from the changed stack
    out("selected before " + H.getCurrentSpell(w2));
    w2.getItem().selectNextSpell(w2);
    out("selected after next " + H.getCurrentSpell(w2) + " tag=" + tg(w2));
    // the wand in the player's hand, selection through the packet's server handler
    sp.setItemInHand(T("net.minecraft.world.InteractionHand").MAIN_HAND, w2);
    out("main hand spells " + H.getSpells(sp.getMainHandItem()) + " wandInUse " + T("com.binaris.wizardry.api.content.util.EntityUtil").getWandInUse(sp));
    // the packet path the client's Apply button and the spell wheel use: ControlInputPacketC2S.handleServer(server, player)
    var CT = T("com.binaris.wizardry.core.networking.c2s.ControlInputPacketC2S$ControlType");
    var PK = T("com.binaris.wizardry.core.networking.c2s.ControlInputPacketC2S");
    var wand2 = new IS(BR.ITEM.get(rl("ebwizardry:wand_advanced")), 1);
    var menu2 = new C(2, sp.getInventory(), be);
    menu2.getSlot(C.CENTRE_SLOT).set(wand2);
    var book2 = U.setSpell(new IS(BR.ITEM.get(rl("ebwizardry:spell_book")), 1), Services.REGISTRY_UTIL.getSpell(rl("ebwizardry:ignite")));
    menu2.getSlot(0).set(book2);
    sp.containerMenu = menu2;
    new PK(CT.APPLY_BUTTON).handleServer(server, sp);
    out("packet apply: wand " + H.getSpells(menu2.getSlot(C.CENTRE_SLOT).getItem()));
    var buf = new (T("net.minecraft.network.FriendlyByteBuf"))(T("io.netty.buffer.Unpooled").buffer());
    new PK(CT.NEXT_SPELL_KEY).encode(buf);
    var dec = new PK(buf);
    out("packet roundtrip ok " + dec);
    sp.setItemInHand(T("net.minecraft.world.InteractionHand").MAIN_HAND, menu2.getSlot(C.CENTRE_SLOT).getItem());
    new PK(CT.NEXT_SPELL_KEY).handleServer(server, sp);
    out("packet next: selected " + H.getCurrentSpell(sp.getMainHandItem()));
  } catch (e) {
    var s = "" + e;
    try { var st = e.getStackTrace ? e.getStackTrace() : e.javaException.getStackTrace(); for (var i = 0; i < st.length && i < 12; i++) s += "\n   at " + st[i]; } catch (x) {}
    out("EXC " + s);
  }
}
