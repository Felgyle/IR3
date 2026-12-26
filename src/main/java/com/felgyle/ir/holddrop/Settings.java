package com.felgyle.ir.holddrop;

import java.nio.file.Path;
import java.util.Properties;

public final class Settings {
	public boolean enabled = true;
	public int meter = 1;
	public boolean rightClick = true;
	public boolean rightClickWeapons = false;
	public static final int HANDS_AUTO = 0;
	public static final int HANDS_OWN = 1;
	public static final int HANDS_OTHERS = 2;
	public int hands = 0;
	public int spear = 0;
	public boolean askRules = true;
	public boolean animation = true;
	public int fpHands = 0;
	public boolean tridentUse = false;
	private final Path file;

	public Settings(final Path folder) {
		this.file = folder.resolve("hold_drop_to_throw_kkp.properties");
		this.load();
	}

	public boolean ownHands() {
		return true;
	}

	public boolean ownSpear() {
		return true;
	}

	public void load() {
		Properties p = Rules.read(this.file);
		this.enabled = Rules.flag(p, "enabled", Owner.flag("enabled", true));
		String old = p.getProperty("meter", "1").trim();
		this.meter = old.equals("false") ? 0 : (old.equals("true") ? 1 : Rules.number(p, "meter", Owner.number("meter", 1), 0, 2));
		this.rightClick = Rules.flag(p, "rightClick", Owner.flag("rightClick", true));
		this.rightClickWeapons = Rules.flag(p, "rightClickWeapons", Owner.flag("rightClickWeapons", false));
		this.askRules = Rules.flag(p, "askRules", Owner.flag("askRules", true));
		this.animation = Rules.flag(p, "animation", Owner.flag("animation", true));
		this.fpHands = Rules.number(p, "fpHands", Owner.number("fpHands", 0), 0, 2);
		this.tridentUse = Rules.flag(p, "tridentUse", Owner.flag("tridentUse", false));
		this.hands = kept(p, "hands", 0);
		this.spear = kept(p, "spear", 0);
	}

	private static int kept(final Properties p, final String key, final int def) {
		try {
			return Math.max(0, Math.min(2, Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim())));
		} catch (NumberFormatException ignored) {
			return def;
		}
	}

	public void save() {
		Properties p = new Properties();
		p.setProperty("enabled", String.valueOf(this.enabled));
		p.setProperty("meter", String.valueOf(this.meter));
		p.setProperty("rightClick", String.valueOf(this.rightClick));
		p.setProperty("rightClickWeapons", String.valueOf(this.rightClickWeapons));
		p.setProperty("askRules", String.valueOf(this.askRules));
		p.setProperty("animation", String.valueOf(this.animation));
		p.setProperty("fpHands", String.valueOf(this.fpHands));
		p.setProperty("tridentUse", String.valueOf(this.tridentUse));
		p.setProperty("hands", String.valueOf(this.hands));
		p.setProperty("spear", String.valueOf(this.spear));
		Rules.write(this.file, p, "Hold Drop to Throw KKP: your own choices");
	}
}
