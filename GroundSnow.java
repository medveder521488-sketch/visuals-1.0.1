package dev.visualcustomizer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** A purely visual, bumpy 3D snow cover on the ground around the camera. */
public final class GroundSnow {
    private record Column(int y, int light) {}

    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/block/snow.png");
    private static final Map<Long, Column> COLUMNS = new HashMap<>();
    private static ClientWorld cachedWorld;
    private static BlockPos centre;
    private static long built;
    private static int builtRadius;
    /** Pressed points of a quarter-block grid -> time of the last step. */
    private static final Map<Long, Long> PRESSED = new HashMap<>();
    private static final long RECOVER_MS = 30_000;
    private record Fall(int from, long start) {}
    /** Columns whose block was broken: the snow is still in the air. */
    private static final Map<Long, Fall> FALLING = new HashMap<>();

    public static void render(WorldRenderContext context) {
        ModConfig c = ModConfig.get();
        ClientWorld world = context.world();
        if (!c.deepSnow || !world.getDimension().hasSkyLight() || context.consumers() == null) return;
        Vec3d cam = context.camera().getPos();
        rebuild(world, BlockPos.ofFloored(cam), Math.round(24 * c.snowRange));

        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getEntitySolid(TEXTURE));
        Matrix4f m = context.matrixStack().peek().getPositionMatrix();
        for (var entry : COLUMNS.entrySet()) {
            int x = (int) (entry.getKey() >> 32), z = entry.getKey().intValue();
            Column col = entry.getValue();
            float x0 = (float) (x - cam.x), z0 = (float) (z - cam.z), x1 = x0 + 1, z1 = z0 + 1;
            float y = (float) (col.y - cam.y);
            Fall fall = FALLING.get(entry.getKey());
            if (fall != null) {
                float seconds = (Util.getMeasuringTimeMs() - fall.start) / 1000f;
                float left = fall.from - col.y - 10f * seconds * seconds;
                if (left > 0) y += left;
                else FALLING.remove(entry.getKey());
            }
            int light = col.light;
            // A column with footprints is split into 4x4 pieces, others stay one quad.
            int n = dented(x, z) ? 4 : 1;
            float step = 1f / n;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    float u0 = i * step, u1 = u0 + step, v0 = j * step, v1 = v0 + step;
                    quad(out, m, light, 0, 1, 0,
                            x0 + u0, y + surface(x, z, u0, v0), z0 + v0, x0 + u0, y + surface(x, z, u0, v1), z0 + v1,
                            x0 + u1, y + surface(x, z, u1, v1), z0 + v1, x0 + u1, y + surface(x, z, u1, v0), z0 + v0);
                }
                float p = i * step, q = p + step;
                if (open(x - 1, z, col.y)) quad(out, m, light, -1, 0, 0, x0, y + surface(x, z, 0, p), z0 + p,
                        x0, y, z0 + p, x0, y, z0 + q, x0, y + surface(x, z, 0, q), z0 + q);
                if (open(x + 1, z, col.y)) quad(out, m, light, 1, 0, 0, x1, y + surface(x, z, 1, q), z0 + q,
                        x1, y, z0 + q, x1, y, z0 + p, x1, y + surface(x, z, 1, p), z0 + p);
                if (open(x, z - 1, col.y)) quad(out, m, light, 0, 0, -1, x0 + q, y + surface(x, z, q, 0), z0,
                        x0 + q, y, z0, x0 + p, y, z0, x0 + p, y + surface(x, z, p, 0), z0);
                if (open(x, z + 1, col.y)) quad(out, m, light, 0, 0, 1, x0 + p, y + surface(x, z, p, 1), z1,
                        x0 + p, y, z1, x0 + q, y, z1, x0 + q, y + surface(x, z, q, 1), z1);
            }
        }
    }

    /** Height inside a block: blended corner noise, pushed down where someone stepped. */
    private static float surface(int x, int z, float u, float v) {
        float h = MathHelper.lerp(v, MathHelper.lerp(u, height(x, z), height(x + 1, z)),
                MathHelper.lerp(u, height(x, z + 1), height(x + 1, z + 1)));
        Long time = PRESSED.get(key(x * 4 + Math.round(u * 4), z * 4 + Math.round(v * 4)));
        if (time == null) return h;
        float age = (Util.getMeasuringTimeMs() - time) / (float) RECOVER_MS;
        // Fresh tracks keep 15% of the depth, then slowly fill back in.
        return h * (0.15f + 0.85f * MathHelper.clamp(age * 2f - 1f, 0f, 1f));
    }

    private static void dropBroken(ClientWorld world, long now) {
        if (world != cachedWorld) return;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        var iterator = COLUMNS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            int x = (int) (entry.getKey() >> 32), z = entry.getKey().intValue();
            Column col = entry.getValue();
            if (!world.getBlockState(pos.set(x, col.y - 1, z)).isAir()) continue;
            int y = col.y - 1;
            while (y > col.y - 24 && world.getBlockState(pos.set(x, y - 1, z)).isAir()) y--;
            if (!world.getBlockState(pos.set(x, y - 1, z)).isSideSolidFullSquare(world, pos, Direction.UP)) {
                iterator.remove(); // nothing to land on
                continue;
            }
            Fall earlier = FALLING.get(entry.getKey());
            FALLING.put(entry.getKey(), new Fall(earlier == null ? col.y : earlier.from, now));
            entry.setValue(new Column(y, WorldRenderer.getLightmapCoordinates(world, pos.set(x, y, z))));
            for (int i = 0; i <= 4; i++)
                for (int j = 0; j <= 4; j++) PRESSED.remove(key(x * 4 + i, z * 4 + j));
        }
    }

    private static boolean dented(int x, int z) {
        if (PRESSED.isEmpty()) return false;
        for (int i = 0; i <= 4; i++)
            for (int j = 0; j <= 4; j++)
                if (PRESSED.containsKey(key(x * 4 + i, z * 4 + j))) return true;
        return false;
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || !ModConfig.get().deepSnow) return;
        long now = Util.getMeasuringTimeMs();
        PRESSED.values().removeIf(t -> now - t > RECOVER_MS);
        dropBroken(client.world, now);
        for (var player : client.world.getPlayers()) {
            if (player.isSpectator()) continue;
            Column col = COLUMNS.get(key(MathHelper.floor(player.getX()), MathHelper.floor(player.getZ())));
            if (col == null || Math.abs(player.getY() - col.y) > 0.3) continue;
            int cx = (int) Math.round(player.getX() * 4), cz = (int) Math.round(player.getZ() * 4);
            for (int i = -2; i <= 2; i++)
                for (int j = -2; j <= 2; j++)
                    if (i * i + j * j <= 4) PRESSED.put(key(cx + i, cz + j), now);
        }
    }

    private static boolean open(int x, int z, int y) {
        Column other = COLUMNS.get(key(x, z));
        return other == null || other.y != y;
    }

    private static long key(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }

    private static float height(int x, int z) {
        int hash = x * 73428767 ^ z * 912931;
        float noise = ((hash >>> 8) & 255) / 255f;
        return ModConfig.get().snowDepth * (2f + noise * 3f) / 16f;
    }

    /** The surface scan is cached; it runs about once a second or after moving. */
    private static void rebuild(ClientWorld world, BlockPos now, int radius) {
        // Real time, because lobby servers may freeze or rewind world time.
        long clock = Util.getMeasuringTimeMs();
        if (world == cachedWorld && radius == builtRadius && centre != null
                && centre.getManhattanDistance(now) < 4 && clock - built < 1000 && !COLUMNS.isEmpty()) return;
        if (world != cachedWorld) {
            PRESSED.clear();
            FALLING.clear();
        }
        cachedWorld = world;
        centre = now;
        built = clock;
        builtRadius = radius;
        COLUMNS.clear();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int x = now.getX() - radius; x <= now.getX() + radius; x++) {
            for (int z = now.getZ() - radius; z <= now.getZ() + radius; z++) {
                if (MathHelper.square(x - now.getX()) + MathHelper.square(z - now.getZ()) > radius * radius) continue;
                int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                pos.set(x, top - 1, z);
                BlockState state = world.getBlockState(pos);
                if (!state.getFluidState().isEmpty()) continue;
                if (!state.isSideSolidFullSquare(world, pos, Direction.UP) && !(state.getBlock() instanceof LeavesBlock)) continue;
                pos.set(x, top, z);
                COLUMNS.put(key(x, z), new Column(top, WorldRenderer.getLightmapCoordinates(world, pos)));
            }
        }
    }

    private static void quad(VertexConsumer out, Matrix4f m, int light, int nx, int ny, int nz,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3) {
        vertex(out, m, x0, y0, z0, 0, 0, light, nx, ny, nz);
        vertex(out, m, x1, y1, z1, 0, 1, light, nx, ny, nz);
        vertex(out, m, x2, y2, z2, 1, 1, light, nx, ny, nz);
        vertex(out, m, x3, y3, z3, 1, 0, light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, float u, float v,
                               int light, int nx, int ny, int nz) {
        out.vertex(m, x, y, z).color(0xFFFFFFFF).texture(u, v).overlay(OverlayTexture.DEFAULT_UV)
                .light(light).normal(nx, ny, nz);
    }
}
