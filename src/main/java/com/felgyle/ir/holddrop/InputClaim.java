package com.felgyle.ir.holddrop;

public final class InputClaim {
	public static final String KEY = "kkp.input.clicks.v1";
	public static final String HOLD_DROP = "hold_drop_to_throw_kkp";
	private static final long HOLD_MS = 300L;

	private InputClaim() {
	}

	public static void claim(final String mod) {
		System.setProperty(KEY, mod + "@" + (System.currentTimeMillis() + HOLD_MS));
	}

	public static void release(final String mod) {
		String value = System.getProperty(KEY);
		if (value != null && value.startsWith(mod + "@")) {
			System.clearProperty(KEY);
		}
	}

	public static boolean takenByOther(final String mod) {
		return clicksTakenByOther(mod) || ActionClaim.takenByOther(mod, ActionClaim.BODY | ActionClaim.MOVE);
	}

	public static boolean clicksTakenByOther(final String mod) {
		String value = System.getProperty(KEY);
		int at = value == null ? -1 : value.lastIndexOf('@');
		if (at <= 0) {
			return false;
		}
		long until;
		try {
			until = Long.parseLong(value.substring(at + 1));
		} catch (NumberFormatException ignored) {
			return false;
		}
		return !value.substring(0, at).equals(mod) && System.currentTimeMillis() < until;
	}
}
