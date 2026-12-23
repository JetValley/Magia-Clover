package com.jetvalley.magiaclover.magic.king;

import net.minecraft.world.phys.Vec3;

/** Geometría compartida (servidor y cliente) de los cortes y paredes del Rey Maldito. */
public final class KingMath {
    /** Devuelve {u, v, r, arriba}: u = eje del corte (girado roll), v = perpendicular en el plano, r/arriba = ejes base del plano. */
    public static Vec3[] frame(Vec3 dir, float roll) {
        Vec3 d = dir.normalize();
        Vec3 r = d.cross(new Vec3(0, 1, 0));
        if (r.lengthSqr() < 1.0E-4) {
            r = new Vec3(1, 0, 0);
        } else {
            r = r.normalize();
        }
        Vec3 up = r.cross(d).normalize();
        double c = Math.cos(roll);
        double s = Math.sin(roll);
        Vec3 u = r.scale(c).add(up.scale(s));
        Vec3 v = r.scale(-s).add(up.scale(c));
        return new Vec3[]{u, v, r, up};
    }

    private KingMath() {
    }
}
