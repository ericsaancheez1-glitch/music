package com.faypond.music;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.List;

public class Cinematic {
    private static ArmorStand cam;
    private static CameraType oldView;
    private static List<LivingEntity> targets;
    private static int t;

    static boolean active() { return cam != null; }

    static void start() {
        Minecraft mc = Minecraft.getInstance();
        stop();
        var p = mc.player;
        targets = mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40),
                        e -> e != p && !e.isInvisible() && !(e instanceof ArmorStand))
                .stream().sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(3).toList();
        oldView = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        cam = new ArmorStand(mc.level, p.getX(), p.getY(), p.getZ());
        cam.setInvisible(true);
        t = 0;
        update();
        update(); // evita un salto en el primer fotograma
        mc.setCameraEntity(cam);
    }

    static void stop() {
        if (cam == null) return;
        Minecraft mc = Minecraft.getInstance();
        cam = null;
        if (mc.player != null) mc.setCameraEntity(mc.player);
        mc.options.setCameraType(oldView);
    }

    static void tick() {
        if (cam == null) return;
        Minecraft mc = Minecraft.getInstance();
        // Se cancela si te hacen daño, mueres o cambias de mundo
        if (++t >= 440 || mc.player.hurtTime > 0 || !mc.player.isAlive() || cam.level() != mc.level) stop();
        else update();
    }

    private static Vec3 orbit(Vec3 c, double radius, double height, double angle) {
        return c.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    private static void update() {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        float s = t / 20f;
        Vec3 me = p.getEyePosition();
        Vec3 look = me, pos;
        if (s < 5) {                                   // alrededor del jugador
            pos = orbit(me, 7, 2, s * 0.35);
        } else if (s < 11) {                           // mobs y NPCs cercanos
            if (targets.isEmpty()) {
                pos = orbit(me, 12, 4, s * 0.35);
            } else {
                int i = Math.min((int) ((s - 5) / 6f * targets.size()), targets.size() - 1);
                look = targets.get(i).getEyePosition();
                pos = orbit(look, 4, 1, i * 2 + s * 0.4);
            }
        } else if (s < 17) {                           // panorámica de estructuras
            pos = orbit(me, 28, 14, s * 0.22);
        } else {                                       // vista aérea que baja
            float k = Mth.clamp((s - 17) / 5f, 0, 1);
            k = k * k * (3 - 2 * k);
            Vec3 from = me.add(0, 45, 0);
            Vec3 at = from.lerp(me, k);
            move(clip(me, at), p.getYRot(), Mth.lerp(k, 90f, p.getXRot()));
            return;
        }
        pos = clip(look, pos);
        Vec3 d = look.subtract(pos);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        move(pos, yaw, pitch);
    }

    // Acerca la cámara si hay un bloque en medio
    private static Vec3 clip(Vec3 from, Vec3 to) {
        var hit = Minecraft.getInstance().level.clip(new ClipContext(from, to,
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().lerp(from, 0.1);
    }

    private static void move(Vec3 eye, float yaw, float pitch) {
        cam.xo = cam.xOld = cam.getX();
        cam.yo = cam.yOld = cam.getY();
        cam.zo = cam.zOld = cam.getZ();
        float prev = cam.getYRot();
        cam.yRotO = cam.yHeadRotO = prev;
        cam.xRotO = cam.getXRot();
        float y = prev + Mth.wrapDegrees(yaw - prev);
        cam.setPos(eye.x, eye.y - cam.getEyeHeight(), eye.z);
        cam.setYRot(y);
        cam.yHeadRot = y;
        cam.setXRot(pitch);
    }
}
