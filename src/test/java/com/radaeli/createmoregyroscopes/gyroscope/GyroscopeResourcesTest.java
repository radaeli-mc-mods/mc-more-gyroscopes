package com.radaeli.createmoregyroscopes.gyroscope;

import com.google.gson.*;
import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import com.electronwill.nightconfig.core.CommentedConfig;
import java.io.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GyroscopeResourcesTest {
    static final String NS="create_more_gyroscopes";
    static JsonObject json(String path) throws IOException {
        try(var stream=GyroscopeResourcesTest.class.getResourceAsStream("/"+path)) {
            assertNotNull(stream,path);
            return JsonParser.parseReader(new InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
    private static String blockstateKey(BlockState state) {
        return state.getValues().entrySet().stream()
                .map(e -> e.getKey().getName() + "=" + e.getValue().toString().toLowerCase(Locale.ROOT))
                .sorted().collect(java.util.stream.Collectors.joining(","));
    }
    @Test void everyShapeHasStatesModelsLootRecipeMassAndMiningTag() throws Exception {
        var masses=Map.of(
                GyroVariant.STANDARD,4.0,
                GyroVariant.SLAB,2.0,
                GyroVariant.INLINE,3.0,
                GyroVariant.MINI,1.0,
                GyroVariant.ELECTRIC,4.5,
                GyroVariant.PASSIVE,5.0,
                GyroVariant.MINI_BATTERY,1.5);
        var mineable=json("data/minecraft/tags/block/mineable/pickaxe.json").getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).collect(java.util.stream.Collectors.toSet());
        for(var holder:GyroscopeRegistry.blocks()) {
            var block=holder.get(); var variant=((GyroBlock)block).variant(); String name=variant.id; String id=NS+":"+name;
            assertEquals(id,holder.getId().toString());
            var states=json("assets/"+NS+"/blockstates/"+name+".json").getAsJsonObject("variants");
            assertEquals(block.getStateDefinition().getPossibleStates().stream().map(GyroscopeResourcesTest::blockstateKey).collect(java.util.stream.Collectors.toSet()),states.keySet());
            for(var state:states.entrySet()) assertEquals(NS+":block/"+name+"/base",state.getValue().getAsJsonObject().get("model").getAsString());
            assertEquals(NS+":block/"+name+"/base",json("assets/"+NS+"/models/item/"+name+".json").get("parent").getAsString());
            assertEquals(id,json("data/"+NS+"/loot_table/blocks/"+name+".json").getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
            assertEquals(id,json("data/"+NS+"/recipe/"+name+".json").getAsJsonObject("result").get("id").getAsString());
            assertEquals(masses.get(variant),json("data/"+NS+"/physics_block_properties/"+name+".json").getAsJsonObject("properties").get("sable:mass").getAsDouble());
            assertTrue(mineable.contains(id),id);
        }
        String ctrl="gyro_controller";
        String ctrlId=NS+":"+ctrl;
        assertEquals(ctrlId,GyroscopeRegistry.GYRO_CONTROLLER.getId().toString());
        var ctrlStates=json("assets/"+NS+"/blockstates/"+ctrl+".json").getAsJsonObject("variants");
        assertEquals(GyroscopeRegistry.GYRO_CONTROLLER.get().getStateDefinition().getPossibleStates().stream()
                .map(GyroscopeResourcesTest::blockstateKey).collect(java.util.stream.Collectors.toSet()),ctrlStates.keySet());
        for(var state:ctrlStates.entrySet()) assertEquals(NS+":block/"+ctrl+"/base",state.getValue().getAsJsonObject().get("model").getAsString());
        // The item shows the whole swashplate at rest; the placed block bakes only the frame and renders the rest.
        assertEquals(NS+":block/"+ctrl+"/item",json("assets/"+NS+"/models/item/"+ctrl+".json").get("parent").getAsString());
        assertEquals(ctrlId,json("data/"+NS+"/loot_table/blocks/"+ctrl+".json").getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
        assertEquals(ctrlId,json("data/"+NS+"/recipe/"+ctrl+".json").getAsJsonObject("result").get("id").getAsString());
        assertEquals(3.0,json("data/"+NS+"/physics_block_properties/"+ctrl+".json").getAsJsonObject("properties").get("sable:mass").getAsDouble());
        assertTrue(mineable.contains(ctrlId),ctrlId);
    }
    @Test void compactRotorsHaveOnePixelOfClearanceFromEveryFixedPartOnEveryMount() throws Exception {
        // Rotor mass (guide §3): rim, four counterweights, four spokes and hub, 13 cubes like the inline flywheel.
        // The mini's rim is 4 px tall; the slab's stays 2 px, limited by the clearance to its riveted corners.
        assertGimballedClearance(GyroVariant.STANDARD, 13, Math.sqrt(29), Set.of(), Direction.DOWN, Direction.UP);
        assertGimballedClearance(GyroVariant.MINI, 13, Math.sqrt(24), Set.of(), Direction.values());
        assertGimballedClearance(GyroVariant.SLAB, 13, Math.sqrt(21), Set.of(), Direction.DOWN, Direction.UP);
        // Non-kinetic M3 variants replace Create's external shaft with a central 2x2 internal spindle + bearing/motor collar.
        // Every outer housing cube (including Electric's wound motor drum, Passive's floor & top bridge, Mini Battery's cap)
        // must keep at least 1 px of full spherical clearance.
        assertGimballedClearance(GyroVariant.ELECTRIC, 13, Math.sqrt(24),
                Set.of("motor_collar", "spindle_low"), Direction.DOWN, Direction.UP);
        assertGimballedClearance(GyroVariant.PASSIVE, 13, Math.sqrt(24),
                Set.of("bearing_bot", "spindle_low", "spindle_top", "bearing_top"), Direction.DOWN, Direction.UP);
        assertGimballedClearance(GyroVariant.MINI_BATTERY, 13, Math.sqrt(24),
                Set.of("mini_motor", "spindle_low"), Direction.values());
    }

    private static void assertGimballedClearance(GyroVariant variant, int rotorBudget, double sweep, Set<String> centralAxleParts, Direction... mounts) throws Exception {
        // A sphere covers every spin and attitude compensation, including when mounted on a wall.
        String models = "assets/" + NS + "/models/block/" + variant.id + "/";
        var rotor = json(models + "rotor.json").getAsJsonArray("elements");
        var frame = json(models + "base.json").getAsJsonArray("elements");
        assertTrue(rotor.size() <= rotorBudget, "Rotor cube budget: " + variant);
        assertTrue(frame.size() <= 20, "Fixed cube budget: " + variant);
        double radius=0;
        for(var element:rotor) {
            var from=element.getAsJsonObject().getAsJsonArray("from"); var to=element.getAsJsonObject().getAsJsonArray("to");
            double squared=0;
            for(int axis=0;axis<3;axis++) {
                double extent=Math.max(Math.abs(from.get(axis).getAsDouble()-8),Math.abs(to.get(axis).getAsDouble()-8));
                squared+=extent*extent;
            }
            radius=Math.max(radius,Math.sqrt(squared));
        }
        assertEquals(sweep, radius, 1e-6, "Radius around the exported centre: " + variant);
        for(var mount:mounts) {
            var pivot=GyroscopePose.compensationPivot(variant,mount).mul(16);
            var turn=GyroscopePose.mount(mount,new org.joml.Quaternionf());
            for(var element:frame) {
                var part=element.getAsJsonObject();
                if(part.has("name") && centralAxleParts.contains(part.get("name").getAsString())) continue;
                var from=part.getAsJsonArray("from"); var to=part.getAsJsonArray("to");
                var min=new org.joml.Vector3f(Float.POSITIVE_INFINITY);
                var max=new org.joml.Vector3f(Float.NEGATIVE_INFINITY);
                for(int corner=0;corner<8;corner++) {
                    var p=new org.joml.Vector3f();
                    for(int axis=0;axis<3;axis++) p.setComponent(axis,((corner&(1<<axis))==0 ? from : to).get(axis).getAsFloat());
                    p.sub(8,8,8).rotate(turn).add(8,8,8);
                    min.min(p); max.max(p);
                }
                double squared=0;
                for(int axis=0;axis<3;axis++) {
                    double gap=Math.max(0,Math.max(min.get(axis)-pivot.get(axis),pivot.get(axis)-max.get(axis)));
                    squared+=gap*gap;
                }
                assertTrue(Math.sqrt(squared)-radius>=1-1e-5,variant+" "+part.get("name")+" "+mount+" clearance "+(Math.sqrt(squared)-radius));
            }
        }
    }
    @Test void inlineSpoolHasClearanceForItsFullShaftDrivenSweep() throws Exception {
        for (String id : List.of("inline_gyroscope")) {
            var rotor=json("assets/"+NS+"/models/block/"+id+"/rotor.json").getAsJsonArray("elements");
            var frame=json("assets/"+NS+"/models/block/"+id+"/base.json").getAsJsonArray("elements");
            // Heavy flywheel revamp (guide §14): rim, four counterweights, spokes and hub.
            assertTrue(rotor.size()<=13,"Rotor cube budget: "+id);
            assertTrue(frame.size()<=20,"Fixed cube budget: "+id);
            double radius=0, minY=16, maxY=0;
            for(var element:rotor) {
                var part=element.getAsJsonObject(); var from=part.getAsJsonArray("from"); var to=part.getAsJsonArray("to");
                double x=Math.max(Math.abs(from.get(0).getAsDouble()-8),Math.abs(to.get(0).getAsDouble()-8));
                double z=Math.max(Math.abs(from.get(2).getAsDouble()-8),Math.abs(to.get(2).getAsDouble()-8));
                radius=Math.max(radius,Math.hypot(x,z));
                minY=Math.min(minY,from.get(1).getAsDouble()); maxY=Math.max(maxY,to.get(1).getAsDouble());
            }
            assertEquals(Math.sqrt(34),radius,1e-6);
            assertEquals(6,minY); assertEquals(10,maxY);
            // Inline never gimbals: this cylinder covers its sweep on X/Y/Z after the same rigid rotation.
            // A sphere would incorrectly include attitudes this variant never takes relative to its bearings.
            double least=16;
            for(var element:frame) {
                var part=element.getAsJsonObject(); var from=part.getAsJsonArray("from"); var to=part.getAsJsonArray("to");
                double dx=Math.max(0,Math.max(from.get(0).getAsDouble()-8,8-to.get(0).getAsDouble()));
                double dz=Math.max(0,Math.max(from.get(2).getAsDouble()-8,8-to.get(2).getAsDouble()));
                double radialGap=Math.max(0,Math.hypot(dx,dz)-radius);
                double axialGap=Math.max(0,Math.max(from.get(1).getAsDouble()-maxY,minY-to.get(1).getAsDouble()));
                double clearance=Math.hypot(radialGap,axialGap);
                least=Math.min(least,clearance);
                assertTrue(clearance>=1-1e-6,id+" "+part.get("name")+" clearance "+clearance);
            }
            assertEquals(Math.sqrt(50)-Math.sqrt(34),least,1e-6);
            // Each bearing keeps a 6x6 opening around the real, spinning 4x4 shaft.
            for(var element:frame) {
                var part=element.getAsJsonObject(); var from=part.getAsJsonArray("from"); var to=part.getAsJsonArray("to");
                assertTrue(to.get(0).getAsDouble()<=5||from.get(0).getAsDouble()>=11
                        ||to.get(2).getAsDouble()<=5||from.get(2).getAsDouble()>=11,id+" "+part.get("name")+" intrudes into shaft socket");
            }
        }
    }
    /**
     * The controller's swashplate turns about its own axis and tilts up to ±12° on each axis
     * (GyroControllerRenderer.VISUAL_SCALE × ±45° of target) about (8, 13.5, 8) px: it must stay 1 px inside the
     * rim (inner faces 6 px from the axis), 1 px above the well floor (y 10) and inside the block.
     */
    @Test void controllerSwashplateClearsTheWellAtEveryTiltAndTurn() throws Exception {
        var elements=json("assets/"+NS+"/models/block/gyro_controller/swashplate.json").getAsJsonArray("elements");
        double maxRadius=0, minY=99, maxY=-99;
        for(var e:elements) {
            var o=e.getAsJsonObject(); var from=o.getAsJsonArray("from"); var to=o.getAsJsonArray("to");
            for(int c=0;c<8;c++) {
                double x=((c&1)==0?from:to).get(0).getAsDouble()-8, y=((c&2)==0?from:to).get(1).getAsDouble()-13.5,
                        z=((c&4)==0?from:to).get(2).getAsDouble()-8;
                for(int spin=0;spin<360;spin+=5) for(int ax=-12;ax<=12;ax+=24) for(int az=-12;az<=12;az+=24) {
                    var p=new org.joml.Vector3d(x,y,z).rotateY(Math.toRadians(spin)).rotateZ(Math.toRadians(az)).rotateX(Math.toRadians(ax));
                    maxRadius=Math.max(maxRadius,Math.max(Math.abs(p.x),Math.abs(p.z)));
                    minY=Math.min(minY,p.y+13.5); maxY=Math.max(maxY,p.y+13.5);
                }
            }
        }
        assertTrue(maxRadius<=5.0+1e-6,"swashplate reaches "+maxRadius+" px from the axis; the rim starts at 6");
        assertTrue(minY>=11.0,"swashplate dips to y "+minY+"; the well floor is at 10");
        assertTrue(maxY<=16.0,"swashplate rises to y "+maxY);
    }
    @Test void everyPartialModelExistsAndUsesNoUpstreamAssets() throws Exception {
        for(String model:List.of("gyroscope/base","gyroscope/rotor","gyroscope/indicator",
                "gyroscope_slab/base","gyroscope_slab/rotor","gyroscope_slab/indicator",
                "inline_gyroscope/base","inline_gyroscope/rotor","inline_gyroscope/indicator",
                "mini_gyroscope/base","mini_gyroscope/rotor","mini_gyroscope/indicator",
                "electric_gyroscope/base","electric_gyroscope/rotor","electric_gyroscope/indicator","electric_gyroscope/led",
                "passive_gyroscope/base","passive_gyroscope/rotor","passive_gyroscope/indicator",
                "mini_battery_gyroscope/base","mini_battery_gyroscope/rotor","mini_battery_gyroscope/indicator","mini_battery_gyroscope/battery_segment",
                "gyro_controller/base","gyro_controller/swashplate","gyro_controller/pushrod",
                "gyro_controller/item")) {
            var data=json("assets/"+NS+"/models/block/"+model+".json");
            assertFalse(data.getAsJsonArray("elements").isEmpty());
            for(var texture:data.getAsJsonObject("textures").entrySet()) {
                var id=texture.getValue().getAsString();
                // Create's textures are All Rights Reserved: only vanilla ids or this mod's own textures.
                assertTrue(id.startsWith("minecraft:")||id.startsWith(NS+":"),"No upstream assets: "+id);
                if(id.startsWith(NS+":")) assertNotNull(GyroscopeResourcesTest.class.getClassLoader()
                        .getResource("assets/"+NS+"/textures/"+id.substring(NS.length()+1)+".png"),"Missing texture "+id);
            }
        }
    }
    @Test void allTooltipKeysHaveIndependentEnglishAndPortugueseTranslations() throws Exception {
        var en=json("assets/"+NS+"/lang/en_us.json"); var pt=json("assets/"+NS+"/lang/pt_br.json");
        assertEquals(en.keySet(),pt.keySet());
        for(String suffix:List.of("header","status.off","status.unstable","status.underpowered","status.steady","status.level","stability","stability_dots","stiffness.x","stiffness.z","stiffness_indent","stiffness.x_dots","stiffness.z_dots","units")) assertTrue(en.has("tooltip."+NS+".gyroscope."+suffix),suffix);
        for(var variant:GyroVariant.values()) assertTrue(en.has("block."+NS+"."+variant.id),variant.id);
        assertTrue(en.has("block."+NS+".gyro_controller"));
        assertTrue(en.has("tooltip."+NS+".gyro_controller.header"));
        assertTrue(en.has("gui."+NS+".controller.mode.simple"));
        assertTrue(en.has("gui."+NS+".gyro.enabled"));
    }
    @Test void shapeMultipliersHaveDefaultsAndBounds() {
        var config=CommentedConfig.inMemory(); GyroscopeConfig.SPEC.correct(config);
        assertFalse(config.contains("gyroscope.standard"),"The standard gyroscope is the unit of measure");
        for(var variant:GyroVariant.values()) {
            if(variant==GyroVariant.STANDARD) continue;
            var minima=variant.isKinetic()
                    ? Map.of("authorityMultiplier",0.01,"stressMultiplier",0.0)
                    : Map.of("authorityMultiplier",0.01);
            if(!variant.isKinetic()) {
                assertFalse(config.contains("gyroscope."+variant.configKey+".stressMultiplier"),
                        "Non-kinetic variant has no stressMultiplier: "+variant);
            }
            for(var entry:minima.entrySet()) {
                String key="gyroscope."+variant.configKey+"."+entry.getKey();
                double expected=entry.getKey().startsWith("authority") ? variant.defaultAuthorityMultiplier : variant.defaultStressMultiplier;
                assertEquals(expected,((Number)config.get(key)).doubleValue(),key);
                config.set(key,entry.getValue()); assertTrue(GyroscopeConfig.SPEC.isCorrect(config),key+" minimum");
                config.set(key,10.0); assertTrue(GyroscopeConfig.SPEC.isCorrect(config),key+" maximum");
                config.set(key,11.0); assertFalse(GyroscopeConfig.SPEC.isCorrect(config),key+" too high");
                GyroscopeConfig.SPEC.correct(config);
                config.set(key,entry.getValue()-.01); assertFalse(GyroscopeConfig.SPEC.isCorrect(config),key+" too low");
                GyroscopeConfig.SPEC.correct(config);
            }
        }
        // Electric & Mini Battery FE config defaults and bounds
        assertEquals(20, ((Number)config.get("gyroscope.electric.maxFePerTick")).intValue());
        assertEquals(2, ((Number)config.get("gyroscope.electric.idleFePerTick")).intValue());
        assertEquals(500, ((Number)config.get("gyroscope.electric.bufferCapacity")).intValue());
        assertTrue(((Number)config.get("gyroscope.electric.bufferCapacity")).intValue()
                >= 10 * ((Number)config.get("gyroscope.electric.maxFePerTick")).intValue());

        assertEquals(5, ((Number)config.get("gyroscope.mini_battery.maxFePerTick")).intValue());
        assertEquals(1, ((Number)config.get("gyroscope.mini_battery.idleFePerTick")).intValue());
        assertEquals(90_000, ((Number)config.get("gyroscope.mini_battery.batteryCapacity")).intValue());
        assertEquals(GyroscopeConfig.DEFAULT_MINI_BATTERY_MAX_CHARGE_RATE, ((Number)config.get("gyroscope.mini_battery.maxChargeRate")).intValue());

        // Only Mini Battery loot table preserves energy via copy_components
        var miniBatteryLoot = assertDoesNotThrow(() -> json("data/"+NS+"/loot_table/blocks/mini_battery_gyroscope.json"));
        assertTrue(miniBatteryLoot.toString().contains("create_more_gyroscopes:gyroscope_energy"));
        var electricLoot = assertDoesNotThrow(() -> json("data/"+NS+"/loot_table/blocks/electric_gyroscope.json"));
        assertFalse(electricLoot.toString().contains("gyroscope_energy"));
    }
    @Test void configurationDefaultsAndInvalidValueCorrectionMatchOriginalBounds() {
        var defaults=CommentedConfig.inMemory(); GyroscopeConfig.SPEC.correct(defaults);
        String[] keys={"omegaTarget","dampingRatio","authorityPerUnit","feedForwardGain","feedForwardSmoothing","yawDamping","referenceRpm","stressImpact"};
        double[] values={3,.9,5000,1,.2,1,256,16};
        double[] minima={.1,.1,100,0,.01,0,1,0};
        double[] maxima={10,2,1000000,1,1,20,4096,1024};
        for(int i=0;i<keys.length;i++) {
            String key="gyroscope."+keys[i];
            assertEquals(values[i],((Number)defaults.get(key)).doubleValue());
            defaults.set(key,minima[i]); assertTrue(GyroscopeConfig.SPEC.isCorrect(defaults),key+" minimum");
            defaults.set(key,maxima[i]); assertTrue(GyroscopeConfig.SPEC.isCorrect(defaults),key+" maximum");
            defaults.set(key,maxima[i]+1); assertFalse(GyroscopeConfig.SPEC.isCorrect(defaults),key+" too high");
            GyroscopeConfig.SPEC.correct(defaults); assertTrue(GyroscopeConfig.SPEC.isCorrect(defaults));
            defaults.set(key,minima[i]-1); assertFalse(GyroscopeConfig.SPEC.isCorrect(defaults),key+" too low");
            GyroscopeConfig.SPEC.correct(defaults);
        }
    }
}
