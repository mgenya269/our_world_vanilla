package org.ourworld.fireflies;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class OurWorldFireflies extends JavaPlugin implements Listener {

    // Основные настройки
    private static final long UPDATE_INTERVAL = 2L;
    private static final long CHUNK_SCAN_INTERVAL = 100L;

    private static final double REACTION_DISTANCE = 3.0;
    private static final double RENDER_DISTANCE = 40.0;

    private static final int MIN_COLONY_SIZE = 1;
    private static final int MAX_COLONY_SIZE = 6;

    private static final int CANDIDATE_ATTEMPTS = 16;

    // Скорость движения
    private static final double MAX_FLY_SPEED = 0.045;

    // Частицы
    private static final Particle.DustOptions FIREFLY_CORE =
            new Particle.DustOptions(
                    Color.fromRGB(215, 255, 115),
                    0.8f
            );

    private static final Particle.DustOptions FIREFLY_HALO =
            new Particle.DustOptions(
                    Color.fromRGB(145, 220, 65),
                    1.15f
            );

    private final Map<ChunkKey, FireflyColony> colonies =
            new HashMap<>();

    private final Set<ChunkKey> processedChunks =
            new HashSet<>();

    private final Map<UUID, Long> lastPlayerMovement =
            new HashMap<>();

    private BukkitTask updateTask;

    private long currentTick;

    @Override
    public void onEnable() {

        Bukkit.getPluginManager().registerEvents(this, this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            lastPlayerMovement.put(
                    player.getUniqueId(),
                    currentTick
            );

            scanAroundPlayer(player);
        }

        updateTask = Bukkit.getScheduler().runTaskTimer(
                this,
                this::tickColonies,
                1L,
                UPDATE_INTERVAL
        );

        getLogger().info("OurWorldFireflies enabled.");
    }

    @Override
    public void onDisable() {

        if (updateTask != null) {
            updateTask.cancel();
        }

        colonies.clear();
        processedChunks.clear();
        lastPlayerMovement.clear();

        getLogger().info("OurWorldFireflies disabled.");
    }

    // --------------------------------------------------
    // СОБЫТИЯ ЧАНКОВ
    // --------------------------------------------------

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        processChunk(event.getChunk());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {

        var chunk = event.getChunk();

        ChunkKey key = new ChunkKey(
                chunk.getWorld().getUID(),
                chunk.getX(),
                chunk.getZ()
        );

        colonies.remove(key);
        processedChunks.remove(key);
    }

    // --------------------------------------------------
    // ОТСЛЕЖИВАНИЕ ДВИЖЕНИЯ ИГРОКА
    // --------------------------------------------------

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {

        if (event.getTo() == null) {
            return;
        }

        double dx = event.getFrom().getX() - event.getTo().getX();
        double dy = event.getFrom().getY() - event.getTo().getY();
        double dz = event.getFrom().getZ() - event.getTo().getZ();

        double distanceSquared =
                dx * dx + dy * dy + dz * dz;

        // Поворот головы не считается движением.
        if (distanceSquared > 0.0025) {
            lastPlayerMovement.put(
                    event.getPlayer().getUniqueId(),
                    currentTick
            );
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastPlayerMovement.remove(
                event.getPlayer().getUniqueId()
        );
    }

    // --------------------------------------------------
    // ГЛАВНЫЙ ЦИКЛ
    // --------------------------------------------------

    private void tickColonies() {

        currentTick += UPDATE_INTERVAL;

        if (currentTick % CHUNK_SCAN_INTERVAL < UPDATE_INTERVAL) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                scanAroundPlayer(player);
            }
        }

        for (FireflyColony colony : colonies.values()) {

            if (!isNight(colony.world)) {
                continue;
            }

            Player nearestPlayer = findNearestPlayer(colony);

            if (nearestPlayer == null) {
                continue;
            }

            boolean playerMoving = isPlayerMoving(nearestPlayer);

            for (Firefly firefly : colony.fireflies) {

                updateFirefly(
                        colony,
                        firefly,
                        nearestPlayer,
                        playerMoving
                );

                renderFirefly(colony.world, firefly);
            }
        }
    }

    // --------------------------------------------------
    // ПОИСК ЗАГРУЖЕННЫХ ЧАНКОВ
    // --------------------------------------------------

    private void scanAroundPlayer(Player player) {

        if (player.getWorld().getEnvironment()
                != World.Environment.NORMAL) {
            return;
        }

        var center = player.getLocation().getChunk();

        int radius = 4;

        for (int x = center.getX() - radius;
             x <= center.getX() + radius;
             x++) {

            for (int z = center.getZ() - radius;
                 z <= center.getZ() + radius;
                 z++) {

                if (player.getWorld().isChunkLoaded(x, z)) {
                    processChunk(
                            player.getWorld().getChunkAt(x, z)
                    );
                }
            }
        }
    }

    private void processChunk(org.bukkit.Chunk chunk) {

        if (chunk.getWorld().getEnvironment()
                != World.Environment.NORMAL) {
            return;
        }

        ChunkKey key = new ChunkKey(
                chunk.getWorld().getUID(),
                chunk.getX(),
                chunk.getZ()
        );

        if (!processedChunks.add(key)) {
            return;
        }

        FireflyColony colony = createColony(chunk);

        if (colony != null) {
            colonies.put(key, colony);
        }
    }

    // --------------------------------------------------
    // СОЗДАНИЕ КОЛОНИИ
    // --------------------------------------------------

    private FireflyColony createColony(org.bukkit.Chunk chunk) {

        long seed =
                chunk.getWorld().getUID().getMostSignificantBits()
                ^ (long) chunk.getX() * 341873128712L
                ^ (long) chunk.getZ() * 132897987541L;

        Random random = new Random(seed);

        List<HabitatCandidate> candidates = new ArrayList<>();

        for (int attempt = 0;
             attempt < CANDIDATE_ATTEMPTS;
             attempt++) {

            int x = (chunk.getX() << 4) + random.nextInt(16);
            int z = (chunk.getZ() << 4) + random.nextInt(16);

            HabitatCandidate candidate =
                    findHabitat(chunk.getWorld(), x, z);

            if (candidate != null) {
                candidates.add(candidate);
            }
        }

        if (candidates.isEmpty()) {
            return null;
        }

        HabitatCandidate selected =
                candidates.get(random.nextInt(candidates.size()));

        double chance = switch (selected.habitat) {
            case MOSS -> 0.12;
            case RIVER_BANK -> 0.16;
            case LAKE_BANK -> 0.14;
            case SWAMP -> 0.18;
            case FLOWER_FOREST -> 0.10;
            case FOREST_CLEARING -> 0.04;
        };

        if (random.nextDouble() > chance) {
            return null;
        }

        int count = MIN_COLONY_SIZE
                + random.nextInt(
                        MAX_COLONY_SIZE - MIN_COLONY_SIZE + 1
                );

        return new FireflyColony(
                chunk.getWorld(),
                selected.location,
                count,
                random
        );
    }

    // --------------------------------------------------
    // ОПРЕДЕЛЕНИЕ МЕСТ ОБИТАНИЯ
    // --------------------------------------------------

    private HabitatCandidate findHabitat(
            World world,
            int x,
            int z
    ) {

        int surfaceY = world.getHighestBlockYAt(
                x,
                z,
                HeightMap.MOTION_BLOCKING_NO_LEAVES
        );

        Block surface = world.getBlockAt(x, surfaceY, z);

        String biome = world.getBiome(
                x,
                surfaceY,
                z
        ).name();

        // Пещеры, океаны и замёрзшие реки исключены.
        if (biome.equals("LUSH_CAVES")
                || biome.contains("OCEAN")
                || biome.contains("FROZEN_RIVER")) {
            return null;
        }

        Block ground = surface;

        if (surface.getType() == Material.WATER) {

            ground = findNearbyBank(
                    world,
                    x,
                    z,
                    surfaceY
            );

            if (ground == null) {
                return null;
            }
        }

        if (!isSuitableGround(ground.getType())) {
            return null;
        }

        if (!hasSkyAccess(world, ground)) {
            return null;
        }

        if (!hasOpenAir(
                world,
                ground.getX() + 0.5,
                ground.getY() + 1.15,
                ground.getZ() + 0.5
        )) {
            return null;
        }

        // Мох может находиться в любом биоме.
        if (isNearMoss(ground)) {
            return candidate(world, ground, Habitat.MOSS);
        }

        // Обычные и мангровые болота.
        if (biome.contains("SWAMP")) {
            return candidate(world, ground, Habitat.SWAMP);
        }

        // Небольшие реки.
        if (biome.equals("RIVER")
                && hasNearbyWater(world, ground, 4)) {

            return candidate(
                    world,
                    ground,
                    Habitat.RIVER_BANK
            );
        }

        // Небольшие озёра.
        if (hasNearbySmallLake(world, ground, 4)) {
            return candidate(
                    world,
                    ground,
                    Habitat.LAKE_BANK
            );
        }

        // Цветочные леса.
        if (biome.equals("FLOWER_FOREST")
                && ground.getType() == Material.GRASS_BLOCK
                && isOpenClearing(world, ground)) {

            return candidate(
                    world,
                    ground,
                    Habitat.FLOWER_FOREST
            );
        }

        // Обычные лесные поляны.
        if (biome.contains("FOREST")
                && ground.getType() == Material.GRASS_BLOCK
                && isOpenClearing(world, ground)) {

            return candidate(
                    world,
                    ground,
                    Habitat.FOREST_CLEARING
            );
        }

        return null;
    }

    private HabitatCandidate candidate(
            World world,
            Block ground,
            Habitat habitat
    ) {

        Location location = new Location(
                world,
                ground.getX() + 0.5,
                ground.getY() + 1.15,
                ground.getZ() + 0.5
        );

        return new HabitatCandidate(location, habitat);
    }

    // --------------------------------------------------
    // ПОИСК БЕРЕГОВ
    // --------------------------------------------------

    private Block findNearbyBank(
            World world,
            int x,
            int z,
            int waterY
    ) {

        for (int radius = 1; radius <= 4; radius++) {

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {

                    if (Math.abs(dx) != radius
                            && Math.abs(dz) != radius) {
                        continue;
                    }

                    int bx = x + dx;
                    int bz = z + dz;

                    if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
                        continue;
                    }

                    int y = world.getHighestBlockYAt(
                            bx,
                            bz,
                            HeightMap.MOTION_BLOCKING_NO_LEAVES
                    );

                    Block block = world.getBlockAt(bx, y, bz);

                    if (isSuitableGround(block.getType())
                            && Math.abs(y - waterY) <= 2
                            && hasNearbyWater(world, block, 4)) {

                        return block;
                    }
                }
            }
        }

        return null;
    }

    private boolean hasNearbyWater(
            World world,
            Block center,
            int radius
    ) {

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -1; dy <= 1; dy++) {

                    int x = center.getX() + dx;
                    int z = center.getZ() + dz;

                    if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }

                    if (world.getBlockAt(
                            x,
                            center.getY() + dy,
                            z
                    ).getType() == Material.WATER) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    // --------------------------------------------------
    // ОПРЕДЕЛЕНИЕ НЕБОЛЬШИХ ОЗЁР
    // --------------------------------------------------

    private boolean hasNearbySmallLake(
            World world,
            Block center,
            int radius
    ) {

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -1; dy <= 1; dy++) {

                    int x = center.getX() + dx;
                    int y = center.getY() + dy;
                    int z = center.getZ() + dz;

                    if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }

                    Block waterBlock = world.getBlockAt(x, y, z);

                    if (waterBlock.getType() != Material.WATER) {
                        continue;
                    }

                    String waterBiome = world.getBiome(x, y, z).name();

                    if (waterBiome.contains("OCEAN")
                            || waterBiome.equals("RIVER")
                            || waterBiome.equals("FROZEN_RIVER")) {
                        continue;
                    }

                    if (isSmallConnectedWaterBody(
                            world,
                            x,
                            y,
                            z
                    )) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean isSmallConnectedWaterBody(
            World world,
            int startX,
            int startY,
            int startZ
    ) {

        ArrayDeque<Long> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();

        long start = packXZ(startX, startZ);

        queue.add(start);
        visited.add(start);

        int[][] directions = {
                {1, 0},
                {-1, 0},
                {0, 1},
                {0, -1}
        };

        while (!queue.isEmpty() && visited.size() <= 48) {

            long packed = queue.removeFirst();

            int x = unpackX(packed);
            int z = unpackZ(packed);

            for (int[] direction : directions) {

                int nx = x + direction[0];
                int nz = z + direction[1];

                if (!world.isChunkLoaded(nx >> 4, nz >> 4)) {
                    continue;
                }

                long next = packXZ(nx, nz);

                if (visited.contains(next)) {
                    continue;
                }

                boolean water = false;

                for (int dy = -1; dy <= 1; dy++) {

                    if (world.getBlockAt(
                            nx,
                            startY + dy,
                            nz
                    ).getType() == Material.WATER) {

                        water = true;
                        break;
                    }
                }

                if (water) {

                    visited.add(next);
                    queue.addLast(next);

                    if (visited.size() > 48) {
                        return false;
                    }
                }
            }
        }

        return visited.size() >= 6
                && visited.size() <= 48;
    }

    private long packXZ(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    private int unpackX(long packed) {
        return (int) (packed >> 32);
    }

    private int unpackZ(long packed) {
        return (int) packed;
    }

    // --------------------------------------------------
    // МОХ
    // --------------------------------------------------

    private boolean isNearMoss(Block center) {

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -2; dy <= 2; dy++) {

                    if (center.getRelative(
                            dx,
                            dy,
                            dz
                    ).getType() == Material.MOSS_BLOCK) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    // --------------------------------------------------
    // ЛЕСНЫЕ ПОЛЯНЫ
    // --------------------------------------------------

    private boolean isOpenClearing(
            World world,
            Block ground
    ) {

        if (world.getBlockAt(
                ground.getX(),
                ground.getY() + 1,
                ground.getZ()
        ).getLightFromSky() < 12) {
            return false;
        }

        int openPositions = 0;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {

                int x = ground.getX() + dx;
                int z = ground.getZ() + dz;

                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                int y = world.getHighestBlockYAt(
                        x,
                        z,
                        HeightMap.MOTION_BLOCKING_NO_LEAVES
                );

                if (Math.abs(y - ground.getY()) > 2) {
                    continue;
                }

                Block above = world.getBlockAt(x, y + 1, z);

                if (above.isPassable()
                        && above.getLightFromSky() >= 10) {
                    openPositions++;
                }
            }
        }

        return openPositions >= 5;
    }

    // --------------------------------------------------
    // ПРОВЕРКА ПОВЕРХНОСТИ И ПРЕПЯТСТВИЙ
    // --------------------------------------------------

    private boolean hasSkyAccess(
            World world,
            Block ground
    ) {

        for (int y = 1; y <= 6; y++) {

            Block above = ground.getRelative(0, y, 0);

            if (!above.isPassable()) {
                return false;
            }
        }

        return true;
    }

    private boolean hasOpenAir(
            World world,
            double x,
            double y,
            double z
    ) {

        int blockX = (int) Math.floor(x);
        int blockY = (int) Math.floor(y);
        int blockZ = (int) Math.floor(z);

        if (!world.getBlockAt(
                blockX,
                blockY,
                blockZ
        ).isPassable()) {
            return false;
        }

        return world.getBlockAt(
                blockX,
                blockY + 1,
                blockZ
        ).isPassable();
    }

    private boolean isPathClear(
            World world,
            double fromX,
            double fromY,
            double fromZ,
            double toX,
            double toY,
            double toZ
    ) {

        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;

        double distance = Math.sqrt(
                dx * dx + dy * dy + dz * dz
        );

        int steps = Math.max(
                1,
                (int) Math.ceil(distance / 0.20)
        );

        for (int i = 1; i <= steps; i++) {

            double progress = (double) i / steps;

            double x = fromX + dx * progress;
            double y = fromY + dy * progress;
            double z = fromZ + dz * progress;

            if (!hasOpenAir(world, x, y, z)) {
                return false;
            }
        }

        return true;
    }

    private boolean isSuitableGround(Material material) {

        return switch (material) {
            case GRASS_BLOCK,
                    DIRT,
                    COARSE_DIRT,
                    ROOTED_DIRT,
                    PODZOL,
                    MYCELIUM,
                    MOSS_BLOCK,
                    MUD,
                    PACKED_MUD,
                    CLAY,
                    SAND,
                    RED_SAND,
                    GRAVEL -> true;

            default -> false;
        };
    }

    // --------------------------------------------------
    // ПОИСК ИГРОКА
    // --------------------------------------------------

    private Player findNearestPlayer(FireflyColony colony) {

        Player nearest = null;

        double nearestDistance =
                RENDER_DISTANCE * RENDER_DISTANCE;

        for (Player player : Bukkit.getOnlinePlayers()) {

            if (!player.getWorld().equals(colony.world)) {
                continue;
            }

            double distance = player.getLocation()
                    .distanceSquared(colony.center);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }

        return nearest;
    }

    private boolean isPlayerMoving(Player player) {

        long lastMove = lastPlayerMovement.getOrDefault(
                player.getUniqueId(),
                currentTick
        );

        return currentTick - lastMove <= 12L;
    }

    // --------------------------------------------------
    // ПОВЕДЕНИЕ СВЕТЛЯЧКОВ
    // --------------------------------------------------

    private void updateFirefly(
            FireflyColony colony,
            Firefly firefly,
            Player player,
            boolean playerMoving
    ) {

        double playerDistanceSquared =
                firefly.distanceSquared(player.getLocation());

        if (playerDistanceSquared
                <= REACTION_DISTANCE * REACTION_DISTANCE) {

            if (playerMoving) {

                if (firefly.mode != FlightMode.FLEE
                        || currentTick >= firefly.modeUntil) {

                    setFleeTarget(
                            firefly,
                            player,
                            currentTick
                    );
                }

            } else {

                if (firefly.mode != FlightMode.CURIOUS
                        || currentTick >= firefly.nextTargetTick) {

                    setCuriousTarget(
                            firefly,
                            player,
                            currentTick
                    );
                }
            }

        } else if (firefly.mode != FlightMode.FREE
                || currentTick >= firefly.nextTargetTick) {

            setFreeTarget(
                    firefly,
                    colony,
                    currentTick
            );
        }

        moveFirefly(colony.world, firefly);
    }

    // --------------------------------------------------
    // ИСПУГ
    // --------------------------------------------------

    private void setFleeTarget(
            Firefly firefly,
            Player player,
            long tick
    ) {

        Random random = firefly.random;

        double dx =
                firefly.x - player.getLocation().getX();

        double dz =
                firefly.z - player.getLocation().getZ();

        double angle =
                random.nextDouble() * Math.PI * 2.0;

        if (Math.abs(dx) + Math.abs(dz) < 0.15) {
            dx = Math.cos(angle);
            dz = Math.sin(angle);
        }

        double length = Math.sqrt(dx * dx + dz * dz);

        dx /= length;
        dz /= length;

        double side = random.nextDouble(-1.0, 1.0);

        double fleeDistance =
                random.nextDouble(2.0, 3.8);

        firefly.targetX =
                firefly.x + dx * fleeDistance - dz * side;

        firefly.targetY =
                firefly.y + random.nextDouble(0.7, 1.5);

        firefly.targetZ =
                firefly.z + dz * fleeDistance + dx * side;

        firefly.mode = FlightMode.FLEE;

        firefly.modeUntil =
                tick + random.nextLong(24L, 42L);

        firefly.nextTargetTick = firefly.modeUntil;
    }

    // --------------------------------------------------
    // ЛЮБОПЫТСТВО
    // --------------------------------------------------

    private void setCuriousTarget(
            Firefly firefly,
            Player player,
            long tick
    ) {

        Random random = firefly.random;

        double angle =
                random.nextDouble() * Math.PI * 2.0;

        double distance =
                random.nextDouble(1.0, 1.8);

        firefly.targetX =
                player.getLocation().getX()
                + Math.cos(angle) * distance;

        firefly.targetY =
                player.getLocation().getY()
                + random.nextDouble(0.8, 1.8);

        firefly.targetZ =
                player.getLocation().getZ()
                + Math.sin(angle) * distance;

        firefly.mode = FlightMode.CURIOUS;

        firefly.modeUntil =
                tick + random.nextLong(20L, 38L);

        firefly.nextTargetTick = firefly.modeUntil;
    }

    // --------------------------------------------------
    // ОБЫЧНЫЙ ПОЛЁТ
    // --------------------------------------------------

    private void setFreeTarget(
            Firefly firefly,
            FireflyColony colony,
            long tick
    ) {

        Random random = firefly.random;

        double angle =
                random.nextDouble() * Math.PI * 2.0;

        double radius =
                random.nextDouble(0.35, 2.1);

        firefly.targetX =
                colony.center.getX()
                + Math.cos(angle) * radius;

        firefly.targetY =
                colony.center.getY()
                + random.nextDouble(-0.2, 1.5);

        firefly.targetZ =
                colony.center.getZ()
                + Math.sin(angle) * radius;

        firefly.mode = FlightMode.FREE;

        firefly.modeUntil = 0L;

        firefly.nextTargetTick =
                tick + random.nextLong(20L, 45L);
    }

    // --------------------------------------------------
    // ПЕРЕМЕЩЕНИЕ И КОЛЛИЗИЯ
    // --------------------------------------------------

    private void moveFirefly(
            World world,
            Firefly firefly
    ) {

        double dx = firefly.targetX - firefly.x;
        double dy = firefly.targetY - firefly.y;
        double dz = firefly.targetZ - firefly.z;

        double distance = Math.sqrt(
                dx * dx + dy * dy + dz * dz
        );

        if (distance < 0.12) {

            firefly.nextTargetTick = currentTick;

            return;
        }

        double step = Math.min(
                MAX_FLY_SPEED,
                distance
        );

        double nextX =
                firefly.x + dx / distance * step;

        double nextY =
                firefly.y + dy / distance * step;

        double nextZ =
                firefly.z + dz / distance * step;

        if (isPathClear(
                world,
                firefly.x,
                firefly.y,
                firefly.z,
                nextX,
                nextY,
                nextZ
        )) {

            firefly.x = nextX;
            firefly.y = nextY;
            firefly.z = nextZ;

        } else {

            chooseAvoidanceTarget(firefly);
        }
    }

    private void chooseAvoidanceTarget(Firefly firefly) {

        Random random = firefly.random;

        for (int attempt = 0; attempt < 8; attempt++) {

            double angle =
                    random.nextDouble() * Math.PI * 2.0;

            double distance =
                    random.nextDouble(0.5, 1.5);

            double x =
                    firefly.x + Math.cos(angle) * distance;

            double y =
                    firefly.y + random.nextDouble(-0.4, 0.8);

            double z =
                    firefly.z + Math.sin(angle) * distance;

            firefly.targetX = x;
            firefly.targetY = y;
            firefly.targetZ = z;

            return;
        }
    }

    // --------------------------------------------------
    // ВИЗУАЛЬНОЕ ОТОБРАЖЕНИЕ
    // --------------------------------------------------

    private void renderFirefly(
            World world,
            Firefly firefly
    ) {

        Location location = new Location(
                world,
                firefly.x,
                firefly.y,
                firefly.z
        );

        // Основная частица светлячка.
        world.spawnParticle(
                Particle.FIREFLY,
                location,
                1,
                0.0,
                0.0,
                0.0,
                0.0
        );

        // Яркая точка.
        world.spawnParticle(
                Particle.DUST,
                location,
                1,
                0.025,
                0.025,
                0.025,
                0.0,
                FIREFLY_CORE
        );

        // Мягкий ореол.
        world.spawnParticle(
                Particle.DUST,
                location,
                1,
                0.06,
                0.06,
                0.06,
                0.0,
                FIREFLY_HALO
        );
    }

    // --------------------------------------------------
    // ВРЕМЯ СУТОК
    // --------------------------------------------------

    private boolean isNight(World world) {

        long time = world.getTime();

        return time >= 13000L && time < 23000L;
    }

    // --------------------------------------------------
    // ТИПЫ И МОДЕЛИ
    // --------------------------------------------------

    private enum Habitat {
        MOSS,
        RIVER_BANK,
        LAKE_BANK,
        SWAMP,
        FLOWER_FOREST,
        FOREST_CLEARING
    }

    private enum FlightMode {
        FREE,
        CURIOUS,
        FLEE
    }

    private record HabitatCandidate(
            Location location,
            Habitat habitat
    ) {
    }

    private record ChunkKey(
            UUID worldId,
            int x,
            int z
    ) {
    }

    // --------------------------------------------------
    // КОЛОНИЯ
    // --------------------------------------------------

    private static final class FireflyColony {

        private final World world;

        private final Location center;

        private final List<Firefly> fireflies =
                new ArrayList<>();

        private FireflyColony(
                World world,
                Location center,
                int count,
                Random random
        ) {

            this.world = world;
            this.center = center.clone();

            for (int i = 0; i < count; i++) {

                Random flyRandom =
                        new Random(random.nextLong());

                double angle =
                        flyRandom.nextDouble() * Math.PI * 2.0;

                double radius =
                        flyRandom.nextDouble(0.0, 0.65);

                double x =
                        center.getX() + Math.cos(angle) * radius;

                double y =
                        center.getY()
                        + flyRandom.nextDouble(0.0, 0.75);

                double z =
                        center.getZ() + Math.sin(angle) * radius;

                fireflies.add(
                        new Firefly(
                                x,
                                y,
                                z,
                                flyRandom
                        )
                );
            }
        }
    }

    // --------------------------------------------------
    // ОТДЕЛЬНЫЙ СВЕТЛЯЧОК
    // --------------------------------------------------

    private static final class Firefly {

        private double x;
        private double y;
        private double z;

        private double targetX;
        private double targetY;
        private double targetZ;

        private final Random random;

        private FlightMode mode = FlightMode.FREE;

        private long modeUntil;

        private long nextTargetTick;

        private Firefly(
                double x,
                double y,
                double z,
                Random random
        ) {

            this.x = x;
            this.y = y;
            this.z = z;

            this.random = random;

            targetX = x + random.nextDouble(-1.2, 1.2);
            targetY = y + random.nextDouble(-0.4, 0.8);
            targetZ = z + random.nextDouble(-1.2, 1.2);
        }

        private double distanceSquared(Location location) {

            double dx = x - location.getX();

            double dy = y - (location.getY() + 1.0);

            double dz = z - location.getZ();

            return dx * dx + dy * dy + dz * dz;
        }
    }
}
