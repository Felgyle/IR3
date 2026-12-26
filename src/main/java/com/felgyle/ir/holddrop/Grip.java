package com.felgyle.ir.holddrop;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

public final class Grip {
	public static final List<String> LISTS = WeaponWords.GRIP_LISTS;
	public static volatile Function<String, double[]> measured;
	private static final Map<String, Kept> SPIN = new ConcurrentHashMap<>();

	private Grip() {
	}

	public static Result of(final String id, final Function<String, List<String>> lists) {
		Function<String, double[]> source = measured;
		WeaponWords.Hold hold = WeaponWords.hold(id, LISTS.stream().map(lists).toList(), source == null ? null : source.apply(id));
		return new Result(hold.build(), How.valueOf(hold.how().name()), hold.detail());
	}

	public static Result rules(final String id, final Function<String, List<String>> lists) {
		Function<String, double[]> source = measured;
		double[] seen = source == null ? null : source.apply(id);
		double[] noModel = seen == null ? null : seen.clone();
		if (noModel != null && noModel.length > 1) {
			noModel[1] = 0.0;
		}
		WeaponWords.Hold hold = WeaponWords.hold(id, LISTS.stream().map(lists).toList(), noModel);
		return new Result(hold.build(), How.valueOf(hold.how().name()), hold.detail());
	}

	public static boolean applies(final String kindKey) {
		return "blade".equals(kindKey);
	}

	public static float spinOf(final WeaponWords.Build build) {
		return switch (build) {
			case THRUST -> 0.0F;
			case GREAT -> 24.0F;
			default -> 45.0F;
		};
	}

	public static float spin(final String id, final Supplier<String> kindKey, final BooleanSupplier heavy) {
		long now = System.currentTimeMillis();
		Kept kept = SPIN.get(id);
		if (kept != null && now - kept.at() < 1000L) {
			return kept.turn();
		}
		String kind = kindKey.get();
		float turn = applies(kind)
			? spinOf(of(id, View::list).build())
			: (("axe".equals(kind) || "blunt".equals(kind)) && heavy.getAsBoolean() ? spinOf(WeaponWords.Build.GREAT) : 45.0F);
		if (SPIN.size() > 256) {
			SPIN.clear();
		}
		SPIN.put(id, new Kept(turn, now));
		return turn;
	}

	static Map<String, List<String>> set(final Map<String, List<String>> lists, final String id, final WeaponWords.Build build) {
		List<List<String>> sets = LISTS.stream().map(key -> lists.getOrDefault(key, List.of())).toList();
		List<List<String>> next = WeaponWords.setGrip(sets, id, build, 512);
		Map<String, List<String>> out = new HashMap<>(lists);
		for (int i = 0; i < LISTS.size(); i++) {
			out.put(LISTS.get(i), next.get(i));
		}
		return out;
	}

	public enum How {
		SET,
		TAG,
		WORD,
		MODEL,
		STATS,
		NONE
	}

	private record Kept(float turn, long at) {
	}

	public record Result(WeaponWords.Build build, How how, String detail) {
	}
}
