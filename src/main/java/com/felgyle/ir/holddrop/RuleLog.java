package com.felgyle.ir.holddrop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

public final class RuleLog {
   public static final String FOLDER = "kkp-history";
   public static final int KEEP_DEFAULT = 90;
   public static final int KEEP_MIN = 7;
   public static final int KEEP_MAX = 3650;
   static final long QUIET = 60000L;
   static final int MAX_BYTES = 262144;
   private static final int LIST_LINES = 40;
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd EEE", Locale.ENGLISH);
   private static final String DOT = " · ";
   private static final Map<String, String> IDS = new ConcurrentHashMap<>();
   private static final Set<RuleLog> OPEN = ConcurrentHashMap.newKeySet();
   private final Path folder;
   private final Path file;
   private final Path lastFile;
   private final String title;
   private boolean on = true;
   private final Map<String, RuleLog.Stamp> stamps = new LinkedHashMap<>();
   private final Map<String, RuleLog.Waiting> waiting = new LinkedHashMap<>();
   private long nextLook;
   private LocalDate pruned;

   public RuleLog(Path rules, String mod, String title) {
      this.folder = rules.toAbsolutePath().getParent().resolve("kkp-history");
      this.file = this.folder.resolve(mod + ".log");
      this.lastFile = this.folder.resolve(mod + ".last");
      this.title = title;
   }

   public synchronized RuleLog off() {
      this.on = false;
      return this;
   }

   public static void know(String name, String uuid) {
      if (name != null && uuid != null) {
         String plain = uuid.replace("-", "");
         IDS.put(name, plain.substring(0, Math.min(8, plain.length())));
      }
   }

   public static String clean(String text) {
      String out = text == null ? "" : text.replaceAll("[\\x00-\\x1f\"\\\\#|]", " ").replaceAll("\\s+", " ").trim();
      return out.length() > 48 ? out.substring(0, 48).trim() : out;
   }

   public synchronized void note(String rule, String before, String after, String who, String how, long now) {
      if (before != null && after != null && !before.equals(after)) {
         if (before.startsWith("[") && after.startsWith("[")) {
            this.noteList(rule, before, after, who, how, now);
         } else {
            this.one(rule, rule, before, after, who, how, now);
         }
      }
   }

   private void noteList(String rule, String before, String after, String who, String how, long now) {
      Set<String> was = items(before);
      Set<String> is = items(after);
      Set<String> all = new LinkedHashSet<>(was);
      all.addAll(is);
      List<String> moved = new ArrayList<>();

      for (String id : all) {
         if (was.contains(id) != is.contains(id)) {
            moved.add(id);
         }
      }

      if (moved.size() > 40) {
         this.one(rule, rule, was.size() + " ids", is.size() + " ids (" + moved.size() + " changed)", who, how, now);
      } else {
         for (String idx : moved) {
            this.one(rule + "[" + idx + "]", rule, was.contains(idx) ? "in" : "out", is.contains(idx) ? "in" : "out", who, how, now);
         }
      }
   }

   private static Set<String> items(String list) {
      Set<String> out = new LinkedHashSet<>();

      for (String item : list.replaceAll("^\\[|\\]$", "").split(",")) {
         if (!item.isBlank()) {
            out.add(item.trim());
         }
      }

      return out;
   }

   private void one(String name, String rule, String before, String after, String whoNow, String howNow, long now) {
      String who = clean(whoNow);
      String how = clean(howNow);
      RuleLog.Waiting w = this.waiting.get(name);
      if (w != null && (!w.who.equals(who) || !w.how.equals(how) || now - w.last > 60000L)) {
         this.flush();
         w = null;
      }

      if (w == null) {
         w = new RuleLog.Waiting();
         w.who = who;
         w.how = how;
         w.before = before;
         w.first = now;
         w.was = this.stamps.get(rule);
         this.waiting.put(name, w);
         OPEN.add(this);
      }

      w.after = after;
      w.last = now;
      w.count++;
      if (w.after.equals(w.before)) {
         this.waiting.remove(name);
         if (w.was == null) {
            this.stamps.remove(rule);
         } else {
            this.stamps.put(rule, w.was);
         }
      } else {
         this.stamps.put(rule, new RuleLog.Stamp(who, how, now));
      }
   }

   public synchronized void fileChanged(Map<String, String> before, Map<String, String> after, long when) {
      for (Entry<String, String> rule : after.entrySet()) {
         String was = before.get(rule.getKey());
         if (was != null && !was.equals(rule.getValue())) {
            this.note(rule.getKey(), was, rule.getValue(), "", "file", when);
         }
      }
   }

   public synchronized Map<String, String> last() {
      Map<String, String> out = new LinkedHashMap<>();
      if (this.on && Files.isRegularFile(this.lastFile)) {
         try {
            for (String line : Files.readAllLines(this.lastFile, StandardCharsets.UTF_8)) {
               int eq = line.indexOf(61);
               if (eq > 1 && line.startsWith("@")) {
                  String rule = line.substring(1, eq);
                  RuleLog.Stamp known = this.stamps.get(rule);
                  RuleLog.Stamp kept = parse(line.substring(eq + 1));
                  if (kept != null && (known == null || kept.at() > known.at())) {
                     this.stamps.put(rule, kept);
                  }
               } else if (eq > 0 && !line.startsWith("#")) {
                  out.put(line.substring(0, eq), line.substring(eq + 1));
               }
            }
         } catch (RuntimeException | IOException var8) {
            out.clear();
         }

         return out;
      } else {
         return out;
      }
   }

   public synchronized void remember(Map<String, String> rules) {
      if (this.on) {
         StringBuilder out = new StringBuilder(
            "# " + this.title + ": the rules as they were last seen, to find what was changed in the file by hand. Not a settings file.\n"
         );
         rules.forEach((key, value) -> out.append(key).append('=').append(value).append('\n'));
         this.stampTexts().forEach((key, value) -> out.append('@').append(key).append('=').append(value).append('\n'));
         this.write(this.lastFile, out.toString());
      }
   }

   public synchronized void readStamp(String rule, String text) {
      RuleLog.Stamp read = parse(text);
      if (read != null) {
         this.stamps.put(rule, read);
      }
   }

   private static RuleLog.Stamp parse(String text) {
      String[] parts = text == null ? new String[0] : text.split(" · ");
      if (parts.length < 2) {
         return null;
      } else {
         long at = time(parts[parts.length - 1].trim());
         if (at <= 0L) {
            return null;
         } else {
            String who = parts.length == 2 ? "" : parts[0].trim();
            StringBuilder how = new StringBuilder(parts.length == 2 ? parts[0] : parts[1]);

            for (int i = 2; i < parts.length - 1; i++) {
               how.append(" · ").append(parts[i]);
            }

            return new RuleLog.Stamp(clean(who), clean(how.toString()), at);
         }
      }
   }

   public synchronized void clearStamps() {
      this.stamps.clear();
   }

   public synchronized Map<String, String> stampTexts() {
      Map<String, String> out = new LinkedHashMap<>();
      this.stamps
         .forEach(
            (rule, s) -> out.put(rule, (s.who().isEmpty() ? "" : s.who() + " · ") + (s.how().isEmpty() ? "F6" : s.how()) + " · " + STAMP.format(local(s.at())))
         );
      return out;
   }

   public synchronized Map<String, String> stampsNow(long now) {
      Map<String, String> out = new LinkedHashMap<>();
      this.stamps.forEach((rule, s) -> out.put(rule, s.who() + "\t" + s.how() + "\t" + Math.max(0L, (now - s.at()) / 1000L)));
      return out;
   }

   public synchronized void putStamp(String rule, String who, String how, long at) {
      this.stamps.put(rule, new RuleLog.Stamp(clean(who), clean(how), at));
   }

   private static LocalDateTime local(long at) {
      return LocalDateTime.ofInstant(Instant.ofEpochMilli(at), ZoneId.systemDefault());
   }

   private static long time(String text) {
      try {
         return LocalDateTime.parse(text, STAMP).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
      } catch (RuntimeException var2) {
         return 0L;
      }
   }

   public synchronized void tick(long now) {
      if (now >= this.nextLook) {
         this.nextLook = now + 1000L;
         if (!this.waiting.isEmpty() && this.waiting.values().stream().allMatch(w -> now - w.last >= 60000L)) {
            this.flush();
         }

         LocalDate today = local(now).toLocalDate();
         if (this.on && !today.equals(this.pruned)) {
            this.pruned = today;
            this.prune(today);
         }
      }
   }

   public static void closeAll() {
      for (RuleLog log : List.copyOf(OPEN)) {
         log.flush();
      }
   }

   public synchronized void flush() {
      OPEN.remove(this);
      if (!this.waiting.isEmpty()) {
         Map<String, RuleLog.Waiting> list = new LinkedHashMap<>(this.waiting);
         this.waiting.clear();
         if (this.on) {
            try {
               Files.createDirectories(this.folder);
               String now = Files.isRegularFile(this.file) ? Files.readString(this.file, StandardCharsets.UTF_8) : "";
               String day = "";

               for (String line : now.split("\n")) {
                  if (line.startsWith("== ")) {
                     day = line.trim();
                  }
               }

               StringBuilder add = new StringBuilder();
               if (now.isBlank()) {
                  add.append(this.head());
               } else if (!now.endsWith("\n")) {
                  add.append('\n');
               }

               for (Entry<String, RuleLog.Waiting> w : list.entrySet()) {
                  String its = dayLine(w.getValue());
                  if (!its.equals(day)) {
                     day = its;
                     add.append(its).append('\n');
                  }

                  add.append(line(w.getKey(), w.getValue())).append('\n');
               }

               Files.writeString(this.file, add.toString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
               if (Files.size(this.file) > 262144L) {
                  this.prune(LocalDate.now());
               }
            } catch (RuntimeException | IOException var8) {
               System.out.println("[" + this.title + "] cannot write " + this.file + ": " + var8.getMessage());
            }
         }
      }
   }

   private String head() {
      return "# "
         + this.title
         + ": rule changes on this world, oldest first. Times are this server's.\n# time  who  how  rule  before -> after  (changes joined)  #player\n# Days older than keep_days in settings.txt beside this file are removed whole.\n\n";
   }

   private static String dayLine(RuleLog.Waiting w) {
      return "== " + DAY.format(local(w.last)) + " ==";
   }

   private static String line(String name, RuleLog.Waiting w) {
      long minutes = Math.round((w.last - w.first) / 60000.0);
      String id = w.who.isEmpty() ? null : IDS.get(w.who);
      return TIME.format(local(w.last))
         + "  "
         + (w.who.isEmpty() ? "-" : w.who)
         + "  "
         + (w.how.isEmpty() ? "F6" : w.how)
         + "  "
         + name
         + "  "
         + w.before
         + " -> "
         + w.after
         + (w.count > 1 ? "  (" + w.count + " changes, " + Math.max(1L, minutes) + " min)" : "")
         + (id == null ? "" : "  #" + id);
   }

   private static Map<String, List<String>> days(String text) {
      Map<String, List<String>> out = new LinkedHashMap<>();
      List<String> into = null;

      for (String line : text.split("\r?\n")) {
         if (line.startsWith("== ")) {
            into = out.computeIfAbsent(line.trim(), day -> new ArrayList<>());
         } else if (into != null && !line.isBlank() && !line.startsWith("#")) {
            into.add(line);
         }
      }

      return out;
   }

   private static LocalDate date(String day) {
      try {
         return LocalDate.parse(day.substring(3, 13));
      } catch (RuntimeException var2) {
         return null;
      }
   }

   private void prune(LocalDate today) {
      if (this.on && Files.isRegularFile(this.file)) {
         try {
            Map<String, List<String>> days = days(Files.readString(this.file, StandardCharsets.UTF_8));
            int keep = this.keepDays();
            String cut = null;

            for (String day : List.copyOf(days.keySet())) {
               LocalDate date = date(day);
               if (keep > 0 && date != null && date.isBefore(today.minusDays(keep))) {
                  days.remove(day);
                  cut = day;
               }
            }

            String out = this.whole(days, cut);

            while (out.getBytes(StandardCharsets.UTF_8).length > 262144 && !days.isEmpty()) {
               String oldest = days.keySet().iterator().next();
               if (days.size() == 1) {
                  List<String> lines = days.get(oldest);
                  if (lines.size() < 2) {
                     break;
                  }

                  days.put(oldest, new ArrayList<>(lines.subList(lines.size() / 2, lines.size())));
               } else {
                  days.remove(oldest);
               }

               cut = oldest;
               out = this.whole(days, oldest);
            }

            if (cut != null) {
               this.write(this.file, out);
            }
         } catch (RuntimeException | IOException var8) {
            System.out.println("[" + this.title + "] cannot shorten " + this.file + ": " + var8.getMessage());
         }
      }
   }

   private String whole(Map<String, List<String>> days, String cut) {
      StringBuilder out = new StringBuilder(this.head());
      if (cut != null && cut.length() >= 13) {
         out.insert(out.length() - 1, "# Removed up to " + cut.substring(3, 13) + ".\n");
      }

      days.forEach((day, lines) -> {
         out.append(day).append('\n');
         lines.forEach(line -> out.append(line).append('\n'));
      });
      return out.toString();
   }

   public synchronized String history(String before, int days, int room) {
      Map<String, List<String>> all = new LinkedHashMap<>();

      try {
         if (Files.isRegularFile(this.file)) {
            all = days(Files.readString(this.file, StandardCharsets.UTF_8));
         }
      } catch (RuntimeException | IOException var16) {
         all.clear();
      }

      for (Entry<String, RuleLog.Waiting> w : this.waiting.entrySet()) {
         all.computeIfAbsent(dayLine(w.getValue()), day -> new ArrayList<>()).add(line(w.getKey(), w.getValue()));
      }

      LocalDate end = before != null && !before.isEmpty() ? date("== " + before) : null;
      List<String> names = new ArrayList<>(all.keySet());
      List<String> out = new ArrayList<>();
      int used = 0;
      boolean more = false;

      for (int i = names.size() - 1; i >= 0; i--) {
         LocalDate date = date(names.get(i));
         if (date != null && (end == null || date.isBefore(end))) {
            List<String> lines = all.get(names.get(i));
            int from = 0;
            int size = names.get(i).length() + 1;
            int k = lines.size() - 1;

            while (true) {
               if (k >= 0) {
                  size += lines.get(k).length() + 1;
                  if (size <= room) {
                     k--;
                     continue;
                  }

                  from = k + 1;
               }

               if (out.size() >= days || !out.isEmpty() && used + size > room) {
                  more = true;
                  return "more=" + more + ";keep=" + this.keepDays() + "\n" + String.join("", out);
               }

               String block = names.get(i) + "\n" + String.join("\n", lines.subList(from, lines.size())) + "\n";
               out.add(0, block);
               used += block.length();
               break;
            }
         }
      }

      return "more=" + more + ";keep=" + this.keepDays() + "\n" + String.join("", out);
   }

   public String answer(String what, int room) {
      String before = what == null ? "" : what;
      if (before.startsWith("keep:")) {
         try {
            this.keepDays(Integer.parseInt(before.substring(5).trim()));
         } catch (NumberFormatException var5) {
         }

         before = "";
      }

      return this.history(before, 7, room);
   }

   public String stampsText() {
      StringBuilder out = new StringBuilder();
      this.stampsNow(System.currentTimeMillis()).forEach((rule, text) -> out.append(rule).append('\t').append(text).append('\n'));
      return out.toString();
   }

   public static Map<String, String> lines(String text) {
      Map<String, String> out = new LinkedHashMap<>();

      for (String line : text.split("\n")) {
         int eq = line.indexOf(61);
         if (eq > 0) {
            out.put(line.substring(0, eq), line.substring(eq + 1).trim());
         }
      }

      return out;
   }

   private Path settings() {
      return this.folder.resolve("settings.txt");
   }

   public synchronized int keepDays() {
      try {
         if (Files.isRegularFile(this.settings())) {
            for (String line : Files.readAllLines(this.settings(), StandardCharsets.UTF_8)) {
               String text = line.replaceAll("#.*", "").trim();
               if (text.startsWith("keep_days") && text.contains("=")) {
                  return keepInRange(Integer.parseInt(text.substring(text.indexOf(61) + 1).trim()));
               }
            }
         }

         return 90;
      } catch (RuntimeException | IOException var4) {
         return 90;
      }
   }

   private static int keepInRange(int days) {
      return days <= 0 ? 0 : Math.max(7, Math.min(3650, days));
   }

   public synchronized void keepDays(int days) {
      if (this.on) {
         this.write(
            this.settings(),
            "# Every KKP mod on this world: how many days of rule changes are kept in this folder.\n# Range: 7 to 3650, or 0 to keep every day. Default: 90.\nkeep_days = "
               + keepInRange(days)
               + "\n"
         );
         this.pruned = null;
      }
   }

   public synchronized void keepText(String text) {
      this.write(this.file, this.whole(days(text), null));
   }

   private void write(Path to, String text) {
      try {
         Files.createDirectories(this.folder);
         if (Files.isRegularFile(to) && text.equals(Files.readString(to, StandardCharsets.UTF_8))) {
            return;
         }

         Path part = to.resolveSibling(to.getFileName() + ".part");
         Files.writeString(part, text, StandardCharsets.UTF_8);
         Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
      } catch (RuntimeException | IOException var4) {
         System.out.println("[" + this.title + "] cannot write " + to + ": " + var4.getMessage());
      }
   }

   public record Stamp(String who, String how, long at) {
   }

   private static final class Waiting {
      String who;
      String how;
      String before;
      String after;
      long first;
      long last;
      int count;
      RuleLog.Stamp was;
   }
}
