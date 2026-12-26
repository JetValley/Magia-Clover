package com.jetvalley.magiaclover.client.render;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.item.DungeonSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.InputStreamReader;
import java.util.EnumMap;
import java.util.Map;

/** Modelos 3D de las armaduras de mazmorra: cubos definidos en assets/magiaclover/armor_models.json sobre el maniquí humanoide. */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DungeonArmorModels {
    private static final String[] SLOT_KEY = {"head", "chest", "legs", "feet"};
    // part: u, v, x, y, z, w, h, d, mirror
    private static final Object[][] BASE = {
            {"head", 0, 0, -4f, -8f, -4f, 8, 8, 8, false},
            {"body", 16, 16, -4f, 0f, -2f, 8, 12, 4, false},
            {"right_arm", 40, 16, -3f, -2f, -2f, 4, 12, 4, false},
            {"left_arm", 40, 16, -1f, -2f, -2f, 4, 12, 4, true},
            {"right_leg", 0, 16, -2f, 0f, -2f, 4, 12, 4, false},
            {"left_leg", 0, 16, -2f, 0f, -2f, 4, 12, 4, true}};

    private static JsonObject data;
    private static final Map<DungeonSet, Map<EquipmentSlot, DungeonArmorModel>> CACHE = new java.util.HashMap<>();

    public static ModelLayerLocation layer(DungeonSet set, int slotIdx) {
        return new ModelLayerLocation(new ResourceLocation(MagiaClover.MODID, set.id + "_" + DungeonSet.PIECES[slotIdx]), "main");
    }

    private static int idx(EquipmentSlot s) {
        return switch (s) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            default -> 3;
        };
    }

    public static final class DungeonArmorModel extends HumanoidModel<LivingEntity> {
        public DungeonArmorModel(ModelPart root) {
            super(root);
        }
    }

    public static HumanoidModel<?> get(DungeonSet set, EquipmentSlot slot) {
        return CACHE.computeIfAbsent(set, k -> new EnumMap<>(EquipmentSlot.class)).computeIfAbsent(slot,
                k -> new DungeonArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(layer(set, idx(slot)))));
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        try (var in = DungeonArmorModels.class.getResourceAsStream("/assets/" + MagiaClover.MODID + "/armor_models.json")) {
            data = new Gson().fromJson(new InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8), JsonObject.class);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo leer armor_models.json", e);
        }
        JsonObject sw = data.getAsJsonObject("swatch");
        for (DungeonSet set : DungeonSet.values()) {
            JsonArray cubes = data.getAsJsonObject("sets").getAsJsonArray(set.id);
            for (int i = 0; i < 4; i++) {
                final int slotIdx = i;
                event.registerLayerDefinition(layer(set, i), () -> build(cubes, sw, slotIdx));
            }
        }
    }

    private static final String[] NAMES = {"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"};
    private static final String[][] SLOT_PARTS = {{"head"}, {"body", "right_arm", "left_arm"}, {"body", "right_leg", "left_leg"}, {"right_leg", "left_leg"}};

    private static PartPose pose(String name) {
        return switch (name) {
            case "right_arm" -> PartPose.offset(-5f, 2f, 0f);
            case "left_arm" -> PartPose.offset(5f, 2f, 0f);
            case "right_leg" -> PartPose.offset(-1.9f, 12f, 0f);
            case "left_leg" -> PartPose.offset(1.9f, 12f, 0f);
            default -> PartPose.ZERO;
        };
    }

    private static LayerDefinition build(JsonArray cubes, JsonObject sw, int slotIdx) {
        String slotKey = SLOT_KEY[slotIdx];
        float grow = slotIdx == 2 ? 0.5f : 1.0f;
        Map<String, CubeListBuilder> parts = new java.util.LinkedHashMap<>();
        for (String n : NAMES) {
            parts.put(n, CubeListBuilder.create());
        }
        for (String pn : SLOT_PARTS[slotIdx]) {
            for (Object[] b : BASE) {
                if (b[0].equals(pn)) {
                    parts.get(pn).texOffs((Integer) b[1], (Integer) b[2]).mirror((Boolean) b[9])
                            .addBox((Float) b[3], (Float) b[4], (Float) b[5], (Integer) b[6], (Integer) b[7], (Integer) b[8], new CubeDeformation(grow));
                }
            }
        }
        for (JsonElement el : cubes) {
            JsonObject c = el.getAsJsonObject();
            if (!c.get("slot").getAsString().equals(slotKey)) {
                continue;
            }
            JsonArray uv = sw.getAsJsonArray(c.get("tex").getAsString());
            JsonArray o = c.getAsJsonArray("o");
            JsonArray sz = c.getAsJsonArray("s");
            parts.get(c.get("part").getAsString()).texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).mirror(c.get("mirror").getAsBoolean())
                    .addBox(o.get(0).getAsFloat(), o.get(1).getAsFloat(), o.get(2).getAsFloat(), sz.get(0).getAsFloat(), sz.get(1).getAsFloat(), sz.get(2).getAsFloat(),
                            new CubeDeformation(c.get("grow").getAsFloat()));
        }
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (String n : NAMES) {
            root.addOrReplaceChild(n, parts.get(n), pose(n));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    private DungeonArmorModels() {
    }
}
