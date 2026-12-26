package com.felgyle.ir.holddrop;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public final class View {
	public static volatile boolean charging;
	public static volatile float power;
	public static volatile double[] arc = new double[0];
	public static volatile int landKind;
	public static volatile int landFace;
	public static volatile String stuckName;
	public static volatile boolean serverHasIt;
	public static volatile int[] rules;
	public static volatile boolean mayChange;
	public static volatile String changedBy = "";
	public static volatile long changedAgo = -1L;
	public static volatile long rulesAt;
	public static volatile int place;
	public static volatile String placeName = "";
	public static volatile Map<String, List<String>> lists = Map.of();
	public static volatile ListChange setList = (key, id, add) -> {};
	public static volatile String catchName;
	public static volatile float fuse = -1.0F;
	public static volatile boolean fuseBlink;
	public static volatile BiConsumer<String, Integer> setRule = (key, value) -> {};

	private View() {
	}

	public static List<String> list(final String key) {
		List<String> now = lists.get(key);
		if (now != null) {
			return now;
		}
		int at = Rules.LISTS.indexOf(key);
		return at < 0 ? List.of() : Rules.LIST_DEFAULTS.get(at);
	}

	public static int rule(final String key) {
		int at = Rules.KEYS.indexOf(key);
		int[] now = rules;
		return now != null && at >= 0 && at < now.length ? now[at] : (at >= 0 ? Rules.DEFAULTS[at] : 0);
	}

	public static void forgetRules() {
		rules = null;
		lists = Map.of();
		mayChange = false;
		changedBy = "";
		changedAgo = -1L;
	}

	public static Map<String, String> raw() {
		Map<String, String> out = new LinkedHashMap<>();
		for (String key : Rules.KEYS) {
			out.put(key, Rules.text(key, rule(key)));
		}
		for (String key : Rules.LISTS) {
			out.put(key, "[" + String.join(",", list(key)) + "]");
		}
		return out;
	}

	@FunctionalInterface
	public interface ListChange {
		void change(String key, String id, boolean add);
	}
}
