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
        var masses=Map.of(GyroVariant.STANDARD,4.0,GyroVariant.SLAB,2.0,GyroVariant.INLINE,3.0,GyroVariant.MINI,1.0);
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
        // The item shows the whole gimbal at rest; the placed block bakes only the frame and renders the rest.
        assertEquals(NS+":block/"+ctrl+"/item",json("assets/"+NS+"/models/item/"+ctrl+".json").get("parent").getAsString());
        assertEquals(ctrlId,json("data/"+NS+"/loot_table/blocks/"+ctrl+".json").getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
        assertEquals(ctrlId,json("data/"+NS+"/recipe/"+ctrl+".json").getAsJsonObject("result").get("id").getAsString());
        assertEquals(3.0,json("data/"+NS+"/physics_block_properties/"+ctrl+".json").getAsJsonObject("properties").get("sable:mass").getAsDouble());
        assertTrue(mineable.contains(ctrlId),ctrlId);
    }
    @Test void compactRotorsHaveOnePixelOfClearanceFromEveryFixedPartOnEveryMount() throws Exception {
        assertGimballedClearance(GyroVariant.MINI, Direction.values());
        assertGimballedClearance(GyroVariant.SLAB, Direction.DOWN, Direction.UP);
    }

    private static void assertGimballedClearance(GyroVariant variant, Direction... mounts) throws Exception {
        // A sphere covers every spin and attitude compensation, including when mounted on a wall.
        String models = "assets/" + NS + "/models/block/" + variant.id + "/";
        var rotor = json(models + "rotor.json").getAsJsonArray("elements");
        var frame = json(models + "base.json").getAsJsonArray("elements");
        assertTrue(rotor.size() <= 10, "Rotor cube budget: " + variant);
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
        assertEquals(Math.sqrt(21), radius, 1e-6, "Radius around the exported centre: " + variant);
        for(var mount:mounts) {
            var pivot=GyroscopePose.compensationPivot(variant,mount).mul(16);
            var turn=GyroscopePose.mount(mount,new org.joml.Quaternionf());
            for(var element:frame) {
                var part=element.getAsJsonObject();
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
        var rotor=json("assets/"+NS+"/models/block/inline_gyroscope/rotor.json").getAsJsonArray("elements");
        var frame=json("assets/"+NS+"/models/block/inline_gyroscope/base.json").getAsJsonArray("elements");
        // Heavy flywheel revamp (guide §14): rim, four counterweights, spokes and hub.
        assertTrue(rotor.size()<=13,"Rotor cube budget");
        assertTrue(frame.size()<=20,"Fixed cube budget");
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
            assertTrue(clearance>=1-1e-6,part.get("name")+" clearance "+clearance);
        }
        assertEquals(Math.sqrt(50)-Math.sqrt(34),least,1e-6);
        // Each bearing keeps a 6x6 opening around the real, spinning 4x4 shaft.
        for(var element:frame) {
            var part=element.getAsJsonObject(); var from=part.getAsJsonArray("from"); var to=part.getAsJsonArray("to");
            assertTrue(to.get(0).getAsDouble()<=5||from.get(0).getAsDouble()>=11
                    ||to.get(2).getAsDouble()<=5||from.get(2).getAsDouble()>=11,part.get("name")+" intrudes into shaft socket");
        }
    }
    @Test void everyPartialModelExistsAndUsesNoUpstreamAssets() throws Exception {
        for(String model:List.of("gyroscope/base","gyroscope/flywheel","gyroscope/indicator","gyroscope_slab/base","gyroscope_slab/rotor","gyroscope_slab/indicator",
                "inline_gyroscope/base","inline_gyroscope/rotor","inline_gyroscope/indicator","mini_gyroscope/base","mini_gyroscope/rotor","mini_gyroscope/indicator",
                "gyro_controller/base","gyro_controller/outer_ring","gyro_controller/inner_ring","gyro_controller/rotor",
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
        for(var variant:List.of(GyroVariant.SLAB,GyroVariant.INLINE,GyroVariant.MINI)) {
            var minima=Map.of("authorityMultiplier",0.01,"stressMultiplier",0.0);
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
