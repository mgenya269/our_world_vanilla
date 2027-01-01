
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

public final class OurWorldFireflies extends JavaPlugin implements Listener {

    private static final long UPDATE_INTERVAL = 2L;
    private static final long CHUNK_SCAN_INTERVAL = 100L;

    private static final double REACTION_DISTANCE = 3.0;
    private static final double RENDER_DISTANCE = 40.0;

    private static final int MIN_COLONY_SIZE = 1;
    private static final int MAX_COLONY_SIZE = 6;

    private static final int CANDIDATE_ATTEMPTS = 16;

    // Не более двух попыток поиска места за один тик.
    private static final int SCAN_ATTEMPTS_PER_TICK = 2;

    private static final double MAX_FLY_SPEED = 0.045;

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

    private final Map<ChunkKey, ScanJob> pendingScans =
            new HashMap<>();

    private final Set<UUID> lastPlayerMovement =
            new HashSet<>();

    private final Map<UUID, Long> movementTicks =
            new HashMap<>();

    private final ArrayDeque<ChunkKey> scanQueue =
            new ArrayDeque<>();

    private BukkitTask updateTask;

    private long currentTick;

    @Override
    public void onEnable() {

        Bukkit.getPluginManager().registerEvents(this, this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            movementTicks.put(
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

        getLogger().info("OurWorldFireflies enabled safely.");
    }

    @Override
    public void onDisable() {

        if (updateTask != null) {
            updateTask.cancel();
        }

        colonies.clear();
        processedChunks.clear();
        pendingScans.clear();
        scanQueue.clear();
        movementTicks.clear();

        getLogger().info("OurWorldFireflies disabled.");
    }

    // --------------------------------------------------
    // БЕЗОПАСНАЯ РАБОТА С ЧАНКАМИ
    // --------------------------------------------------

    private boolean isChunkLoaded(World world, int x, int z) {
        return world.isChunkLoaded(x >> 4, z >> 4);
    }

    private Block safeBlockAt(World world, int x, int y, int z) {

        if (y < world.getMinHeight()
                || y >= world.getMaxHeight()) {
            return null;
        }

        if (!isChunkLoaded(world, x, z)) {
            return null;
        }

        return world.getBlockAt(x, y, z);
    }

    private Integer safeHighestBlockY(
            World world,
            int x,
            int z
    ) {

        if (!isChunkLoaded(world, x, z)) {
            return null;
        }

        return world.getHighestBlockYAt(
                x,
                z,
                HeightMap.MOTION_BLOCKING_NO_LEAVES
        );
    }

    // --------------------------------------------------
    // СОБЫТИЯ ЧАНКОВ
    // --------------------------------------------------

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {

        if (event.getWorld().getEnvironment()
                != World.Environment.NORMAL) {
            return;
        }

        enqueueChunk(
                event.getWorld(),
                event.getChunk().getX(),
                event.getChunk().getZ()
        );
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {

        ChunkKey key = new ChunkKey(
                event.getWorld().getUID(),
                event.getChunk().getX(),
                event.getChunk().getZ()
        );

        colonies.remove(key);
        processedChunks.remove(key);
        pendingScans.remove(key);

        // Старые элементы очереди безопасно пропускаются.
    }

    // --------------------------------------------------
    // ОЧЕРЕДЬ ПОИСКА КОЛОНИЙ
    // --------------------------------------------------

    private void enqueueChunk(World world, int x, int z) {

        if (world.getEnvironment()
                != World.Environment.NORMAL) {
            return;
        }

        if (!world.isChunkLoaded(x, z)) {
            return;
        }

        ChunkKey key = new ChunkKey(
                world.getUID(),
                x,
                z
        );

        if (processedChunks.contains(key)
                || pendingScans.containsKey(key)) {
            return;
        }

        long seed =
                world.getUID().getMostSignificantBits()
                ^ (long) x * 341873128712L
                ^ (long) z * 132897987541L;

        ScanJob job = new ScanJob(
                world,
                x,
                z,
                new Random(seed)
        );

        pendingScans.put(key, job);
        scanQueue.addLast(key);
    }

    private void processScanQueue() {

        int budget = SCAN_ATTEMPTS_PER_TICK;

        while (budget > 0 && !scanQueue.isEmpty()) {

            ChunkKey key = scanQueue.removeFirst();

            ScanJob job = pendingScans.get(key);

            if (job == null) {
                continue;
            }

            if (!job.world.isChunkLoaded(job.chunkX, job.chunkZ)) {
                pendingScans.remove(key);
                continue;
            }

            processScanAttempt(job);

            budget--;

            if (job.attempts >= CANDIDATE_ATTEMPTS) {

                finishScan(job, key);

                pendingScans.remove(key);
                processedChunks.add(key);

            } else {
                scanQueue.addLast(key);
            }
        }
    }

    private void processScanAttempt(ScanJob job) {

        int x = (job.chunkX << 4)
                + job.random.nextInt(16);

        int z = (job.chunkZ << 4)
                + job.random.nextInt(16);

        HabitatCandidate candidate =
                findHabitat(job.world, x, z);

        if (candidate != null) {
            job.candidates.add(candidate);
        }

        job.attempts++;
    }

    private void finishScan(ScanJob job, ChunkKey key) {

        if (job.candidates.isEmpty()) {
            return;
        }

        HabitatCandidate selected =
                job.candidates.get(
                        job.random.nextInt(job.candidates.size())
                );

        double chance = switch (selected.habitat) {
            case MOSS -> 0.12;
            case RIVER_BANK -> 0.16;
            case LAKE_BANK -> 0.14;
            case SWAMP -> 0.18;
            case FLOWER_FOREST -> 0.10;
            case FOREST_CLEARING -> 0.04;
        };

        if (job.random.nextDouble() > chance) {
            return;
        }

        int count = MIN_COLONY_SIZE
                + job.random.nextInt(
                        MAX_COLONY_SIZE - MIN_COLONY_SIZE + 1
                );

        colonies.put(
                key,
                new FireflyColony(
                        job.world,
                        selected.location,
                        count,
                        job.random
                )
        );
    }

    // --------------------------------------------------
    // ДВИЖЕНИЕ ИГРОКОВ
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

        if (distanceSquared > 0.0025) {
            movementTicks.put(
                    event.getPlayer().getUniqueId(),
                    currentTick
            );
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        movementTicks.remove(event.getPlayer().getUniqueId());
    }

    private boolean isPlayerMoving(Player player) {

        long lastMove = movementTicks.getOrDefault(
                player.getUniqueId(),
                currentTick
        );

        return currentTick - lastMove <= 12L;
    }

    // --------------------------------------------------
    // ПОИСК ЧАНКОВ ВОКРУГ ИГРОКА
    // --------------------------------------------------

    private void scanAroundPlayer(Player player) {

        World world = player.getWorld();

        if (world.getEnvironment()
                != World.Environment.NORMAL) {
            return;
        }

        int centerX = player.getLocation().getChunk().getX();
        int centerZ = player.getLocation().getChunk().getZ();

        int radius = 4;

        for (int x = centerX - radius;
             x <= centerX + radius;
             x++) {

            for (int z = centerZ - radius;
                 z <= centerZ + radius;
                 z++) {

                // Не вызываем getChunkAt для незагруженных чанков.
                enqueueChunk(world, x, z);
            }
        }
    }

    // --------------------------------------------------
    // ГЛАВНЫЙ ЦИКЛ
    // --------------------------------------------------

    private void tickColonies() {

        currentTick += UPDATE_INTERVAL;

        if (currentTick % CHUNK_SCAN_INTERVAL
                < UPDATE_INTERVAL) {

            for (Player player : Bukkit.getOnlinePlayers()) {
                scanAroundPlayer(player);
            }
        }

        processScanQueue();

        for (FireflyColony colony :
                new ArrayList<>(colonies.values())) {

            if (!colony.world.isChunkLoaded(
                    colony.chunkX,
                    colony.chunkZ
            )) {
                continue;
            }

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
    // СОЗДАНИЕ МЕСТ ОБИТАНИЯ
    // --------------------------------------------------

    private HabitatCandidate findHabitat(
            World world,
            int x,
            int z
    ) {

        Integer surfaceY = safeHighestBlockY(world, x, z);

        if (surfaceY == null) {
            return null;
        }

        Block surface = safeBlockAt(
                world,
                x,
                surfaceY,
                z
        );

        if (surface == null) {
            return null;
        }

        String biome = world.getBiome(
                x,
                surfaceY,
                z
        ).name();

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

        if (isNearMoss(ground)) {
            return candidate(world, ground, Habitat.MOSS);
        }

        if (biome.contains("SWAMP")) {
            return candidate(world, ground, Habitat.SWAMP);
        }

        if (biome.equals("RIVER")
                && hasNearbyWater(world, ground, 4)) {

            return candidate(
                    world,
                    ground,
                    Habitat.RIVER_BANK
            );
        }

        if (hasNearbySmallLake(world, ground, 4)) {
            return candidate(
                    world,
                    ground,
                    Habitat.LAKE_BANK
            );
        }

        if (biome.equals("FLOWER_FOREST")
                && ground.getType() == Material.GRASS_BLOCK
                && isOpenClearing(world, ground)) {

            return candidate(
                    world,
                    ground,
                    Habitat.FLOWER_FOREST
            );
        }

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
    // БЕРЕГА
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

                    Integer y = safeHighestBlockY(
                            world,
                            bx,
                            bz
                    );

                    if (y == null) {
                        continue;
                    }

                    Block block = safeBlockAt(
                            world,
                            bx,
                            y,
                            bz
                    );

                    if (block == null) {
                        continue;
                    }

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

                    Block block = safeBlockAt(
                            world,
                            center.getX() + dx,
                            center.getY() + dy,
                            center.getZ() + dz
                    );

                    if (block != null
                            && block.getType() == Material.WATER) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    // --------------------------------------------------
    // НЕБОЛЬШИЕ ОЗЁРА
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

                    Block waterBlock = safeBlockAt(
                            world,
                            x,
                            y,
                            z
                    );

                    if (waterBlock == null
                            || waterBlock.getType() != Material.WATER) {
                        continue;
                    }

                    String waterBiome = world.getBiome(
                            x,
                            y,
                            z
                    ).name();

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

                long next = packXZ(nx, nz);

                if (visited.contains(next)) {
                    continue;
                }

                boolean water = false;

                for (int dy = -1; dy <= 1; dy++) {

                    Block block = safeBlockAt(
                            world,
                            nx,
                            startY + dy,
                            nz
                    );

                    if (block != null
                            && block.getType() == Material.WATER) {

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

        World world = center.getWorld();

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -2; dy <= 2; dy++) {

                    Block block = safeBlockAt(
                            world,
                            center.getX() + dx,
                            center.getY() + dy,
                            center.getZ() + dz
                    );

                    if (block != null
                            && block.getType() == Material.MOSS_BLOCK) {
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

        Block centerAbove = safeBlockAt(
                world,
                ground.getX(),
                ground.getY() + 1,
                ground.getZ()
        );

        if (centerAbove == null
                || centerAbove.getLightFromSky() < 12) {
            return false;
        }

        int openPositions = 0;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {

                int x = ground.getX() + dx;
                int z = ground.getZ() + dz;

                Integer y = safeHighestBlockY(world, x, z);

                if (y == null
                        || Math.abs(y - ground.getY()) > 2) {
                    continue;
                }

                Block above = safeBlockAt(
                        world,
                        x,
                        y + 1,
                        z
                );

                if (above != null
                        && above.isPassable()
                        && above.getLightFromSky() >= 10) {
                    openPositions++;
                }
            }
        }

        return openPositions >= 5;
    }

    // --------------------------------------------------
    // ПОВЕРХНОСТЬ И ПРЕПЯТСТВИЯ
    // --------------------------------------------------

    private boolean hasSkyAccess(
            World world,
            Block ground
    ) {

        for (int y = 1; y <= 6; y++) {

            Block above = safeBlockAt(
                    world,
                    ground.getX(),
                    ground.getY() + y,
                    ground.getZ()
            );

            if (above == null || !above.isPassable()) {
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

        Block first = safeBlockAt(
                world,
                blockX,
                blockY,
                blockZ
        );

        Block second = safeBlockAt(
                world,
                blockX,
                blockY + 1,
                blockZ
        );

        return first != null
                && second != null
                && first.isPassable()
                && second.isPassable();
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
    // ПЕРЕМЕЩЕНИЕ И СТОЛКНОВЕНИЯ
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
    // ОТОБРАЖЕНИЕ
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

        world.spawnParticle(
                Particle.FIREFLY,
                location,
                1,
                0.0,
                0.0,
                0.0,
                0.0
        );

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
    // МОДЕЛИ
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

    private static final class ScanJob {

        private final World world;
        private final int chunkX;
        private final int chunkZ;
        private final Random random;

        private final List<HabitatCandidate> candidates =
                new ArrayList<>();

        private int attempts;

        private ScanJob(
                World world,
                int chunkX,
                int chunkZ,
                Random random
        ) {
            this.world = world;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.random = random;
        }
    }

    // --------------------------------------------------
    // КОЛОНИЯ
    // --------------------------------------------------

    private static final class FireflyColony {

        private final World world;
        private final Location center;

        private final int chunkX;
        private final int chunkZ;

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

            this.chunkX = center.getBlockX() >> 4;
            this.chunkZ = center.getBlockZ() >> 4;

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
