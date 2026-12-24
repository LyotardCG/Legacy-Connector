// Legacy ZenScript forms only a client shows (scenario zen-client-forms)
<liquid:iron>.addTooltip("Scenario: hot metal");
game.setLocalization("tile.tconstruct.seared.stone.name", "Scripted Seared Stone");
furnace.setFuel(<ore:lcScenarioFuel>, 1600);
<ore:lcScenarioFuel>.add(<minecraft:dirt>);
<tconstruct:seared>.hardness = 60;
