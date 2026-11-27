package com.radaeli.createmoregyroscopes.gyroscope;

import com.google.gson.*;
import com.radaeli.createmoregyroscopes.GyroscopeConfig;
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
    @Test void bothMountsEveryPartialModelLootRecipeMassAndMiningTagExist() throws Exception {
        var states=json("assets/"+NS+"/blockstates/placeholder_gyroscope.json").getAsJsonObject("variants");
        assertEquals(Set.of("facing=down","facing=up"),states.keySet());
        assertEquals(180,states.getAsJsonObject("facing=up").get("x").getAsInt());
        for(String model:List.of("base","flywheel","indicator")) {
            var data=json("assets/"+NS+"/models/block/gyroscope/"+model+".json");
            assertFalse(data.getAsJsonArray("elements").isEmpty());
            for(var texture:data.getAsJsonObject("textures").entrySet()) assertTrue(texture.getValue().getAsString().startsWith("minecraft:"),"No upstream assets");
        }
        assertEquals(NS+":block/gyroscope/base",json("assets/"+NS+"/models/item/placeholder_gyroscope.json").get("parent").getAsString());
        assertEquals(NS+":placeholder_gyroscope",json("data/"+NS+"/loot_table/blocks/placeholder_gyroscope.json").getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
        assertEquals(NS+":placeholder_gyroscope",json("data/"+NS+"/recipe/placeholder_gyroscope.json").getAsJsonObject("result").get("id").getAsString());
        assertEquals(4,json("data/"+NS+"/physics_block_properties/placeholder_gyroscope.json").getAsJsonObject("properties").get("sable:mass").getAsDouble());
        assertTrue(json("data/minecraft/tags/block/mineable/pickaxe.json").getAsJsonArray("values").asList().stream().anyMatch(v->v.getAsString().equals(NS+":placeholder_gyroscope")));
    }
    @Test void allTooltipKeysHaveIndependentEnglishAndPortugueseTranslations() throws Exception {
        var en=json("assets/"+NS+"/lang/en_us.json"); var pt=json("assets/"+NS+"/lang/pt_br.json");
        assertEquals(en.keySet(),pt.keySet());
        for(String suffix:List.of("header","status.off","status.unstable","status.underpowered","status.steady","status.level","stability","stability_dots","stiffness.x","stiffness.z","stiffness_indent","stiffness.x_dots","stiffness.z_dots")) assertTrue(en.has("tooltip."+NS+".gyroscope."+suffix),suffix);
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
