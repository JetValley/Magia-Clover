package com.jetvalley.magiaclover.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Cargador mínimo de modelos .obj (generados con Tripo 3D) para dibujarlos con un VertexConsumer.
 * Lee v / vt / vn / f (triángulos o polígonos) y los dibuja como triángulos. El modelo se normaliza
 * a una caja de 1 bloque de largo (eje más largo) centrada en el origen; el usuario escala con el PoseStack.
 */
public final class ObjModel {
    private final float[] pos;   // 3 por vértice de triángulo
    private final float[] uv;    // 2
    private final float[] nor;   // 3
    public final int tris;
    /** Dimensiones normalizadas (x, y, z) tras escalar el eje largo a 1. */
    public final float sx, sy, sz;

    private ObjModel(float[] pos, float[] uv, float[] nor, int tris, float sx, float sy, float sz) {
        this.pos = pos;
        this.uv = uv;
        this.nor = nor;
        this.tris = tris;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
    }

    public static ObjModel load(ResourceLocation rl) {
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl);
            if (res.isEmpty()) {
                return null;
            }
            List<float[]> v = new ArrayList<>();
            List<float[]> vt = new ArrayList<>();
            List<float[]> vn = new ArrayList<>();
            List<int[]> faces = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.startsWith("v ")) {
                        String[] t = line.trim().split("\\s+");
                        v.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2]), Float.parseFloat(t[3])});
                    } else if (line.startsWith("vt ")) {
                        String[] t = line.trim().split("\\s+");
                        vt.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2])});
                    } else if (line.startsWith("vn ")) {
                        String[] t = line.trim().split("\\s+");
                        vn.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2]), Float.parseFloat(t[3])});
                    } else if (line.startsWith("f ")) {
                        String[] t = line.trim().split("\\s+");
                        int n = t.length - 1;
                        int[][] idx = new int[n][3];
                        for (int i = 0; i < n; i++) {
                            String[] p = t[i + 1].split("/");
                            idx[i][0] = Integer.parseInt(p[0]) - 1;
                            idx[i][1] = p.length > 1 && !p[1].isEmpty() ? Integer.parseInt(p[1]) - 1 : -1;
                            idx[i][2] = p.length > 2 && !p[2].isEmpty() ? Integer.parseInt(p[2]) - 1 : -1;
                        }
                        for (int i = 1; i + 1 < n; i++) {
                            faces.add(new int[]{idx[0][0], idx[0][1], idx[0][2], idx[i][0], idx[i][1], idx[i][2], idx[i + 1][0], idx[i + 1][1], idx[i + 1][2]});
                        }
                    }
                }
            }
            float minX = 1e9f, minY = 1e9f, minZ = 1e9f, maxX = -1e9f, maxY = -1e9f, maxZ = -1e9f;
            for (float[] p : v) {
                minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]);
                minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
                minZ = Math.min(minZ, p[2]); maxZ = Math.max(maxZ, p[2]);
            }
            float cx = (minX + maxX) / 2, cy = (minY + maxY) / 2, cz = (minZ + maxZ) / 2;
            float big = Math.max(maxX - minX, Math.max(maxY - minY, maxZ - minZ));
            float k = 1f / big;
            int n = faces.size();
            float[] pos = new float[n * 9];
            float[] uv = new float[n * 6];
            float[] nor = new float[n * 9];
            for (int i = 0; i < n; i++) {
                int[] f = faces.get(i);
                for (int c = 0; c < 3; c++) {
                    float[] p = v.get(f[c * 3]);
                    pos[i * 9 + c * 3] = (p[0] - cx) * k;
                    pos[i * 9 + c * 3 + 1] = (p[1] - cy) * k;
                    pos[i * 9 + c * 3 + 2] = (p[2] - cz) * k;
                    if (f[c * 3 + 1] >= 0 && f[c * 3 + 1] < vt.size()) {
                        float[] t = vt.get(f[c * 3 + 1]);
                        uv[i * 6 + c * 2] = t[0];
                        uv[i * 6 + c * 2 + 1] = 1f - t[1];
                    }
                    if (f[c * 3 + 2] >= 0 && f[c * 3 + 2] < vn.size()) {
                        float[] nn = vn.get(f[c * 3 + 2]);
                        nor[i * 9 + c * 3] = nn[0];
                        nor[i * 9 + c * 3 + 1] = nn[1];
                        nor[i * 9 + c * 3 + 2] = nn[2];
                    } else {
                        nor[i * 9 + c * 3 + 1] = 1;
                    }
                }
            }
            return new ObjModel(pos, uv, nor, n, (maxX - minX) * k, (maxY - minY) * k, (maxZ - minZ) * k);
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().warn("No se pudo cargar el modelo {}", rl, ex);
            return null;
        }
    }

    /** Dibuja todos los triángulos con el color/alpha dados (0-255) y luz completa. */
    public void render(PoseStack ps, VertexConsumer vc, int r, int g, int b, int a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        for (int i = 0; i < tris; i++) {
            for (int c = 0; c < 3; c++) {
                int pi = i * 9 + c * 3;
                vc.vertex(m, pos[pi], pos[pi + 1], pos[pi + 2])
                        .color(r, g, b, a)
                        .uv(uv[i * 6 + c * 2], uv[i * 6 + c * 2 + 1])
                        .overlayCoords(0, 10)
                        .uv2(light)
                        .normal(nm, nor[pi], nor[pi + 1], nor[pi + 2])
                        .endVertex();
            }
        }
    }
}
