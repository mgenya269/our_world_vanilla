# OUR WORLD Vanilla+ — Plugin inspection

Отчёт создан автоматически через GitHub Actions.
JAR-файлы не запускались. Проверялось только их содержимое.

---

## PrismVanillaPlus-1.0.0.jar

- Размер: 29912 байт
- SHA-256: `00c11084e3d998d36776dcc594149237fe7f0c47f822fb51ef717e833d03ba89`

### Список файлов внутри JAR

- `META-INF/`
- `META-INF/MANIFEST.MF`
- `com/`
- `com/edith/`
- `com/edith/prismvanilla/`
- `com/edith/prismvanilla/PrismCommand.class`
- `com/edith/prismvanilla/PrismVanillaPlus.class`
- `com/edith/prismvanilla/ReloadableModule.class`
- `com/edith/prismvanilla/modules/`
- `com/edith/prismvanilla/modules/AnvilColorModule.class`
- `com/edith/prismvanilla/modules/DeathCoordsModule.class`
- `com/edith/prismvanilla/modules/DoubleDoorModule.class`
- `com/edith/prismvanilla/modules/DurabilityModule.class`
- `com/edith/prismvanilla/modules/GriefGuardModule.class`
- `com/edith/prismvanilla/modules/HarvestModule$1.class`
- `com/edith/prismvanilla/modules/HarvestModule.class`
- `com/edith/prismvanilla/modules/HorseStatsModule.class`
- `com/edith/prismvanilla/modules/LeafDecayModule$1.class`
- `com/edith/prismvanilla/modules/LeafDecayModule.class`
- `com/edith/prismvanilla/modules/NestNotifyModule$1.class`
- `com/edith/prismvanilla/modules/NestNotifyModule.class`
- `com/edith/prismvanilla/modules/RestockModule.class`
- `config.yml`
- `plugin.yml`

### Метаданные и конфигурации

#### `config.yml`

```text
# ============================================================
#  PrismVanilla+ v1.0.0 - configuration
#  Every feature is toggleable. Defaults keep the game feeling
#  100% vanilla - turn things on/off to taste.
#  Apply changes with /prismvanilla reload (no restart needed).
# ============================================================

features:
  # Right-click mature crops to harvest + auto-replant. Seeds are not consumed.
  harvest:
    enabled: true

  # Leaves decay fast after you chop the trunk. Drops stay vanilla.
  leaf-decay:
    enabled: true
    radius: 5          # how far from the broken log to search for leaves
    max-leaves: 128    # safety cap per chopped log
    leaves-per-tick: 8 # staggered so big trees don't lag the server

  # Opening one door of a double door swings both.
  double-doors:
    enabled: true

  # Action-bar ping + sound when a tool/armor drops below a durability threshold.
  durability:
    enabled: true
    threshold-percent: 10.0
    cooldown-seconds: 5

  # Cute warnings near turtle/sniffer eggs, plus a ping when a beehive is full of honey.
  nest-notify:
    enabled: true
    egg-radius: 4
    egg-cooldown-seconds: 15
    beehive-check-seconds: 30
    beehive-radius: 8
    beehive-cooldown-seconds: 600

  # Fine-grained mob griefing, like a per-mob mobGriefing gamerule.
  # false = vanilla behavior (they CAN grief). Set true to protect builds.
  grief-guard:
    enabled: true
    prevent-enderman-pickup: false
    prevent-creeper-grief: false
    prevent-ghast-grief: false

  # Use & color codes when renaming items in an anvil.
  anvil-colors:
    enabled: true

  # Shows a tamed horse/donkey/mule/llama's speed, jump height and health.
  horse-stats:
    enabled: true

  # Appends coordinates to death messages so you can find your stuff.
  death-coords:
    enabled: true

  # Notifies nearby players when a villager unlocks new trades.
  villager-trades:
    enabled: true
    radius: 16

```

#### `plugin.yml`

```text
name: PrismVanillaPlus
version: 1.0.0
main: com.edith.prismvanilla.PrismVanillaPlus
api-version: '1.16'
author: Edith
description: A big super-vanilla enhancement pack. Small subtle features, all toggleable.
commands:
  prismvanilla:
    description: View PrismVanilla+ features or reload the config.
    usage: /prismvanilla [list|reload]
    permission: prismvanilla.admin
    aliases: [pvp, prism]
permissions:
  prismvanilla.admin:
    description: Allows reloading the PrismVanilla+ config.
    default: op

```


---

## survival-unlocked-1.6.0.jar

- Размер: 104350 байт
- SHA-256: `eb4247d1ff8e9d0239d31145e93ae7cbc0191b858d565d51abee9f1d0cd0ff9f`

### Список файлов внутри JAR

- `META-INF/`
- `META-INF/MANIFEST.MF`
- `com/`
- `com/uravgcode/`
- `com/uravgcode/survivalunlocked/`
- `com/uravgcode/survivalunlocked/SurvivalUnlocked.class`
- `com/uravgcode/survivalunlocked/SurvivalUnlockedBootstrap.class`
- `com/uravgcode/survivalunlocked/annotation/`
- `com/uravgcode/survivalunlocked/annotation/ConfigModule.class`
- `com/uravgcode/survivalunlocked/annotation/ConfigValue.class`
- `com/uravgcode/survivalunlocked/command/`
- `com/uravgcode/survivalunlocked/command/CoordinateHudCommand.class`
- `com/uravgcode/survivalunlocked/command/SurvivalUnlockedCommand.class`
- `com/uravgcode/survivalunlocked/data/`
- `com/uravgcode/survivalunlocked/data/BlockDataContainer.class`
- `com/uravgcode/survivalunlocked/dialog/`
- `com/uravgcode/survivalunlocked/dialog/SettingsDialog.class`
- `com/uravgcode/survivalunlocked/event/`
- `com/uravgcode/survivalunlocked/event/CoordinateHudEvent.class`
- `com/uravgcode/survivalunlocked/exception/`
- `com/uravgcode/survivalunlocked/exception/RequiresPlayerException.class`
- `com/uravgcode/survivalunlocked/manager/`
- `com/uravgcode/survivalunlocked/manager/ModuleManager.class`
- `com/uravgcode/survivalunlocked/module/`
- `com/uravgcode/survivalunlocked/module/PluginModule.class`
- `com/uravgcode/survivalunlocked/module/betterarmorstands/`
- `com/uravgcode/survivalunlocked/module/betterarmorstands/ArmorStandPose.class`
- `com/uravgcode/survivalunlocked/module/betterarmorstands/BetterArmorStandsModule.class`
- `com/uravgcode/survivalunlocked/module/bettertridents/`
- `com/uravgcode/survivalunlocked/module/bettertridents/BetterTridentsModule.class`
- `com/uravgcode/survivalunlocked/module/callyourpets/`
- `com/uravgcode/survivalunlocked/module/callyourpets/CallYourPetsModule.class`
- `com/uravgcode/survivalunlocked/module/coordinatehud/`
- `com/uravgcode/survivalunlocked/module/coordinatehud/CoordinateHudModule.class`
- `com/uravgcode/survivalunlocked/module/customshapedportals/`
- `com/uravgcode/survivalunlocked/module/customshapedportals/CustomShapedPortalsModule.class`
- `com/uravgcode/survivalunlocked/module/invisibleitemframes/`
- `com/uravgcode/survivalunlocked/module/invisibleitemframes/InvisibleItemFramesModule.class`
- `com/uravgcode/survivalunlocked/module/keepbabyanimals/`
- `com/uravgcode/survivalunlocked/module/keepbabyanimals/KeepBabyAnimalsModule.class`
- `com/uravgcode/survivalunlocked/module/lockchests/`
- `com/uravgcode/survivalunlocked/module/lockchests/LockChestsModule.class`
- `com/uravgcode/survivalunlocked/module/moremobheads/`
- `com/uravgcode/survivalunlocked/module/moremobheads/MoreMobHeadsModule$HeadData.class`
- `com/uravgcode/survivalunlocked/module/moremobheads/MoreMobHeadsModule$HeadKey.class`
- `com/uravgcode/survivalunlocked/module/moremobheads/MoreMobHeadsModule.class`
- `com/uravgcode/survivalunlocked/module/playerheaddrops/`
- `com/uravgcode/survivalunlocked/module/playerheaddrops/PlayerHeadDropsModule.class`
- `com/uravgcode/survivalunlocked/module/scorchvines/`
- `com/uravgcode/survivalunlocked/module/scorchvines/ScorchVinesModule.class`
- `com/uravgcode/survivalunlocked/module/shearnametags/`
- `com/uravgcode/survivalunlocked/module/shearnametags/ShearNameTagsModule.class`
- `com/uravgcode/survivalunlocked/module/silencemobs/`
- `com/uravgcode/survivalunlocked/module/silencemobs/SilenceMobsModule.class`
- `com/uravgcode/survivalunlocked/module/silktouchpaintings/`
- `com/uravgcode/survivalunlocked/module/silktouchpaintings/SilkTouchPaintingsModule.class`
- `com/uravgcode/survivalunlocked/module/silktouchspawners/`
- `com/uravgcode/survivalunlocked/module/silktouchspawners/SilkTouchSpawnersModule.class`
- `com/uravgcode/survivalunlocked/module/smoothsleeptransition/`
- `com/uravgcode/survivalunlocked/module/smoothsleeptransition/SmoothSleepTransitionModule.class`
- `com/uravgcode/survivalunlocked/module/throwablefireballs/`
- `com/uravgcode/survivalunlocked/module/throwablefireballs/ThrowableFireballsModule.class`
- `com/uravgcode/survivalunlocked/module/transferyourpets/`
- `com/uravgcode/survivalunlocked/module/transferyourpets/TransferYourPetsModule.class`
- `com/uravgcode/survivalunlocked/module/villagersfollowemeralds/`
- `com/uravgcode/survivalunlocked/module/villagersfollowemeralds/VillagerFollowEmeraldsModule.class`
- `com/uravgcode/survivalunlocked/module/zombiehorse/`
- `com/uravgcode/survivalunlocked/module/zombiehorse/ZombieHorseModule.class`
- `com/uravgcode/survivalunlocked/update/`
- `com/uravgcode/survivalunlocked/update/ConfigUpdater.class`
- `com/uravgcode/survivalunlocked/update/UpdateChecker.class`
- `config.yml`
- `heads.yml`
- `paper-plugin.yml`

### Метаданные и конфигурации

#### `config.yml`

```text
# =======================================
# Survival Unlocked Plugin Configuration
# =======================================

config:
  # current plugin version, do not change this
  version: 1.6.0

modules:
  # Armor stands have arms and can change poses when shift-clicked.
  better-armor-stands:
    enabled: true

  # Tridents enchanted with loyalty will return when thrown into the void.
  better-tridents:
    enabled: true

  # Pets can be called to the player by using a goat horn.
  call-your-pets:
    enabled: true
    call-radius: 64
    stop-distance: 4
    follow-time: 100

  # Shows coordinates and direction on the action bar
  # /coordinatehud (survivalunlocked.coordinatehud)
  coordinate-hud:
    enabled: true
    format: <x> <y> <z>  <yellow><direction>
    refresh-interval: 2

  # Build nether portals in any shape, including with crying obsidian.
  custom-shaped-portals:
    enabled: true
    minimum-portal-size: 6
    maximum-portal-width: 21
    maximum-portal-height: 21

  # Make item frames invisible by right-clicking them with shears.
  invisible-item-frames:
    enabled: true

  # Keep animals in their baby form by feeding them a poisonous potato.
  keep-baby-animals:
    enabled: true

  # Lock chests by shift-right-clicking them with a trial key.
  lock-chests:
    enabled: true

  # Mobs have a chance to drop their heads on death. Chances are configurable.
  more-mob-heads:
    enabled: true

  # Players drop their heads when killed by another player.
  player-head-drops:
    enabled: true

  # Scorch vines with flint and steel to stop their growth
  scorch-vines:
    enabled: true

  # Remove nametags from mobs by right-clicking them with shears.
  shear-name-tags:
    enabled: true

  # Use a name tag named silence to mute mobs, or unsilence to restore their sounds.
  silence-mobs:
    enabled: true

  # Destroy paintings with a silk touch tool to collect the exact painting variant.
  silk-touch-paintings:
    enabled: true

  # Mine mob spawners with a silk touch tool to collect and place them for decoration.
  silk-touch-spawners:
    enabled: true

  # Smoothly skips the night with an animation when enough players are sleeping.
  # Use the playersSleepingPercentage gamerule to adjust sleeping percentage.
  smooth-sleep-transition:
    enabled: true
    time-rate: 120

  # Players can throw fireballs from their hand.
  throwable-fireballs:
    enabled: true

  # Pets can be transferred between players by shift-right-clicking them with a leashed pet.
  transfer-your-pets:
    enabled: true

  # Villagers are attracted to players holding emerald blocks.
  villagers-follow-emeralds:
    enabled: true
    follow-speed: 0.6

  # A zombie riding a zombie horse can spawn when a lightning strikes during a thunderstorm.
  zombie-horse:
    enabled: true

```

#### `paper-plugin.yml`

```text
api-version: 1.21.11
name: survival-unlocked
version: 1.6.0
main: com.uravgcode.survivalunlocked.SurvivalUnlocked
bootstrapper: com.uravgcode.survivalunlocked.SurvivalUnlockedBootstrap
description: vanilla friendly survival gameplay improvements
authors:
- UrAvgCode
website: https://uravgcode.com
folia-supported: true

```


---

## LogiCraftt-1.8.jar

- Размер: 173663 байт
- SHA-256: `a133d79ab22381de16111e02ef5dbd7a643bf47d37620f9a5e0eaec9b145e650`

### Список файлов внутри JAR

- `META-INF/`
- `META-INF/MANIFEST.MF`
- `kinkin/`
- `kinkin/logiccraft/`
- `kinkin/logiccraft/commands/`
- `kinkin/logiccraft/commands/CmdLogicCraft.class`
- `kinkin/logiccraft/lang/`
- `kinkin/logiccraft/lang/LanguageManager.class`
- `kinkin/logiccraft/lang/Msg.class`
- `kinkin/logiccraft/LogicCraftPlugin.class`
- `kinkin/logiccraft/modules/`
- `kinkin/logiccraft/modules/ambient/`
- `kinkin/logiccraft/modules/ambient/AmbientSoundModule.class`
- `kinkin/logiccraft/modules/ambient/WaterDripAmbienceModule.class`
- `kinkin/logiccraft/modules/blockphysics/`
- `kinkin/logiccraft/modules/blockphysics/BlockPhysicsModule$1.class`
- `kinkin/logiccraft/modules/blockphysics/BlockPhysicsModule$BlockSnapshot.class`
- `kinkin/logiccraft/modules/blockphysics/BlockPhysicsModule.class`
- `kinkin/logiccraft/modules/blockphysics/CampfireCookAssistModule$1.class`
- `kinkin/logiccraft/modules/blockphysics/CampfireCookAssistModule.class`
- `kinkin/logiccraft/modules/blockphysics/DoorSyncModule$1.class`
- `kinkin/logiccraft/modules/blockphysics/DoorSyncModule.class`
- `kinkin/logiccraft/modules/blockphysics/HarvestReplantModule$1.class`
- `kinkin/logiccraft/modules/blockphysics/HarvestReplantModule.class`
- `kinkin/logiccraft/modules/carryon/`
- `kinkin/logiccraft/modules/carryon/CarryConfig.class`
- `kinkin/logiccraft/modules/carryon/CarryOnModule$1.class`
- `kinkin/logiccraft/modules/carryon/CarryOnModule$PendingContainer.class`
- `kinkin/logiccraft/modules/carryon/CarryOnModule$ReleasedMobGuard.class`
- `kinkin/logiccraft/modules/carryon/CarryOnModule.class`
- `kinkin/logiccraft/modules/carryon/CarryOwnershipStore.class`
- `kinkin/logiccraft/modules/carryon/CarrySession$Kind.class`
- `kinkin/logiccraft/modules/carryon/CarrySession.class`
- `kinkin/logiccraft/modules/carryon/CarrySnapshot.class`
- `kinkin/logiccraft/modules/cavequake/`
- `kinkin/logiccraft/modules/cavequake/CaveQuakeModule.class`
- `kinkin/logiccraft/modules/dynamiclight/`
- `kinkin/logiccraft/modules/dynamiclight/DynamicLightModule$BlockPos.class`
- `kinkin/logiccraft/modules/dynamiclight/DynamicLightModule$ExpiringLight.class`
- `kinkin/logiccraft/modules/dynamiclight/DynamicLightModule$LightProfile.class`
- `kinkin/logiccraft/modules/dynamiclight/DynamicLightModule$PlacedLight.class`
- `kinkin/logiccraft/modules/dynamiclight/DynamicLightModule.class`
- `kinkin/logiccraft/modules/fastflow/`
- `kinkin/logiccraft/modules/fastflow/FastFlowModule.class`
- `kinkin/logiccraft/modules/foodhint/`
- `kinkin/logiccraft/modules/foodhint/FoodHintModule$FoodInfo.class`
- `kinkin/logiccraft/modules/foodhint/FoodHintModule$FoodTable.class`
- `kinkin/logiccraft/modules/foodhint/FoodHintModule.class`
- `kinkin/logiccraft/modules/ghosthud/`
- `kinkin/logiccraft/modules/ghosthud/BiomeTitleModule.class`
- `kinkin/logiccraft/modules/ghosthud/BlockStateHint$State.class`
- `kinkin/logiccraft/modules/ghosthud/BlockStateHint.class`
- `kinkin/logiccraft/modules/ghosthud/GhostHudModule$1.class`
- `kinkin/logiccraft/modules/ghosthud/GhostHudModule.class`
- `kinkin/logiccraft/modules/ghosthud/ToolHint$ToolKey.class`
- `kinkin/logiccraft/modules/ghosthud/ToolHint.class`
- `kinkin/logiccraft/modules/ModuleManager.class`
- `kinkin/logiccraft/modules/oxygen/`
- `kinkin/logiccraft/modules/oxygen/OxygenBottlesModule.class`
- `kinkin/logiccraft/modules/wetboots/`
- `kinkin/logiccraft/modules/wetboots/WetBootsModule.class`
- `kinkin/logiccraft/modules/xpfusion/`
- `kinkin/logiccraft/modules/xpfusion/XpFusionModule.class`
- `kinkin/logiccraft/util/`
- `kinkin/logiccraft/util/ActionBarUtil.class`
- `kinkin/logiccraft/util/Compat.class`
- `kinkin/logiccraft/util/FoliaScheduler.class`
- `kinkin/logiccraft/util/PaperSchedulerBridge.class`
- `kinkin/logiccraft/util/ResourceSync.class`
- `kinkin/logiccraft/util/ScheduledTask.class`
- `kinkin/logiccraft/util/TickUtil.class`
- `config.yml`
- `lang/`
- `lang/en_US.yml`
- `lang/es_MX.yml`
- `lang/manifest.txt`
- `lang/zh_CN.yml`
- `plugin.yml`

### Метаданные и конфигурации

#### `config.yml`

```text
# ============================================================
#  _                 _        _____            __ _   _
# | |               (_)      / ____|          / _| | | |
# | |    ___   __ _ _  ___ | |     _ __ __ _| |_| |_| |_
# | |   / _ \ / _` | |/ __|| |    | '__/ _` |  _| __| __|
# | |___| (_) | (_| | | (__ | |____| | | (_| | | | |_| |_
# |______\___/ \__, |_|\___| \_____|_|  \__,_|_|  \__|\__|
#                __/ |
#               |___/
# ============================================================
# GENERAL CONFIGURATION / CONFIGURACIÓN GENERAL
# ============================================================

language:
  default: "en_US"                      # EN: Default language file / ES: Idioma por defecto
  fallback: "en_MX"                     # EN: Fallback language / ES: Idioma de respaldo
  per_player: true                      # EN: Individual player language / ES: Idioma por jugador

# ============================================================
# Modules / Módulos
# ============================================================
modules:

  ghost_hud:
    enabled: false                      # EN: Info HUD (stats) / ES: HUD con info básica
    actionbar:
      enabled: false                    # EN: Actionbar output / ES: Salida por actionbar
      range_blocks: 5                   # EN: Max detect distance / ES: Distancia máx detección
      tick_period: 5                    # EN: Update period (ticks) / ES: Periodo de actualización

  # ============================================================
  biome_title:
    enabled: true                       # EN: Title on new biome / ES: Título al entrar a bioma
    cooldown_ticks: 160                 # EN: Min ticks between titles / ES: Ticks mínimos entre títulos
    fade_in_ticks: 10                   # EN: Fade in duration / ES: Duración de entrada
    stay_ticks: 35                      # EN: Stay on screen time / ES: Tiempo en pantalla
    fade_out_ticks: 10                  # EN: Fade out duration / ES: Duración de salida
    disabled_worlds: [ ]                # EN: Disabled worlds / ES: Mundos desactivados

    colors:                             # EN: Biome color map / ES: Mapa de color por bioma
      # === Plains / praderas / campos
      PLAINS: "&a"
      SUNFLOWER_PLAINS: "&a"
      MEADOW: "&a"

      # === Forests
      FOREST: "&2"
      FLOWER_FOREST: "&2"
      WINDSWEPT_FOREST: "&2"
      DARK_FOREST: "&2"

      # === Birch
      BIRCH_FOREST: "&a"
      OLD_GROWTH_BIRCH_FOREST: "&a"

      # === Jungle
      JUNGLE: "&a"
      SPARSE_JUNGLE: "&a"
      BAMBOO_JUNGLE: "&a"

      # === Desert / badlands
      DESERT: "&e"
      BADLANDS: "&6"
      WOODED_BADLANDS: "&6"
      ERODED_BADLANDS: "&6"

      # === Savanna
      SAVANNA: "&6"
      SAVANNA_PLATEAU: "&6"
      WINDSWEPT_SAVANNA: "&6"

      # === Taiga
      TAIGA: "&b"
      SNOWY_TAIGA: "&b"
      OLD_GROWTH_PINE_TAIGA: "&b"
      OLD_GROWTH_SPRUCE_TAIGA: "&b"

      # === Snow
      SNOWY_PLAINS: "&f"
      ICE_SPIKES: "&f"
      GROVE: "&f"
      SNOWY_SLOPES: "&f"
      FROZEN_PEAKS: "&f"

      # === Rivers / beaches / shores
      RIVER: "&b"
      FROZEN_RIVER: "&b"
      BEACH: "&e"
      SNOWY_BEACH: "&f"
      STONY_SHORE: "&7"

      # === Oceans
      OCEAN: "&3"
      WARM_OCEAN: "&3"
      LUKEWARM_OCEAN: "&3"
      COLD_OCEAN: "&3"
      FROZEN_OCEAN: "&3"

      # === Deep oceans
      DEEP_OCEAN: "&1"
      DEEP_LUKEWARM_OCEAN: "&1"
      DEEP_COLD_OCEAN: "&1"
      DEEP_FROZEN_OCEAN: "&1"

      # === Mountains
      WINDSWEPT_HILLS: "&7"             # EN: Mountains color / ES: Color montañas
      WINDSWEPT_GRAVELLY_HILLS: "&7"
      JAGGED_PEAKS: "&7"
      STONY_PEAKS: "&7"

      # === Caves
      LUSH_CAVES: "&2"
      DRIPSTONE_CAVES: "&6"
      DEEP_DARK: "&8"

      # === Others / Otros
      MUSHROOM_FIELDS: "&d"
      CHERRY_GROVE: "&d"

  # ============================================================
  dynamic_light:
    enabled: true                       # EN: Light around player / ES: Luz alrededor del jugador
    water_dim:
      enabled: true                     # EN: Reduce light in water / ES: Reduce luz en agua
      reduce_by: 4                      # EN: Light levels to subtract / ES: Niveles de luz a restar
    dropped_items:
      enabled: true
      radius: 16
    torch_respect_particles: true       # EN: Align with particles / ES: Alinearse con partículas
    tick_period: 3                      # EN: Update period / ES: Periodo de actualización
    cleanup_delay_ticks: 6              # EN: Delay before removal / ES: Retraso antes de limpiar
    light_level: 15                     # EN: Light level (15 max) / ES: Nivel de luz (15 máx)
    place_at: "FEET"                    # FEET or HEAD
    disabled_worlds: [ ]                # EN: Disabled worlds / ES: Mundos desactivados
    water_extinguish: true              # EN: Extinguish in water / ES: Apagar en agua
    items:                              # EN: Light-emitting items / ES: Items que emiten luz
      - TORCH
      - SOUL_TORCH
      - LANTERN
      - SOUL_LANTERN
      - GLOWSTONE
      - SEA_LANTERN
      - SHROOMLIGHT
      - OCHRE_FROGLIGHT
      - VERDANT_FROGLIGHT
      - PEARLESCENT_FROGLIGHT
      - CAMPFIRE
      - BEACON
      - END_ROD
      - CRYING_OBSIDIAN

  # ============================================================
  block_physics:
    enabled: true                       # EN: Falling blocks tweaks / ES: Ajuste bloques que caen
    disabled_worlds: [ ]
    smart_suffocation:
      enabled: true                     # EN: Prevents cheap suffocation / ES: Evita asfixia injusta
      max_falling_blocks_safe: 3        # EN: Max blocks to break / ES: Máx bloques a romper
      check_radius: 1.6                 # EN: Detection radius / ES: Radio de detección
    compaction:
      enabled: true                     # EN: Compact large stacks / ES: Compacta pilas grandes
      min_stack_to_compact: 8           # EN: Min size to compact / ES: Tamaño mín compactación
      gravel_to: COBBLESTONE            # EN: Gravel result / ES: Resultado grava
      sand_to: SANDSTONE                # EN: Sand result / ES: Resultado arena
    chain_collapse:
      enabled: true                     # EN: Chain sand/gravel fall / ES: Caída en cadena
      max_column_height: 40             # EN: Max column height / ES: Altura máx columna
      delay_ticks_per_block: 2          # EN: Delay per block / ES: Retraso por bloque
      only_same_material: true          # EN: Exact material only / ES: Solo mismo material

  # ============================================================
  xp_fusion:
    enabled: true                       # EN: Merges nearby XP / ES: Fusiona XP cercana
    tick_period: 20                     # EN: Update period / ES: Periodo actualización
    radius_blocks: 12                   # EN: Merge radius / ES: Radio de fusión
    glow_threshold_xp: 15               # EN: Glow at this XP / ES: Brillar con esta XP
    particle_on_merge: true             # EN: Particles on merge / ES: Partículas al fusionar

  # ============================================================
  fast_flow:
    enabled: true                       # EN: Transfer utilities / ES: Utilidades de transferencia
    siphon:
      enabled: true                     # EN: Siphon from containers / ES: Sifonear contenedores
      allow_ender_chest_item: true      # EN: Ender chest siphon / ES: Sifón de Ender chest
      allow_shulker_boxes: true         # EN: Shulker siphon / ES: Sifón de Shulkers
    quick_deposit:
      enabled: true                     # EN: SHIFT+R-Click deposit / ES: SHIFT+ClickD depósito
      only_deposit_items_already_in_container: true # EN: Safer deposit / ES: Depósito más seguro
      include_hotbar: true              # EN: Deposit hotbar / ES: Incluir hotbar

  # ============================================================
  oxygen_bottles:
    enabled: true                       # EN: Refill oxygen with bottles / ES: Relleno con botellas
    bubbles: 4                          # EN: Bubbles restored / ES: Burbujas restauradas 4 = 3 Bubbles/Burbujas
    cooldown_ticks: 30                  # EN: Cooldown / ES: Cooldown
    fill_delay_ticks: 5                 # EN: Fill delay / ES: Retraso de relleno
    require_underwater_eyes: true       # EN: Eyes underwater req / ES: Ojos bajo el agua req
    consume_bottle: true                # EN: Consume bottle / ES: Consume botella

  # ============================================================
  cave_quake:
    enabled: true                       # EN: Cave quakes / ES: Temblores en cuevas
    disabled_worlds: [ ]
    tick_period: 60                     # EN: Check period / ES: Periodo de chequeo
    min_y: -10                          # EN: Trigger below Y / ES: Activar bajo Y
    cooldown_ticks: 1200                 # EN: Cooldown (60s) / ES: Cooldown (60s)
    chance_per_check: 0.32               # EN: Trigger chance / ES: Probabilidad
    radius_blocks: 40                   # EN: Effect radius / ES: Radio de efecto
    max_dripstone_drop: 8               # EN: Max dripstones / ES: Máximo de dripstones
    falling_hurts: true                 # EN: Blocks hurt players / ES: Bloques dañan
    two_phase:
      enabled: true                     # EN: Warning phase / ES: Fase de advertencia
      warning_delay_ticks: 36           # EN: Delay to impact / ES: Retraso al impacto
      warning_particles: true           # EN: Show particles / ES: Mostrar partículas
    cave_size_gate:
      enabled: true                    # EN: Air ratio check / ES: Ratio de aire requerido
      samples: 30
      sample_radius: 10
      air_ratio_required: 0.40
    loose_gravel:
      enabled: true                     # EN: Extra gravel falls / ES: Caída de grava extra
      radius_blocks: 10
      max_falls: 18
      delay_ticks_between: 1
      include_sand: true
    screen_shake:
      enabled: false                     # EN: Shake settings / ES: Ajuste de sacudida
      shakes: 6
      interval_ticks: 3
      strength: 0.03
      rotate_camera: false
      yaw_jitter_degrees: 1.5
      pitch_jitter_degrees: 1.0
      restore_view: false
      ignore_in_water: true
      ignore_if_flying: true
    audio:
      enabled: true                     # EN: Quake sounds / ES: Sonidos de temblor
      warning_pulses: 4
      warning_interval_ticks: 6
      warning_volume: 1.0
      impact_volume: 1.1
      far_rumble_radius: 12

  # ============================================================
  ambient_sound:
    enabled: true                       # EN: Ambient sounds / ES: Sonidos ambientales
    fade_in_step: 0.20                  # EN: Fade in speed / ES: Velocidad entrada
    fade_out_step: 0.10                 # EN: Fade out speed / ES: Velocidad salida
    min_intensity_to_play: 0.15         # EN: Min intensity / ES: Intensidad mín
    disabled_worlds: [ ]
    tick_period: 40                     # EN: Check period / ES: Periodo chequeo
    chance_per_check: 0.18              # EN: Play chance / ES: Probabilidad
    cooldown_ticks: 200                 # EN: Cooldown / ES: Cooldown
    cave_gate:
      enabled: true                     # EN: Cave detection / ES: Detección cueva
      samples: 36
      sample_radius: 10
      air_ratio_required: 0.68
      min_y: 30
    mountain_gate:
      enabled: true                     # EN: Mountain detection / ES: Detección montaña
      min_y: 140
    volume: 0.55                        # EN: Volume / ES: Volumen
    radius: 12                          # EN: Sound radius / ES: Radio sonido

  # ============================================================
  water_drip:
    enabled: true                       # EN: Water dripping / ES: Goteo de agua
    disabled_worlds: [ ]
    tick_period: 40                     # EN: Check period / ES: Periodo
    chance_per_check: 0.20              # EN: Chance / ES: Probabilidad
    cooldown_ticks: 140                 # EN: Cooldown / ES: Cooldown
    volume: 0.45                        # EN: Volume / ES: Volumen
    max_y: 40                           # EN: Max Y level / ES: Nivel Y máximo
    scan_up_blocks: 8                   # EN: Scan distance / ES: Escaneo hacia arriba
    radius: 10                          # EN: Player radius / ES: Radio jugador

  # ============================================================
  campfire_cook:
    enabled: true                       # EN: Auto campfire cook / ES: Cocinar en fogata auto
    radius: 2                           # EN: Effect radius / ES: Radio de efecto
    cook_ticks: 80                      # EN: Cooking time / ES: Tiempo cocción

  # ============================================================
  door_sync:
    enabled: true                       # EN: Sync double doors / ES: Sincronizar puertas dobles
    include_trapdoors: true             # EN: Trapdoors sync / ES: Sincronizar trampillas
    include_fence_gates: true           # EN: Fence gates sync / ES: Sincronizar vallas

  # ============================================================
  harvest_replant:
    enabled: true                       # EN: Auto replant / ES: Replantado auto

  # ============================================================
  wet_boots:
    enabled: true                       # EN: Wet feet effects / ES: Efecto botas mojadas
    disabled_worlds: [ ]
    duration_ticks: 200                 # EN: Effect duration / ES: Duración efecto
    step_cooldown_ticks: 6              # EN: Step cooldown / ES: Cooldown por paso
    splash_on_exit: true                # EN: Exit splash / ES: Splash al salir
    drip_particles: true                # EN: Drip particles / ES: Partículas goteo
    drip_chance_per_step: 0.20          # EN: Drip chance / ES: Probabilidad goteo
    volume: 0.45                        # EN: Sound volume / ES: Volumen sonido
    pitch_min: 0.9                      # EN: Min pitch / ES: Pitch mín
    pitch_max: 1.15                     # EN: Max pitch / ES: Pitch máx
    ignore_if_flying: true              # EN: Ignore flying / ES: Ignorar si vuela
    ignore_if_sneaking: false           # EN: Ignore sneaking / ES: Ignorar si se agacha
    require_on_ground: true             # EN: Ground req / ES: Req estar en suelo

  # ============================================================
  food_hint:
    enabled: true                       # EN: Hunger/Sat hints / ES: Hints de hambre/saturación
    show_on_hold: true                  # EN: Show on item hold / ES: Mostrar al sostener
    show_on_eat: true                   # EN: Show when eating / ES: Mostrar al comer
    force_config_text: true
    debug_prefix: false
    tick_period: 10                        # EN: Update period / ES: Periodo actualización
    hold_keep_ticks: 40                    # EN: Persistence / ES: Persistencia
    text: "&e{food}  &8|  {psat} {satbar}" # EN: Template / ES: Plantilla "&e  &6+{sat}✨  {bar}  &8|  &6SAT:{psat} {satbar}"
    parts:
      show_food_gain: true
      show_sat_gain: false      # <- aquí quitas el “+102.4%/sat gain” ya al 100%
      show_food_bar: false
      show_player_sat: true
      show_player_sat_bar: true
      show_name: false

  # ============================================================
  carry_on:
    enabled: true # Enable/Disable system | Activar/Desactivar sistema
    disabled_worlds: [ ] # Blacklisted worlds | Mundos desactivados

    require_sneak: true # Must be sneaking | Requiere estar agachado
    require_empty_hand: true # Must have empty hand | Mano vacía requerida
    cooldown_ticks: 15 # Wait time between uses | Tiempo de espera entre usos

    visuals:
      use_display_entities: true
      update_period_ticks: 2
      offset: { x: 0.0, y: -0.55, z: 0.55 }
      scale: 0.70

    blocks:
      enabled: true # Block pickup | Recogida de bloques
      max_pickup_distance: 4.0
      max_place_distance: 5.0
      allow_double_chests: false
      allowed_blocks: # List of carryable blocks | Lista de bloques permitidos
        - CHEST
        - TRAPPED_CHEST
        - BARREL
        - FURNACE
        - BLAST_FURNACE
        - SMOKER
        - SHULKER_BOX
        - WHITE_SHULKER_BOX
        - ORANGE_SHULKER_BOX
        - MAGENTA_SHULKER_BOX
        - LIGHT_BLUE_SHULKER_BOX
        - YELLOW_SHULKER_BOX
        - LIME_SHULKER_BOX
        - PINK_SHULKER_BOX
        - GRAY_SHULKER_BOX
        - LIGHT_GRAY_SHULKER_BOX
        - CYAN_SHULKER_BOX
        - PURPLE_SHULKER_BOX
        - BLUE_SHULKER_BOX
        - BROWN_SHULKER_BOX
        - GREEN_SHULKER_BOX
        - RED_SHULKER_BOX
        - BLACK_SHULKER_BOX
        - FLOWER_POT

    mobs:
      enabled: true # Mob pickup | Recogida de mobs
      allowed_entities: [ CHICKEN, RABBIT, SHEEP, PIG, COW, WOLF, CAT, FOX, ARMADILLO ]
      disallow_hostile: true # No hostile mobs | No mobs hostiles
      disallow_bosses: true # No bosses | No jefes
      disallow_leashed: true # No leashed mobs | No mobs con correa
      disallow_with_passengers: true # No mobs with riders | No mobs con pasajeros

      combat_lock:
        enabled: true # Disable in combat | Desactivar en combate
        lock_ticks_after_damage: 120

      penalties:
        speed_multiplier: 0.80 # Movement speed | Velocidad de movimiento
        disable_sprint: false
        disable_jump: false
        disable_flight: true # Disable fly while carrying | Desactiva vuelo al cargar

    safety:
      on_logout: "RESTORE_ORIGINAL" # | PLACE_NEAR | RESTORE_ORIGINAL #Action on logout | Acción al desconectarse
```

#### `plugin.yml`

```text
name: LogiCraftt
main: kinkin.logiccraft.LogicCraftPlugin
version: "1.8.1"
api-version: "1.20"
folia-supported: true
author: Kinkin
description: LogiCraftt - realism + comfort + immersion (no mods)

softdepend: [AeternumSeasons]

commands:
  logiccraft:
    description: Main command
    usage: "/logiccraft <reload|lang|modules>"
    aliases: [lc]

  atlas:
    description: Explorer Atlas
    usage: /atlas give [player] | /atlas reload
    permission: logiccraft.atlas

permissions:
  logiccraft.admin:
    description: Admin permission
    default: op

  logiccraft.atlas:
    default: op

```


---

Проверка не подтверждает совместимость плагинов с сервером и не заменяет тестирование в Minecraft.