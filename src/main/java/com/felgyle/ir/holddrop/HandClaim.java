package com.felgyle.ir.holddrop;

public final class HandClaim {
	public static final String KEY = "kkp.hands.v1";
	private static final long HOLD_MS = 300L;

	private HandClaim() {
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
		String value = System.getProperty(KEY);
		if (value == null) {
			return false;
		}
		int at = value.lastIndexOf('@');
		if (at > 0 && !value.substring(0, at).equals(mod)) {
			try {
				return Long.parseLong(value.substring(at + 1)) > System.currentTimeMillis();
			} catch (NumberFormatException ignored) {
				return false;
			}
		}
		return false;
	}
}
