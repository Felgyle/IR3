package com.felgyle.ir.holddrop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public final class Heavy {
	public static final List<String> LISTS = List.of("heavyWeapons", "notHeavyWeapons");
	public static volatile Function<String, double[]> facts;

	private Heavy() {
	}

	public static Result of(final String id, final String kindKey, final Function<String, List<String>> lists, final double[] facts) {
		boolean weapon = "blade".equals(kindKey) || "axe".equals(kindKey) || "blunt".equals(kindKey);
		if (!weapon) {
			return new Result(false, How.NONE, "");
		}
		if (lists.apply("notHeavyWeapons").contains(id)) {
			return new Result(false, How.SET, "");
		}
		if (lists.apply("heavyWeapons").contains(id)) {
			return new Result(true, How.SET, "");
		}
		double[] f = facts != null && facts.length >= 4 ? facts : new double[]{-1.0, 0.0, 0.0, 0.0};
		if ("blade".equals(kindKey)) {
			WeaponWords.Hold hold = WeaponWords.hold(id, Grip.LISTS.stream().map(lists).toList(), new double[]{f[0], 0.0, f[2], f[3], 0.0});
			return hold.build() == WeaponWords.Build.GREAT
				? new Result(true, How.GRIP, hold.detail())
				: new Result(false, How.NONE, "");
		}
		if (f[1] > 0.0) {
			return new Result(true, How.TAG, "");
		}
		if (WeaponWords.heavy(id)) {
			return new Result(true, How.WORD, id.substring(id.indexOf(':') + 1));
		}
		return WeaponWords.heavyFromStats(f[2], f[3])
			? new Result(true, How.STATS, String.format(Locale.ROOT, "%.1f %.0f", f[2], f[3]))
			: new Result(false, How.NONE, "");
	}

	static Map<String, List<String>> set(final Map<String, List<String>> lists, final String id, final int choice) {
		Map<String, List<String>> out = new HashMap<>(lists);
		for (int i = 0; i < LISTS.size(); i++) {
			List<String> next = new ArrayList<>(lists.getOrDefault(LISTS.get(i), List.of()));
			next.remove(id);
			if (choice == i + 1 && next.size() < 512) {
				next.add(id);
			}
			out.put(LISTS.get(i), List.copyOf(next));
		}
		return out;
	}

	public enum How {
		SET,
		GRIP,
		TAG,
		WORD,
		STATS,
		NONE
	}

	public record Result(boolean heavy, How how, String detail) {
	}
}
