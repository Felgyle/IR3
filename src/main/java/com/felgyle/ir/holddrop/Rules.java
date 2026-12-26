package com.felgyle.ir.holddrop;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class Rules {
   public static final String FILE = "hold_drop_to_throw_kkp-server.toml";
   public static final String OLD_FILE = "hold_drop_to_throw_kkp-server.properties";
   public static final int FILE_VERSION = 2;
   public static final List<String> KEYS = List.of(
      "placeBlocks",
      "hatchEggs",
      "damagePercent",
      "ownerOnly",
      "pourWater",
      "pourLava",
      "drinkBreak",
      "endless",
      "giveToPlayers",
      "hurtPlayers",
      "cooldown",
      "weaponMinutes",
      "enchantEffects",
      "slowCharge",
      "maxStuck",
      "fireCharge",
      "aimGuide",
      "chargeTenths",
      "headBonus",
      "stunTenths",
      "lasso",
      "feedAnimals",
      "catchThrows",
      "headHits",
      "throwRangePercent",
      "anvilThrowEnchants",
      "longWeaponFlight",
      "lassoRange",
      "longRangePercent",
      "longDamagePercent",
      "twoHandHeavy",
      "litTnt",
      "tntLightTenths",
      "tntFuseTenths",
      "tntBlastInHand",
      "tntBreaksBlocks",
      "brickDamage",
      "brickBreak",
      "creativeKeepThrown"
   );
   public static final int[] DEFAULTS = new int[]{
      1, 1, 100, 0, 0, 0, 1, 0, 1, 1, 5, 10, 1, 1, 32, 0, 0, 7, 50, 10, 1, 1, 1, 1, 70, 1, 1, 16, 120, 125, 1, 1, 6, 50, 1, 1, 2, 1, 1
   };
   public static final int[] MIN = new int[]{
      0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 5, 0, 0, 2, 10, 0, 0, 0, 0, 10, 0, 0, 0, 0, 0
   };
   public static final int[] MAX = new int[]{
      1, 1, 1000, 1, 1, 1, 1, 1, 1, 1, 200, 1440, 1, 1, 4096, 1, 1, 100, 1000, 200, 1, 1, 1, 1, 300, 1, 1, 64, 300, 1000, 1, 1, 20, 100, 1, 1, 20, 1, 1
   };
   public static final List<String> LISTS = List.of(
      "noThrow",
      "noPlace",
      "noStun",
      "longWeapons",
      "notLongWeapons",
      "noThrowKinds",
      "noThrowMods",
      "alwaysThrow",
      "gripPlain",
      "gripThrust",
      "gripGreat",
      "heavyWeapons",
      "notHeavyWeapons",
      "lighters"
   );
   public static final List<List<String>> LIST_DEFAULTS = List.of(
      List.of(),
      List.of(),
      List.of("minecraft:ender_dragon", "minecraft:wither", "minecraft:warden", "minecraft:elder_guardian"),
      List.of(),
      List.of(),
      List.of(),
      List.of(),
      List.of(),
      List.of(),
      List.of(),
      List.of(),
      List.of(),
      List.of(),
      List.of()
   );
   public static final int LIST_MAX = 512;
   public static Consumer<String> log = line -> System.out.println("[Hold Drop to Throw KKP] " + line);
   public boolean placeBlocks = true;
   public boolean hatchEggs = true;
   public int damagePercent = 100;
   public boolean ownerOnly = false;
   public boolean pourWater = false;
   public boolean pourLava = false;
   public boolean drinkBreak = true;
   public boolean endless = false;
   public boolean giveToPlayers = true;
   public boolean hurtPlayers = true;
   public int cooldown = 5;
   public int weaponMinutes = 10;
   public boolean enchantEffects = true;
   public boolean slowCharge = true;
   public int maxStuck = 32;
   public boolean fireCharge = false;
   public boolean aimGuide = false;
   public int chargeTenths = 7;
   public int headBonus = 50;
   public int stunTenths = 10;
   public boolean lasso = true;
   public boolean feedAnimals = true;
   public boolean catchThrows = true;
   public boolean headHits = true;
   public int throwRangePercent = 70;
   public boolean anvilThrowEnchants = true;
   public boolean longWeaponFlight = true;
   public int lassoRange = 16;
   public int longRangePercent = 120;
   public int longDamagePercent = 125;
   public boolean twoHandHeavy = true;
   public boolean litTnt = true;
   public int tntLightTenths = 6;
   public int tntFuseTenths = 50;
   public boolean tntBlastInHand = true;
   public boolean tntBreaksBlocks = true;
   public int brickDamage = 2;
   public boolean brickBreak = true;
   public boolean creativeKeepThrown = true;
   public String changedBy = "";
   public long changedAt;
   private final Map<String, List<String>> lists = new LinkedHashMap<>();
   private final Path file;
   private final Path defaults;
   private long seen = -1L;
   private boolean broken;
   private int version;
   public final RuleLog story;
   private boolean desk;
   private static final List<String> LAYOUT = List.of(
      "[throwing]",
      "-Charging",
      "chargeTenths|Time from the tap to a full-strength throw, in tenths of a second (7 = 0.7 s, 20 = 2 s, 100 = 10 s).|Shorter: throws are faster and hard throws come more often. Long weapons charge in half a second at most.",
      "slowCharge|A player charging a throw walks as slowly as when drawing a bow, and cannot sprint.",
      "cooldown|The least time between two throws of one player, in ticks (20 ticks = 1 second). 0 = no wait.",
      "aimGuide|While charging, dots show the way and a ring where it lands. Off by default: a bow shows nothing either.",
      "-Range",
      "throwRangePercent|How far things fly, in percent of the mod's full throw.|  100 = a weapon flies as far as the game's trident (about 88 blocks at best, 22 blocks straight ahead)|   70 = about 49 blocks at best for a weapon, 30 for a block or an item|   50 = about 30 blocks at best for a weapon|  Above 150 a weapon flies faster than the game's fastest arrow: on Minecraft 1.21.1 and older other players may see it jump.|Long weapons and the lead have their own range: longRangePercent, lassoRange. Damage does not change with range; the dots of aimGuide follow it.",
      "-Damage",
      "damagePercent|How hard a throw hits, in percent. 0 = no damage at all.|  Weapons: compared with a full swing of the same weapon in the hand.|  Anything else: half a heart to a heart at 100.",
      "hurtPlayers|Thrown things may hurt players. The server's own PvP setting must allow it too. Pets are never hurt.",
      "-What can be thrown",
      "endless|Operators keep what they throw; the thrown one is used where it lands but never drops.|Creative players never run out either way.",
      "creativeKeepThrown|Items, weapons and tools thrown in Creative stay in the world (stick in blocks and drop) instead of disappearing.",
      "noThrow|Holding Q on these drops them as the game does: no charge, no throw.",
      "noThrowKinds|Whole kinds never thrown, from every mod, also mods added later (Q drops them).|  kind:blade kind:axe kind:blunt kind:spear kind:trident kind:arrow kind:brick kind:tool|  kind:vanilla (snowball, egg, ender pearl) kind:splash kind:xp|  kind:block kind:egg kind:bucket kind:fire kind:bonemeal kind:drink kind:lead kind:item",
      "noThrowMods|Every item of these mods is never thrown, as mod:<mod id> (mod:minecraft is the game itself).",
      "alwaysThrow|These are thrown even when their kind or mod is closed above. An item in noThrow stays closed.",
      "brickDamage|How hard bricks and stones hit (brick, nether brick, flint, other mods' items tagged or named as bricks),|in half hearts at a full charge (2 = 1 heart). A flick does half; the head bonus and damagePercent count on top.|0 = no hurt, a push only.",
      "brickBreak|A brick or stone thrown hard (charged half or more) breaks where it hits or lands, in crumbs: it is not picked up again.|A light toss stays whole, so it can still be passed to a friend. false: it always drops to pick up again.",
      "-How a blade flies (only the look; empty = by its tag, its name, its look in the hand, then its numbers)",
      "gripPlain|Blades thrown as a sword: end over end.",
      "gripThrust|Blades thrown point first, as a knife (daggers, knives, rapiers).",
      "gripGreat|Great swords: they turn slowly, as something heavy.",
      "-Heavy weapons: two hands (great swords, great axes, mauls; empty = by the blade's grip, a tag, the name, then the numbers)",
      "twoHandHeavy|A heavy weapon is thrown only with the other hand free, heaved over the head in both hands.|While the other hand holds something, holding Q does nothing and says why; a tap still drops it.|Off: it is thrown in one hand then.",
      "heavyWeapons|Weapons always heavy (thrown in both hands).",
      "notHeavyWeapons|Weapons never heavy (thrown in one hand), even a great sword.",
      "[throwing.head_hits]",
      "headHits|A throw on the head (the top quarter of a mob or player) hits harder and can stun.",
      "headBonus|Extra damage of a head hit, in percent. 0 = no bonus.",
      "stunTenths|How long a head hit stuns, in tenths of a second (10 = 1 s). 0 = never stuns.|A mob stands still and does not attack; a player only walks slowly.",
      "noStun|Mobs a head hit never stuns (it still does the extra damage). Bosses of any mod never are.",
      "[weapons]",
      "enchantEffects|A thrown weapon carries its enchantments (Sharpness, Fire Aspect, Knockback, Loyalty, Channeling)|and the thrower's Strength or Weakness, as a swing does. Off: only its attack damage.",
      "anvilThrowEnchants|An anvil puts Loyalty and Channeling from a book on any weapon (from any mod), as on a trident; /enchant gives them too.|The enchanting table never offers them. Off: only a trident takes them, as in the game; weapons that have them keep them.|They work on a throw while enchantEffects is on.",
      "longWeaponFlight|Long weapons (spears, tridents of any mod) fly point first and stick by the tip at the angle they came in,|thrown from a javelin pose, charge in half a second at most and fly by longRangePercent.|Off: they turn end over end and fly as a sword does.|A trident thrown with Q is always the game's own trident.",
      "longRangePercent|How far long weapons fly, in percent of the game's trident thrown with right-click.|  120 = about 115 blocks at best (default); 100 = as far as the game's trident (about 86 blocks)|  Above 150 it flies faster than the game's fastest arrow: on Minecraft 1.21.1 and older other players may see it jump.|throwRangePercent does not change it.",
      "longDamagePercent|How hard a long weapon of the mod (a spear, a mod's trident) hits, in percent of a sword-like throw.|On top of damagePercent. The game's trident keeps its own damage.",
      "longWeapons|Weapons that also fly as long weapons (a mod's spear the game does not know as one).",
      "notLongWeapons|Weapons that never fly as long weapons, even when the game calls them spears or tridents.",
      "ownerOnly|Only the one who threw a weapon may pull it out of a wall. Operators and creative players always may.",
      "weaponMinutes|Minutes before a stuck weapon drops as an item, so a busy server does not fill up. 0 = stays forever.",
      "maxStuck|At most this many stuck weapons in one chunk; the oldest drops when one more sticks. 0 = no limit.",
      "[landing]",
      "placeBlocks|A thrown block is placed where it lands, as the thrower would place it.|Claims, spawn protection and adventure mode still apply.",
      "noPlace|Blocks that fly and drop as items instead of being placed.",
      "hatchEggs|A thrown spawn egg hatches its mob where it lands. Off: it drops as an item.",
      "pourWater|A thrown water bucket (or a mod's fluid) pours where it lands. Off: the full bucket drops.",
      "pourLava|The same for lava. A lava bucket that hits a mob sets it on fire either way.",
      "drinkBreak|A drinkable bottle thrown at full charge breaks on the one it hits, its effects on that one alone.",
      "fireCharge|A thrown fire charge sets fire where it lands. It always sets a mob it hits on fire.",
      "[animals_and_players]",
      "lasso|A thrown lead ties the animal it hits to the thrower, and shows its rope while it flies.|One it cannot tie (out of reach, already on a lead, a monster) never hurts: it comes back to the hand and says why.",
      "lassoRange|How far a thrown lead reaches from the thrower, in blocks. Past it the lead comes back to the hand.|The lead flies fast enough to reach it. An animal caught farther than 9 blocks is pulled in to 6 blocks first,|so the game's lead (which breaks past 10) holds.",
      "feedAnimals|Food thrown at an animal feeds it as from the hand; bones, fish and seeds can tame wolves, cats and parrots.",
      "giveToPlayers|Anything but a weapon or a spawn egg thrown at another player goes into their inventory.",
      "catchThrows|A right-click on a thing flying close by catches it: anything someone threw, a weapon only one's own.",
      "[lit_tnt]",
      "litTnt|Hold Q with TNT and a lighter in the other hand (Flint and Steel, a Fire Charge, or the list lighters): it is lit|during the charge, then thrown lit. Off: TNT is thrown unlit, as a block, and the lighter is not used.",
      "tntLightTenths|When it lights, in tenths of a second from the start of the charge (6 = 0.6 s). Let go before it and it is|thrown unlit. Never sooner than 0.6 s: the other hand must reach the TNT first.",
      "tntFuseTenths|How long the fuse burns from the light, in tenths of a second (50 = 5 s; the game's own TNT: 40).",
      "tntBlastInHand|Held until the fuse runs out, it blows up in the hand. Off: half a second before, it slips from the hand|and falls at the feet, still lit.",
      "tntBreaksBlocks|The blast of a TNT lit this way breaks blocks, as the game's TNT. Off: it still hurts and pushes, but breaks nothing.|The game's own rules on explosions still count.",
      "lighters|More items that light it, besides Flint and Steel, a Fire Charge and anything built on them.|Flint and Steel loses one use a light, a Fire Charge is used up; an item of this list loses one use when it has uses, else one is used up."
   );
   private static final String RULE = "# " + "=".repeat(108);
   private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

   public Rules(Path file, Path defaults) {
      this.file = file;
      this.defaults = defaults;
      this.story = new RuleLog(file, "hold_drop_to_throw_kkp", "Hold Drop to Throw KKP");
   }

   Rules desk(boolean history) {
      this.desk = true;
      if (!history) {
         this.story.off();
      }

      return this;
   }

   boolean broken() {
      return this.broken;
   }

   Map<String, String> raw() {
      Map<String, String> out = new LinkedHashMap<>();
      int[] now = this.values();

      for (int i = 0; i < KEYS.size(); i++) {
         out.put(KEYS.get(i), text(KEYS.get(i), now[i]));
      }

      for (String key : LISTS) {
         out.put(key, "[" + String.join(",", this.list(key)) + "]");
      }

      return out;
   }

   static String text(String key, int value) {
      return isSwitch(key) ? String.valueOf(value != 0) : String.valueOf(value);
   }

   public boolean putRaw(Map<String, String> rules, String by, String how) {
      Map<String, String> before = this.raw();
      int[] next = this.values();

      for (Entry<String, String> rule : rules.entrySet()) {
         String key = rule.getKey();
         String value = rule.getValue() == null ? "" : rule.getValue().trim();
         int at = KEYS.indexOf(key);
         if (at >= 0) {
            if (isSwitch(key)) {
               next[at] = value.equals("true") ? 1 : (value.equals("false") ? 0 : next[at]);
            } else {
               try {
                  next[at] = clamp(key, Integer.parseInt(value));
               } catch (NumberFormatException var12) {
               }
            }
         } else if (LISTS.contains(key) && value.startsWith("[") && value.endsWith("]")) {
            this.lists.put(key, ids(value.substring(1, value.length() - 1)));
         }
      }

      this.apply(next);
      Map<String, String> after = this.raw();
      if (after.equals(before)) {
         return false;
      } else {
         this.changedBy = by == null ? "" : by;
         this.changedAt = System.currentTimeMillis();
         this.note(before, after, by, how);
         this.save();
         this.version++;
         return true;
      }
   }

   private void note(Map<String, String> before, Map<String, String> after, String by, String how) {
      long now = System.currentTimeMillis();
      after.forEach((key, value) -> this.story.note(key, before.get(key), value, by, how, now));
   }

   private void handEdits(Map<String, String> known, long when) {
      Map<String, String> last = this.story.last();
      Map<String, String> before = known != null ? known : last;
      if (!this.desk || !before.isEmpty()) {
         this.story.fileChanged(before, this.raw(), when);
         this.story.remember(this.raw());
      }
   }

   public Rules(Path folder) {
      this(folder.resolve("hold_drop_to_throw_kkp-server.toml"), null);
   }

   public static boolean isSwitch(String key) {
      int at = KEYS.indexOf(key);
      return at >= 0 && MIN[at] == 0 && MAX[at] == 1;
   }

   public static int clamp(String key, int value) {
      int at = KEYS.indexOf(key);
      return at < 0 ? value : Math.max(MIN[at], Math.min(MAX[at], value));
   }

   public Rules fresh() {
      this.story.tick(System.currentTimeMillis());
      long stamp = stamp(this.file);
      if (stamp == this.seen) {
         return this;
      } else {
         this.seen = stamp;
         if (stamp != 0L) {
            Map<String, String> known = this.version > 0 && !this.broken ? this.raw() : null;
            Rules.Toml toml = Rules.Toml.read(this.file);
            if (!toml.ok) {
               this.broken = true;
               log.accept(this.file + ": cannot be read (" + toml.error + "). The rules stay as they were; fix the file and save it again.");
               if (this.version == 0) {
                  this.useValues(Map.of(), this.file.getFileName().toString());
                  this.version++;
               }

               return this;
            } else {
               this.broken = false;

               for (String warning : toml.warnings) {
                  log.accept(this.file.getFileName() + ": " + warning);
               }

               this.useValues(toml.values, this.file.getFileName().toString());
               this.handEdits(known, stamp);
               this.version++;
               return this;
            }
         } else {
            Path old = this.file.resolveSibling("hold_drop_to_throw_kkp-server.properties");
            if (Files.isRegularFile(old)) {
               this.useValues(fromProperties(read(old)), old.getFileName().toString());
               this.version++;
               if (this.desk) {
                  return this;
               } else {
                  this.save();

                  try {
                     Files.move(old, old.resolveSibling("hold_drop_to_throw_kkp-server.properties.old"), StandardCopyOption.REPLACE_EXISTING);
                     log.accept(
                        "moved the rules of "
                           + old.getFileName()
                           + " to hold_drop_to_throw_kkp-server.toml (the old file is kept as hold_drop_to_throw_kkp-server.properties.old)"
                     );
                  } catch (IOException var8) {
                     log.accept(
                        "moved the rules of "
                           + old.getFileName()
                           + " to hold_drop_to_throw_kkp-server.toml; the old file could not be renamed and is no longer read"
                     );
                  }

                  return this;
               }
            } else {
               Map<String, String> start = Map.of();
               String from = "defaults";
               boolean copied = false;
               if (this.defaults != null && Files.isRegularFile(this.defaults)) {
                  Rules.Toml toml = Rules.Toml.read(this.defaults);
                  if (toml.ok) {
                     start = toml.values;
                     from = this.defaults.getFileName().toString();
                     copied = true;
                  } else {
                     log.accept(this.defaults + ": cannot be read (" + toml.error + "); this world starts from the defaults");
                  }
               } else if (this.defaults != null && Files.isRegularFile(this.defaults.resolveSibling("hold_drop_to_throw_kkp-server.properties"))) {
                  start = fromProperties(read(this.defaults.resolveSibling("hold_drop_to_throw_kkp-server.properties")));
                  from = "hold_drop_to_throw_kkp-server.properties";
                  copied = true;
               }

               this.useValues(start, from);
               if (copied) {
                  this.changedBy = "";
                  this.changedAt = 0L;
                  this.story.clearStamps();
               }

               this.version++;
               if (this.desk) {
                  return this;
               } else {
                  this.save();
                  return this;
               }
            }
         }
      }
   }

   private void useValues(Map<String, String> raw, String where) {
      int[] values = new int[KEYS.size()];

      for (int i = 0; i < values.length; i++) {
         String key = KEYS.get(i);
         String text = raw.get(key);
         values[i] = DEFAULTS[i];
         if (text != null) {
            if (isSwitch(key)) {
               if (text.equals("true") || text.equals("1")) {
                  values[i] = 1;
               } else if (!text.equals("false") && !text.equals("0")) {
                  log.accept(where + ": " + key + " = " + text + " is not true or false; it is " + (DEFAULTS[i] != 0) + " (the default)");
               } else {
                  values[i] = 0;
               }
            } else {
               try {
                  int value = Integer.parseInt(text.startsWith("+") ? text.substring(1) : text);
                  values[i] = clamp(key, value);
                  if (values[i] != value) {
                     log.accept(where + ": " + key + " = " + value + " is outside " + MIN[i] + " - " + MAX[i] + "; it is " + values[i]);
                  }
               } catch (NumberFormatException var8) {
                  log.accept(where + ": " + key + " = " + text + " is not a whole number; it is " + DEFAULTS[i] + " (the default)");
               }
            }
         }
      }

      this.apply(values);

      for (int ix = 0; ix < LISTS.size(); ix++) {
         String text = raw.get(LISTS.get(ix));
         this.lists.put(LISTS.get(ix), text == null ? LIST_DEFAULTS.get(ix) : ids(text));
      }

      this.changedBy = raw.getOrDefault("changed.by", raw.getOrDefault("changedBy", "")).trim();
      this.changedAt = raw.containsKey("changed.at") ? whenOf(raw.get("changed.at")) : longNumber(raw.getOrDefault("changedAt", "0"));
      this.story.clearStamps();

      for (String key : Stream.concat(KEYS.stream(), LISTS.stream()).toList()) {
         if (raw.containsKey("changed." + key)) {
            this.story.readStamp(key, raw.get("changed." + key));
         }
      }
   }

   private static Map<String, String> fromProperties(Properties p) {
      Map<String, String> out = new LinkedHashMap<>();

      for (String key : p.stringPropertyNames()) {
         out.put(key, p.getProperty(key).trim());
      }

      return out;
   }

   public int version() {
      return this.version;
   }

   public int[] values() {
      return new int[]{
         this.placeBlocks ? 1 : 0,
         this.hatchEggs ? 1 : 0,
         this.damagePercent,
         this.ownerOnly ? 1 : 0,
         this.pourWater ? 1 : 0,
         this.pourLava ? 1 : 0,
         this.drinkBreak ? 1 : 0,
         this.endless ? 1 : 0,
         this.giveToPlayers ? 1 : 0,
         this.hurtPlayers ? 1 : 0,
         this.cooldown,
         this.weaponMinutes,
         this.enchantEffects ? 1 : 0,
         this.slowCharge ? 1 : 0,
         this.maxStuck,
         this.fireCharge ? 1 : 0,
         this.aimGuide ? 1 : 0,
         this.chargeTenths,
         this.headBonus,
         this.stunTenths,
         this.lasso ? 1 : 0,
         this.feedAnimals ? 1 : 0,
         this.catchThrows ? 1 : 0,
         this.headHits ? 1 : 0,
         this.throwRangePercent,
         this.anvilThrowEnchants ? 1 : 0,
         this.longWeaponFlight ? 1 : 0,
         this.lassoRange,
         this.longRangePercent,
         this.longDamagePercent,
         this.twoHandHeavy ? 1 : 0,
         this.litTnt ? 1 : 0,
         this.tntLightTenths,
         this.tntFuseTenths,
         this.tntBlastInHand ? 1 : 0,
         this.tntBreaksBlocks ? 1 : 0,
         this.brickDamage,
         this.brickBreak ? 1 : 0,
         this.creativeKeepThrown ? 1 : 0
      };
   }

   private void apply(int[] v) {
      this.placeBlocks = v[0] != 0;
      this.hatchEggs = v[1] != 0;
      this.damagePercent = v[2];
      this.ownerOnly = v[3] != 0;
      this.pourWater = v[4] != 0;
      this.pourLava = v[5] != 0;
      this.drinkBreak = v[6] != 0;
      this.endless = v[7] != 0;
      this.giveToPlayers = v[8] != 0;
      this.hurtPlayers = v[9] != 0;
      this.cooldown = v[10];
      this.weaponMinutes = v[11];
      this.enchantEffects = v[12] != 0;
      this.slowCharge = v[13] != 0;
      this.maxStuck = v[14];
      this.fireCharge = v[15] != 0;
      this.aimGuide = v[16] != 0;
      this.chargeTenths = v[17];
      this.headBonus = v[18];
      this.stunTenths = v[19];
      this.lasso = v[20] != 0;
      this.feedAnimals = v[21] != 0;
      this.catchThrows = v[22] != 0;
      this.headHits = v[23] != 0;
      this.throwRangePercent = v[24];
      this.anvilThrowEnchants = v[25] != 0;
      this.longWeaponFlight = v[26] != 0;
      this.lassoRange = v[27];
      this.longRangePercent = v[28];
      this.longDamagePercent = v[29];
      this.twoHandHeavy = v[30] != 0;
      this.litTnt = v[31] != 0;
      this.tntLightTenths = v[32];
      this.tntFuseTenths = v[33];
      this.tntBlastInHand = v[34] != 0;
      this.tntBreaksBlocks = v[35] != 0;
      this.brickDamage = v[36];
      this.brickBreak = v[37] != 0;
      this.creativeKeepThrown = v[38] != 0;
   }

   public List<String> list(String key) {
      List<String> now = this.lists.get(key);
      if (now != null) {
         return now;
      } else {
         int at = LISTS.indexOf(key);
         return at < 0 ? List.of() : LIST_DEFAULTS.get(at);
      }
   }

   public boolean has(String key, String id) {
      return this.list(key).contains(id);
   }

   public boolean changeList(String key, String id, boolean add, String by) {
      return this.changeList(key, id, add, by, "F6");
   }

   public boolean changeList(String key, String id, boolean add, String by, String how) {
      if (LISTS.contains(key) && validId(id)) {
         List<String> now = new ArrayList<>(this.list(key));
         if (add == now.contains(id)) {
            return true;
         } else {
            if (add) {
               if (now.size() >= 512) {
                  return false;
               }

               now.add(id);
            } else {
               now.remove(id);
            }

            String was = "[" + String.join(",", this.list(key)) + "]";
            this.lists.put(key, List.copyOf(now));
            this.changedBy = by == null ? "" : by;
            this.changedAt = System.currentTimeMillis();
            this.story.note(key, was, "[" + String.join(",", now) + "]", by, how, this.changedAt);
            this.save();
            this.version++;
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean validId(String id) {
      return id != null && id.length() <= 128 && id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
   }

   static List<String> ids(String raw) {
      List<String> out = new ArrayList<>();

      for (String part : raw.split(",")) {
         String id = part.trim().toLowerCase(Locale.ROOT);
         if (validId(id) && !out.contains(id) && out.size() < 512) {
            out.add(id);
         } else if (!id.isEmpty() && !validId(id)) {
            log.accept("\"" + part.trim() + "\" in a list is not an id like minecraft:stone; it is left out");
         }
      }

      return List.copyOf(out);
   }

   public boolean set(String key, int value, String by) {
      return this.set(key, value, by, "F6");
   }

   public boolean set(String key, int value, String by, String how) {
      int at = KEYS.indexOf(key);
      if (at < 0) {
         return false;
      } else {
         String was = text(key, this.values()[at]);
         int[] values = this.values();
         values[at] = isSwitch(key) ? (value != 0 ? 1 : 0) : clamp(key, value);
         this.apply(values);
         this.changedBy = by == null ? "" : by;
         this.changedAt = System.currentTimeMillis();
         this.story.note(key, was, text(key, this.values()[at]), by, how, this.changedAt);
         this.save();
         this.version++;
         return true;
      }
   }

   public void save() {
      try {
         Files.createDirectories(this.file.getParent());
         if (this.broken && Files.isRegularFile(this.file)) {
            Path copy = this.file.resolveSibling(this.file.getFileName() + ".broken");
            Files.copy(this.file, copy, StandardCopyOption.REPLACE_EXISTING);
            log.accept(this.file.getFileName() + " could not be read, so it is kept as " + copy.getFileName() + " before the rules are written again");
         }

         Path part = this.file.resolveSibling(this.file.getFileName() + ".part");
         Files.writeString(part, this.text(), StandardCharsets.UTF_8);
         Files.move(part, this.file, StandardCopyOption.REPLACE_EXISTING);
         this.broken = false;
      } catch (IOException var2) {
         log.accept("cannot write " + this.file + ": " + var2.getMessage());
      }

      this.seen = stamp(this.file);
      this.story.remember(this.raw());
   }

   String text() {
      StringBuilder out = new StringBuilder();
      String nl = "\n";
      out.append(RULE)
         .append(nl)
         .append("#  Hold Drop to Throw KKP  -  rules for everyone on this world")
         .append(nl)
         .append(RULE)
         .append(nl)
         .append("#")
         .append(nl)
         .append("#  THIS FILE:   <world>/serverconfig/")
         .append("hold_drop_to_throw_kkp-server.toml")
         .append(nl)
         .append("#               (on a dedicated server: world/serverconfig/...; in singleplayer: saves/<world>/serverconfig/...)")
         .append(nl)
         .append("#  NEW WORLDS:  start from config/")
         .append("hold_drop_to_throw_kkp-server.toml")
         .append(" when you put one there.")
         .append(nl)
         .append("#")
         .append(nl)
         .append("#  HOW TO EDIT")
         .append(nl)
         .append("#   - Change a value, save the file. The server reads it again within a few seconds: no restart needed.")
         .append(nl)
         .append("#   - A switch is  true  or  false.  A number must stay in the range shown above it; a number outside is")
         .append(nl)
         .append("#     brought back into the range and the server log says so.")
         .append(nl)
         .append("#   - A list is ids in quotes, split by commas:  [\"minecraft:tnt\", \"create:wrench\"]   An empty list is  []")
         .append(nl)
         .append("#   - If the file cannot be read (a missing quote, a typo), the server keeps the rules it had and says the")
         .append(nl)
         .append("#     line in the log. Fix it and save again. If a rule is changed in the game meanwhile, your file is kept")
         .append(nl)
         .append("#     beside this one as ")
         .append("hold_drop_to_throw_kkp-server.toml")
         .append(".broken first.")
         .append(nl)
         .append("#   - The same rules can be changed in the game (F6 > Server side, for operators) or with")
         .append(nl)
         .append("#     /holddrop <rule> <value>.  The name of each rule below is the name the command uses.")
         .append(nl)
         .append("#   - When a rule is changed in the game, this file is written again: values stay, your own comments do not.")
         .append(nl)
         .append("#   - A line you delete comes back with its default the next time the file is written.")
         .append(nl)
         .append("#")
         .append(nl)
         .append("#  Sections follow the Server side page on F6:")
         .append(nl)
         .append("#   [throwing]  [throwing.head_hits]  [weapons]  [landing]  [animals_and_players]  [lit_tnt]")
         .append(nl)
         .append(RULE)
         .append(nl);
      int[] values = this.values();

      for (String entry : LAYOUT) {
         if (entry.startsWith("[")) {
            out.append(nl).append(nl).append(entry).append(nl);
         } else if (entry.startsWith("-")) {
            String head = "# --- " + entry.substring(1) + " ";
            out.append(nl).append("    ").append(head).append("-".repeat(Math.max(3, 108 - head.length()))).append(nl);
         } else {
            String[] parts = entry.split("\\|");
            String key = parts[0];
            out.append(nl);

            for (int i = 1; i < parts.length; i++) {
               out.append("    # ").append(parts[i]).append(nl);
            }

            int at = KEYS.indexOf(key);
            if (at >= 0) {
               if (isSwitch(key)) {
                  out.append("    # Default ").append(DEFAULTS[at] != 0).append(nl);
                  out.append("    ").append(key).append(" = ").append(values[at] != 0).append(nl);
               } else {
                  out.append("    # Range ").append(MIN[at]).append(" - ").append(MAX[at]).append("   Default ").append(DEFAULTS[at]).append(nl);
                  out.append("    ").append(key).append(" = ").append(values[at]).append(nl);
               }
            } else {
               int li = LISTS.indexOf(key);
               out.append("    # Default ").append(array(LIST_DEFAULTS.get(li), "")).append(nl);
               out.append("    ").append(key).append(" = ").append(array(this.list(key), "    ")).append(nl);
            }
         }
      }

      out.append(nl)
         .append(nl)
         .append("# ")
         .append("-".repeat(108))
         .append(nl)
         .append("#  Written by the mod. Do not edit below this line.")
         .append(nl)
         .append("# ")
         .append("-".repeat(108))
         .append(nl)
         .append("[changed]")
         .append(nl)
         .append("    by = ")
         .append(quote(this.changedBy))
         .append(nl)
         .append("    at = ")
         .append(quote(this.changedAt <= 0L ? "" : WHEN.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(this.changedAt), ZoneId.systemDefault()))))
         .append(nl)
         .append("    fileVersion = ")
         .append(2)
         .append(nl)
         .append("    # Each rule's last change. Every change, day by day: kkp-history/hold_drop_to_throw_kkp.log")
         .append(nl);
      this.story.stampTexts().forEach((keyx, text) -> out.append("    ").append(keyx).append(" = ").append(quote(text)).append(nl));
      return out.toString();
   }

   private static String array(List<String> ids, String indent) {
      if (ids.isEmpty()) {
         return "[]";
      } else {
         List<String> quoted = new ArrayList<>();

         for (String id : ids) {
            quoted.add(quote(id));
         }

         String one = "[" + String.join(", ", quoted) + "]";
         return one.length() > 100 && !indent.isEmpty() ? "[\n" + indent + "    " + String.join(",\n" + indent + "    ", quoted) + ",\n" + indent + "]" : one;
      }
   }

   private static String quote(String text) {
      return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replaceAll("[\\x00-\\x1f]", " ") + "\"";
   }

   private static long whenOf(String text) {
      if (text != null && !text.isBlank()) {
         try {
            return LocalDateTime.parse(text.trim(), WHEN).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
         } catch (RuntimeException var2) {
            return 0L;
         }
      } else {
         return 0L;
      }
   }

   private static long stamp(Path file) {
      try {
         return Files.isRegularFile(file) ? Files.getLastModifiedTime(file).toMillis() + Files.size(file) : 0L;
      } catch (IOException var2) {
         return 0L;
      }
   }

   static Properties read(Path file) {
      Properties p = new Properties();
      if (file != null && Files.isRegularFile(file)) {
         try (Reader in = Files.newBufferedReader(file)) {
            p.load(in);
         } catch (IllegalArgumentException | IOException var7) {
            p.clear();
         }
      }

      return p;
   }

   static void write(Path file, Properties p, String title) {
      try {
         Files.createDirectories(file.getParent());

         try (Writer out = Files.newBufferedWriter(file)) {
            p.store(out, title);
         }
      } catch (IOException var8) {
      }
   }

   static boolean flag(Properties p, String key, boolean def) {
      String value = p.getProperty(key);
      return value == null ? def : Boolean.parseBoolean(value.trim());
   }

   static int number(Properties p, String key, int def, int min, int max) {
      try {
         return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim())));
      } catch (NumberFormatException var6) {
         return def;
      }
   }

   private static long longNumber(String text) {
      try {
         return Math.max(0L, Long.parseLong(text.trim()));
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   static {
      Owner.server(KEYS, DEFAULTS, MIN, MAX);
   }

   static final class Toml {
      boolean ok = true;
      String error = "";
      final Map<String, String> values = new LinkedHashMap<>();
      final List<String> warnings = new ArrayList<>();

      static Rules.Toml read(Path file) {
         Rules.Toml toml = new Rules.Toml();

         String text;
         try {
            text = Files.readString(file, StandardCharsets.UTF_8);
         } catch (RuntimeException | IOException var4) {
            toml.ok = false;
            toml.error = "cannot open it: " + var4.getMessage();
            return toml;
         }

         toml.parse(text.startsWith("\ufeff") ? text.substring(1) : text);
         return toml;
      }

      void parse(String text) {
         String[] lines = text.split("\r?\n", -1);
         String table = "";

         for (int n = 0; n < lines.length; n++) {
            String line = strip(lines[n]);
            if (line == null) {
               this.fail(n, "a quote is not closed");
               return;
            }

            if (!line.isEmpty()) {
               if (line.startsWith("[")) {
                  if (!line.endsWith("]") || line.length() < 3) {
                     this.fail(n, "a section name needs [ and ]");
                     return;
                  }

                  table = line.substring(1, line.length() - 1).trim();
               } else {
                  int eq = line.indexOf(61);
                  if (eq <= 0) {
                     this.fail(n, "\"" + cut(line) + "\" is not  name = value");
                     return;
                  }

                  String key = line.substring(0, eq).trim();
                  String value = line.substring(eq + 1).trim();
                  if (!key.matches("[A-Za-z0-9_.-]+")) {
                     this.fail(n, "\"" + cut(key) + "\" is not a name");
                     return;
                  }

                  int first = n;
                  if (!value.startsWith("[")) {
                     if (value.startsWith("\"")) {
                        String inner = string(value);
                        if (inner == null) {
                           this.fail(n, "the text of " + key + " is not in one pair of quotes");
                           return;
                        }

                        value = inner;
                     } else if (value.isEmpty()) {
                        this.fail(n, key + " has no value");
                        return;
                     }
                  } else {
                     StringBuilder all = new StringBuilder(value);

                     while (!closed(all.toString()) && n + 1 < lines.length) {
                        String more = strip(lines[++n]);
                        if (more == null) {
                           this.fail(n, "a quote is not closed");
                           return;
                        }

                        all.append(' ').append(more);
                     }

                     if (!closed(all.toString())) {
                        this.fail(first, "the list of " + key + " has no closing ]");
                        return;
                     }

                     String items = items(all.toString());
                     if (items == null) {
                        this.fail(first, "the list of " + key + " must be ids in quotes, split by commas");
                        return;
                     }

                     value = items;
                  }

                  String full = table.isEmpty() ? key : table + "." + key;
                  boolean known = Rules.KEYS.contains(key) || Rules.LISTS.contains(key) || "changed".equals(table);
                  if (!known) {
                     this.warnings.add("line " + (first + 1) + ": " + key + " is not a rule of this mod (left out; check the spelling)");
                  } else if (this.values.containsKey(key) && !"changed".equals(table)) {
                     this.warnings.add("line " + (first + 1) + ": " + key + " is set twice; the last one counts");
                  }

                  if ("changed".equals(table)) {
                     this.values.put(full, value);
                  } else {
                     this.values.put(key, value);
                  }
               }
            }
         }
      }

      private void fail(int line, String why) {
         this.ok = false;
         this.error = "line " + (line + 1) + ": " + why;
      }

      private static String strip(String line) {
         boolean inside = false;

         for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && inside) {
               i++;
            } else if (c == '"') {
               inside = !inside;
            } else if (c == '#' && !inside) {
               return line.substring(0, i).trim();
            }
         }

         return inside ? null : line.trim();
      }

      private static boolean closed(String array) {
         boolean inside = false;

         for (int i = 0; i < array.length(); i++) {
            char c = array.charAt(i);
            if (c == '\\' && inside) {
               i++;
            } else if (c == '"') {
               inside = !inside;
            } else if (c == ']' && !inside) {
               return i == array.length() - 1 || array.substring(i + 1).isBlank();
            }
         }

         return false;
      }

      private static String items(String array) {
         String inner = array.trim();
         inner = inner.substring(1, inner.lastIndexOf(93)).trim();
         List<String> out = new ArrayList<>();
         int i = 0;

         while (i < inner.length()) {
            char c = inner.charAt(i);
            if (c != ',' && !Character.isWhitespace(c)) {
               if (c != '"' && c != '\'') {
                  return null;
               }

               int end = inner.indexOf(c, i + 1);
               if (end < 0) {
                  return null;
               }

               out.add(inner.substring(i + 1, end));
               i = end + 1;
            } else {
               i++;
            }
         }

         return String.join(",", out);
      }

      private static String string(String value) {
         StringBuilder out = new StringBuilder();

         for (int i = 1; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
               out.append(value.charAt(++i));
            } else {
               if (c == '"') {
                  return value.substring(i + 1).isBlank() ? out.toString() : null;
               }

               out.append(c);
            }
         }

         return null;
      }

      private static String cut(String text) {
         return text.length() > 40 ? text.substring(0, 40) + "..." : text;
      }
   }
}
