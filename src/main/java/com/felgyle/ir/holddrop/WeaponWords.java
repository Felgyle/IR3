package com.felgyle.ir.holddrop;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public final class WeaponWords {
   public static final List<String> SPEAR = List.of(
      "spear",
      "javelin",
      "pike",
      "lance",
      "halberd",
      "glaive",
      "trident",
      "bident",
      "partisan",
      "ranseur",
      "spontoon",
      "polearm",
      "poleaxe",
      "pollaxe",
      "naginata",
      "yari",
      "guandao",
      "qiang",
      "harpoon",
      "dory",
      "sarissa",
      "assegai",
      "pilum",
      "fauchard",
      "bardiche",
      "voulge",
      "billhook",
      "lucerne",
      "pitchfork",
      "guisarme",
      "spetum",
      "corseque",
      "lochaber",
      "partizan",
      "awlspear",
      "hasta",
      "lancea",
      "kontos",
      "xyston",
      "framea",
      "angon",
      "verutum",
      "soliferrum",
      "plumbata",
      "goedendag",
      "sovnya",
      "warfork",
      "dart",
      "longinus",
      "gungnir",
      "bisento",
      "nagamaki",
      "sasumata",
      "tsukubo",
      "sodegarami",
      "jumonji",
      "ji",
      "woldo",
      "dangpa",
      "trishula",
      "trishul",
      "bhala",
      "iklwa",
      "tepoztopilli",
      "ahlspiess",
      "lucern"
   );
   public static final List<String> AXE = List.of(
      "axe", "hatchet", "tomahawk", "labrys", "franziska", "francisca", "tabar", "sagaris", "valaska", "ciupaga", "masakari", "parashu", "bhuj", "ono"
   );
   public static final List<String> BLUNT = List.of(
      "mace",
      "hammer",
      "warhammer",
      "maul",
      "club",
      "cudgel",
      "flail",
      "morningstar",
      "bludgeon",
      "truncheon",
      "kanabo",
      "tetsubo",
      "shillelagh",
      "warpick",
      "battlestaff",
      "quarterstaff",
      "mallet",
      "gada",
      "nunchaku",
      "nunchucks",
      "tonfa",
      "baton",
      "crowbar",
      "knobkerrie",
      "knobkerry",
      "sledgehammer",
      "mjolnir",
      "bostaff",
      "bo",
      "knuckles",
      "knuckleduster",
      "whip",
      "kusari",
      "jitte",
      "tessen",
      "warfan",
      "gunbai",
      "morgenstern"
   );
   public static final List<String> BLADE = List.of(
      "sword",
      "saber",
      "sabre",
      "katana",
      "tachi",
      "odachi",
      "nodachi",
      "wakizashi",
      "rapier",
      "estoc",
      "scimitar",
      "cutlass",
      "falchion",
      "claymore",
      "zweihander",
      "flamberge",
      "gladius",
      "spatha",
      "khopesh",
      "kopis",
      "shamshir",
      "talwar",
      "tulwar",
      "dao",
      "jian",
      "longblade",
      "machete",
      "cleaver",
      "kukri",
      "kris",
      "katar",
      "uchigatana",
      "kodachi",
      "ninjato",
      "ninjaken",
      "shirasaya",
      "tsurugi",
      "chokuto",
      "zanbato",
      "aikuchi",
      "kaiken",
      "kogatana",
      "kusarigama",
      "masamune",
      "muramasa",
      "kusanagi",
      "dadao",
      "podao",
      "zhanmadao",
      "miaodao",
      "liuyedao",
      "niuweidao",
      "hudiedao",
      "changdao",
      "hwando",
      "geom",
      "keris",
      "kampilan",
      "barong",
      "golok",
      "parang",
      "bolo",
      "karambit",
      "kerambit",
      "klewang",
      "mandau",
      "balisong",
      "khanda",
      "pata",
      "urumi",
      "kirpan",
      "bichuwa",
      "khukuri",
      "aruval",
      "kilij",
      "yataghan",
      "khanjar",
      "jambiya",
      "pulwar",
      "nimcha",
      "flyssa",
      "takoba",
      "shotel",
      "kaskara",
      "kpinga",
      "zulfiqar",
      "broadsword",
      "backsword",
      "smallsword",
      "messer",
      "falx",
      "rhomphaia",
      "sica",
      "xiphos",
      "makhaira",
      "dussack",
      "katzbalger",
      "schiavona",
      "anelace",
      "cinquedea",
      "spadroon",
      "spada",
      "montante",
      "espadon",
      "zweihaender",
      "epee",
      "excalibur",
      "caliburn",
      "durendal",
      "tyrfing",
      "dainsleif",
      "switchblade",
      "chainsword",
      "dagger",
      "knife",
      "kunai",
      "tanto",
      "dirk",
      "stiletto",
      "sai",
      "shiv",
      "baselard",
      "seax",
      "misericorde",
      "bowie",
      "skean",
      "sgian",
      "rondel",
      "pugio",
      "athame",
      "bayonet",
      "poignard",
      "kozuka",
      "dha",
      "scythe",
      "sickle",
      "kama",
      "chakram",
      "shuriken",
      "boomerang",
      "throwing",
      "harpe",
      "warscythe"
   );
   public static final List<String> TOOL_PICKAXE = List.of("pickaxe", "pick", "mattock", "paxel", "picaxe");
   public static final List<String> TOOL_SHOVEL = List.of("shovel", "spade", "excavator", "trowel");
   public static final List<String> TOOL_HOE = List.of("hoe", "tiller", "cultivator");
   public static final List<String> PARTS = List.of(
      "head",
      "heads",
      "handle",
      "hilt",
      "pommel",
      "crossguard",
      "shaft",
      "part",
      "parts",
      "fragment",
      "shard",
      "blueprint",
      "template",
      "pattern",
      "mold",
      "mould",
      "upgrade",
      "smithing",
      "sheath",
      "scabbard",
      "rack",
      "stand",
      "display",
      "banner",
      "trophy",
      "plaque",
      "spawn",
      "egg",
      "blank",
      "unfinished",
      "fish",
      "fishing"
   );
   public static final List<String> BLADE_PART = List.of(
      "small", "broad", "large", "tough", "tool", "saw", "grass", "kelp", "fan", "turbine", "propeller", "windmill", "rotor", "mixer", "shear", "shears"
   );
   public static final List<String> JOINERS = List.of(
      "battle",
      "great",
      "war",
      "hand",
      "double",
      "twin",
      "long",
      "short",
      "dual",
      "heavy",
      "light",
      "throwing",
      "pole",
      "pick",
      "broad",
      "giant",
      "bearded",
      "dane",
      "viking",
      "executioner",
      "headsman",
      "iron",
      "steel"
   );
   public static final List<String> TAGS_SPEAR = List.of(
      "minecraft:spears",
      "c:tools/spear",
      "c:tools/spears",
      "c:spears",
      "forge:tools/spears",
      "c:tools/javelins",
      "forge:tools/javelins",
      "c:tools/halberds",
      "forge:tools/halberds"
   );
   public static final List<String> TAGS_TRIDENT = List.of("c:tools/trident", "c:tools/tridents", "c:tridents", "forge:tools/tridents");
   public static final List<String> TAGS_AXE = List.of("minecraft:axes", "c:tools/axe", "c:tools/axes", "c:axes", "forge:tools/axes");
   public static final List<String> TAGS_BLUNT = List.of(
      "c:tools/mace", "c:tools/maces", "c:maces", "forge:tools/maces", "c:tools/hammer", "c:tools/hammers", "forge:tools/hammers"
   );
   public static final List<String> TAGS_BLADE = List.of(
      "minecraft:swords",
      "c:tools/sword",
      "c:tools/swords",
      "c:swords",
      "forge:tools/swords",
      "c:tools/knife",
      "c:tools/knives",
      "forge:tools/knives",
      "c:tools/dagger",
      "c:tools/daggers",
      "forge:tools/daggers"
   );
   public static final List<String> TAGS_MELEE = List.of("c:tools/melee_weapon", "c:tools/melee_weapons");
   public static final List<String> TAGS_RANGED = List.of(
      "forge:tools/bows", "forge:tools/crossbows", "c:bows", "c:tools/bow", "c:tools/crossbow", "c:tools/ranged_weapon", "c:tools/ranged_weapons"
   );
   public static final List<String> TAGS_SHIELD = List.of("forge:tools/shields", "c:shields", "c:tools/shields", "c:tools/shield");
   public static final List<String> TAGS_PICKAXE = List.of("minecraft:pickaxes", "forge:tools/pickaxes", "c:pickaxes", "c:tools/pickaxes", "c:tools/pickaxe");
   public static final List<String> TAGS_SHOVEL = List.of("minecraft:shovels", "forge:tools/shovels", "c:shovels", "c:tools/shovels", "c:tools/shovel");
   public static final List<String> TAGS_HOE = List.of("minecraft:hoes", "forge:tools/hoes", "c:hoes", "c:tools/hoes", "c:tools/hoe");
   public static final List<String> BLADE_THRUST = List.of(
      "rapier",
      "estoc",
      "epee",
      "smallsword",
      "stiletto",
      "spadroon",
      "tuck",
      "dagger",
      "dirk",
      "kunai",
      "sai",
      "misericorde",
      "rondel",
      "poignard",
      "bayonet",
      "baselard",
      "pugio",
      "tanto",
      "kaiken",
      "aikuchi",
      "stylet",
      "fleuret",
      "colichemarde",
      "koncerz"
   );
   public static final List<String> BLADE_GREAT = List.of(
      "claymore",
      "zweihander",
      "zweihaender",
      "flamberge",
      "montante",
      "espadon",
      "nodachi",
      "odachi",
      "zanbato",
      "greatsword",
      "longsword",
      "bastardsword",
      "buster",
      "dadao",
      "zhanmadao",
      "changdao",
      "miaodao",
      "podao",
      "greatblade",
      "bigsword",
      "doppelhander"
   );
   public static final List<String> GREAT_SIZE = List.of(
      "great",
      "greater",
      "grand",
      "giant",
      "huge",
      "colossal",
      "massive",
      "titan",
      "titanic",
      "big",
      "long",
      "two",
      "twohanded",
      "twohand",
      "handed",
      "bastard",
      "heavy"
   );
   public static final List<String> TAGS_THRUST = List.of(
      "c:tools/daggers",
      "c:tools/dagger",
      "c:daggers",
      "c:tools/knife",
      "c:tools/knives",
      "c:knives",
      "c:tools/rapier",
      "c:tools/rapiers",
      "forge:tools/daggers",
      "forge:tools/knives"
   );
   public static final List<String> TAGS_GREAT = List.of(
      "c:tools/greatsword", "c:tools/greatswords", "c:greatswords", "c:tools/two_handed", "c:tools/two_handed_weapons", "forge:tools/greatswords"
   );
   public static final double HAND_SCALE = 0.85;
   public static final double SWORD_FILL = 0.9;
   public static final List<String> HEAVY = List.of("greataxe", "greathammer", "greatclub", "greatmace", "maul", "sledgehammer", "tetsubo", "kanabo");
   public static final List<String> TAGS_HEAVY = List.of(
      "c:tools/greataxe",
      "c:tools/greataxes",
      "c:greataxes",
      "c:tools/maul",
      "c:tools/mauls",
      "c:mauls",
      "c:tools/two_handed",
      "c:tools/two_handed_weapons",
      "forge:tools/greataxes"
   );
   public static final List<String> GRIP_LISTS = List.of("gripPlain", "gripThrust", "gripGreat");

   private WeaponWords() {
   }

   public static List<String> tagsMelee() {
      List<String> all = new ArrayList<>(TAGS_AXE);
      all.addAll(TAGS_BLUNT);
      all.addAll(TAGS_BLADE);
      all.addAll(TAGS_MELEE);
      return List.copyOf(all);
   }

   public static List<String> tagsLong() {
      List<String> all = new ArrayList<>(TAGS_SPEAR);
      all.addAll(TAGS_TRIDENT);
      return List.copyOf(all);
   }

   public static WeaponWords.Shape of(String id) {
      if (id != null && !id.isEmpty()) {
         String name = id.substring(id.indexOf(58) + 1).toLowerCase(Locale.ROOT);
         String[] words = name.split("[_/.\\-]+");

         for (String word : words) {
            if (PARTS.contains(word)) {
               return WeaponWords.Shape.NONE;
            }
         }

         for (String wordx : words) {
            if (matches(wordx, SPEAR) || poleHead(wordx)) {
               return WeaponWords.Shape.SPEAR;
            }
         }

         boolean pole = List.of(words).contains("pole");

         for (String wordxx : words) {
            if (matches(wordxx, AXE) || wordxx.length() > 5 && wordxx.endsWith("axe")) {
               return pole ? WeaponWords.Shape.SPEAR : WeaponWords.Shape.AXE;
            }
         }

         for (String wordxxx : words) {
            if (matches(wordxxx, BLUNT)) {
               return pole ? WeaponWords.Shape.SPEAR : WeaponWords.Shape.BLUNT;
            }
         }

         boolean plainBlade = false;

         for (String wordxxxx : words) {
            if (wordxxxx.equals("blade")) {
               plainBlade = true;
            } else if (matches(wordxxxx, BLADE)
               || matches(wordxxxx, BLADE_THRUST)
               || matches(wordxxxx, BLADE_GREAT)
               || wordxxxx.endsWith("blade") && wordxxxx.length() > 5 && !BLADE_PART.contains(wordxxxx.substring(0, wordxxxx.length() - 5))) {
               return pole ? WeaponWords.Shape.SPEAR : WeaponWords.Shape.BLADE;
            }
         }

         if (plainBlade) {
            for (String wordxxxxx : words) {
               if (BLADE_PART.contains(wordxxxxx)) {
                  return WeaponWords.Shape.NONE;
               }
            }

            return pole ? WeaponWords.Shape.SPEAR : WeaponWords.Shape.BLADE;
         } else {
            return WeaponWords.Shape.NONE;
         }
      } else {
         return WeaponWords.Shape.NONE;
      }
   }

   public static WeaponWords.Tool tool(String id) {
      WeaponWords.Shape shape = of(id);
      if (id != null && !id.isEmpty() && shape != WeaponWords.Shape.SPEAR && shape != WeaponWords.Shape.BLUNT && shape != WeaponWords.Shape.BLADE) {
         String name = id.substring(id.indexOf(58) + 1).toLowerCase(Locale.ROOT);
         String[] words = name.split("[_/.\\-]+");

         for (String word : words) {
            if (PARTS.contains(word)) {
               return WeaponWords.Tool.NONE;
            }
         }

         for (String wordx : words) {
            if (toolWord(wordx, TOOL_PICKAXE)) {
               return WeaponWords.Tool.PICKAXE;
            }
         }

         if (shape == WeaponWords.Shape.AXE) {
            return WeaponWords.Tool.NONE;
         } else {
            for (String wordxx : words) {
               if (toolWord(wordxx, TOOL_SHOVEL)) {
                  return WeaponWords.Tool.SHOVEL;
               }
            }

            for (String wordxxx : words) {
               if (toolWord(wordxxx, TOOL_HOE)) {
                  return WeaponWords.Tool.HOE;
               }
            }

            return WeaponWords.Tool.NONE;
         }
      } else {
         return WeaponWords.Tool.NONE;
      }
   }

   private static boolean toolWord(String word, List<String> list) {
      for (String w : list) {
         if (word.equals(w) || w.length() >= 6 && word.length() > w.length() && word.endsWith(w)) {
            return true;
         }
      }

      return false;
   }

   private static boolean poleHead(String word) {
      for (String w : SPEAR) {
         String head = w.length() >= 5 && word.startsWith(w) ? word.substring(w.length()) : "";
         if (!head.isEmpty() && (AXE.contains(head) || BLUNT.contains(head) || BLADE.contains(head))) {
            return true;
         }
      }

      return false;
   }

   private static boolean matches(String word, List<String> list) {
      for (String w : list) {
         if (word.equals(w) || w.length() >= 4 && word.length() > w.length() && word.endsWith(w)) {
            return true;
         }
      }

      for (String wx : list) {
         if (wx.length() < 4 && word.endsWith(wx) && word.length() > wx.length()) {
            String head = word.substring(0, word.length() - wx.length());
            if (JOINERS.contains(head)) {
               return true;
            }
         }
      }

      return false;
   }

   public static WeaponWords.Build build(String id) {
      if (of(id) != WeaponWords.Shape.BLADE) {
         return WeaponWords.Build.PLAIN;
      } else {
         String name = id.substring(id.indexOf(58) + 1).toLowerCase(Locale.ROOT);
         String[] words = name.split("[_/.\\-]+");

         for (String word : words) {
            if (matches(word, BLADE_GREAT)) {
               return WeaponWords.Build.GREAT;
            }
         }

         for (String wordx : words) {
            if (matches(wordx, BLADE_THRUST)) {
               return WeaponWords.Build.THRUST;
            }
         }

         for (int i = 0; i < words.length; i++) {
            String wordxx = words[i];
            if (GREAT_SIZE.contains(wordxx) && i < words.length - 1) {
               return WeaponWords.Build.GREAT;
            }

            for (String size : GREAT_SIZE) {
               if (size.length() >= 3 && wordxx.startsWith(size) && wordxx.length() > size.length() + 3) {
                  String rest = wordxx.substring(size.length());
                  if (rest.equals("sword") || rest.equals("blade") || matches(rest, BLADE)) {
                     return WeaponWords.Build.GREAT;
                  }
               }
            }
         }

         return WeaponWords.Build.PLAIN;
      }
   }

   public static WeaponWords.Build buildFromStats(double attacksPerSecond, double damage, double reach) {
      if (!(attacksPerSecond <= 0.0) && !(damage <= 0.0)) {
         if ((!(attacksPerSecond < 1.2) || !(damage >= 8.0)) && (!(reach >= 3.5) || !(attacksPerSecond < 1.4))) {
            return attacksPerSecond >= 2.0 && damage <= 5.0 ? WeaponWords.Build.THRUST : WeaponWords.Build.PLAIN;
         } else {
            return WeaponWords.Build.GREAT;
         }
      } else {
         return WeaponWords.Build.PLAIN;
      }
   }

   public static double relativeLength(double extent, double handScale, double fill) {
      if (extent <= 0.0 && handScale <= 0.0 && fill <= 0.0) {
         return 0.0;
      } else {
         double e = extent > 0.0 ? extent / 16.0 : 1.0;
         double s = handScale > 0.0 ? handScale / 0.85 : 1.0;
         double f = fill > 0.0 && extent <= 16.5 ? fill / 0.9 : 1.0;
         return e * s * f;
      }
   }

   public static WeaponWords.Build buildFromLength(double relative) {
      if (relative <= 0.0) {
         return null;
      } else {
         return relative >= 1.35 ? WeaponWords.Build.GREAT : (relative <= 0.72 ? WeaponWords.Build.THRUST : WeaponWords.Build.PLAIN);
      }
   }

   public static boolean heavy(String id) {
      WeaponWords.Shape shape = of(id);
      if (shape != WeaponWords.Shape.AXE && shape != WeaponWords.Shape.BLUNT) {
         return false;
      } else {
         String[] words = id.substring(id.indexOf(58) + 1).toLowerCase(Locale.ROOT).split("[_/.\\-]+");
         int i = 0;

         label51:
         while (i < words.length) {
            if (!matches(words[i], HEAVY) && (i >= words.length - 1 || !GREAT_SIZE.contains(words[i]))) {
               Iterator var4 = GREAT_SIZE.iterator();

               while (true) {
                  if (var4.hasNext()) {
                     String size = (String)var4.next();
                     String rest = words[i].startsWith(size) ? words[i].substring(size.length()) : "";
                     if (rest.isEmpty() || !AXE.contains(rest) && !BLUNT.contains(rest)) {
                        continue;
                     }

                     return true;
                  }

                  i++;
                  continue label51;
               }
            }

            return true;
         }

         return false;
      }
   }

   public static boolean heavyFromStats(double attacksPerSecond, double damage) {
      return attacksPerSecond > 0.0 && damage > 0.0 && attacksPerSecond < 0.95 && damage >= 10.0;
   }

   public static WeaponWords.Hold hold(String id, List<List<String>> sets, double[] measured) {
      WeaponWords.Build[] builds = WeaponWords.Build.values();

      for (int i = 0; sets != null && i < sets.size() && i < builds.length; i++) {
         List<String> set = sets.get(i);
         if (set != null && set.contains(id)) {
            return new WeaponWords.Hold(builds[i], WeaponWords.How.SET, "");
         }
      }

      if (measured != null && measured.length > 0 && measured[0] >= 0.0 && measured[0] < builds.length) {
         return new WeaponWords.Hold(builds[(int)measured[0]], WeaponWords.How.TAG, "");
      } else {
         WeaponWords.Build words = build(id);
         if (words != WeaponWords.Build.PLAIN) {
            return new WeaponWords.Hold(words, WeaponWords.How.WORD, gripWord(id, words));
         } else {
            if (measured != null && measured.length > 1) {
               WeaponWords.Build drawn = buildFromLength(measured[1]);
               if (drawn != null && drawn != WeaponWords.Build.PLAIN) {
                  return new WeaponWords.Hold(drawn, WeaponWords.How.MODEL, String.format(Locale.ROOT, "%.1f", measured[1]));
               }
            }

            if (measured != null && measured.length > 4) {
               WeaponWords.Build stats = buildFromStats(measured[2], measured[3], measured[4]);
               if (stats != WeaponWords.Build.PLAIN) {
                  return new WeaponWords.Hold(stats, WeaponWords.How.STATS, String.format(Locale.ROOT, "%.1f %.0f", measured[2], measured[3]));
               }
            }

            return new WeaponWords.Hold(WeaponWords.Build.PLAIN, WeaponWords.How.NONE, "");
         }
      }
   }

   public static int tagGrip(boolean inGreat, boolean inThrust) {
      return inGreat ? WeaponWords.Build.GREAT.ordinal() : (inThrust ? WeaponWords.Build.THRUST.ordinal() : -1);
   }

   public static List<List<String>> setGrip(List<List<String>> sets, String id, WeaponWords.Build build, int max) {
      List<List<String>> out = new ArrayList<>();

      for (int i = 0; i < GRIP_LISTS.size(); i++) {
         List<String> next = new ArrayList<>(sets != null && i < sets.size() && sets.get(i) != null ? sets.get(i) : List.of());
         next.remove(id);
         if (build != null && build.ordinal() == i && next.size() < max) {
            next.add(id);
         }

         out.add(List.copyOf(next));
      }

      return out;
   }

   public static String gripWord(String id, WeaponWords.Build build) {
      String name = id.substring(id.indexOf(58) + 1).toLowerCase(Locale.ROOT);
      List<String> list = build == WeaponWords.Build.GREAT ? BLADE_GREAT : BLADE_THRUST;

      for (String part : name.split("[_/.\\-]+")) {
         for (String w : list) {
            if (part.equals(w) || part.endsWith(w) && w.length() >= 4) {
               return w;
            }
         }
      }

      return name;
   }

   public static enum Build {
      PLAIN,
      THRUST,
      GREAT;
   }

   public record Hold(WeaponWords.Build build, WeaponWords.How how, String detail) {
   }

   public static enum How {
      SET,
      TAG,
      WORD,
      MODEL,
      STATS,
      NONE;
   }

   public static enum Shape {
      NONE,
      SPEAR,
      AXE,
      BLUNT,
      BLADE;

      public boolean weapon() {
         return this != NONE;
      }

      public boolean isLong() {
         return this == SPEAR;
      }
   }

   public static enum Tool {
      NONE,
      PICKAXE,
      SHOVEL,
      HOE;
   }
}
