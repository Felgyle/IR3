package com.felgyle.ir.holddrop;

public final class ActionClaim {
	public static final int INPUT = 1;
	public static final int HANDS = 2;
	public static final int BODY = 4;
	public static final int MOVE = 8;
	public static final int ALL = 15;
	public static final int ACTION = 13;
	public static final String[] KEYS = new String[]{"kkp.input.clicks.v1", "kkp.hands.v1", "kkp.body.v1", "kkp.move.v1"};
	public static final String[] NAMES = new String[]{"input", "hands", "body", "move"};
	public static final long HOLD_MS = 300L;

	private ActionClaim() {
	}

	public static void claim(final String mod, final int channels) {
		String value = mod + "@" + (System.currentTimeMillis() + HOLD_MS);
		for (int i = 0; i < KEYS.length; i++) {
			if ((channels & 1 << i) != 0) {
				System.setProperty(KEYS[i], value);
			}
		}
	}

	public static void release(final String mod, final int channels) {
		for (int i = 0; i < KEYS.length; i++) {
			if ((channels & 1 << i) != 0) {
				String value = System.getProperty(KEYS[i]);
				if (value != null && value.startsWith(mod + "@")) {
					System.clearProperty(KEYS[i]);
				}
			}
		}
	}

	public static boolean takenByOther(final String mod, final int channels) {
		return heldByOther(mod, channels) != null;
	}

	public static String heldByOther(final String mod, final int channels) {
		long now = System.currentTimeMillis();
		for (int i = 0; i < KEYS.length; i++) {
			if ((channels & 1 << i) != 0) {
				String value = System.getProperty(KEYS[i]);
				int at = value == null ? -1 : value.lastIndexOf('@');
				if (at > 0) {
					long until;
					try {
						until = Long.parseLong(value.substring(at + 1));
					} catch (NumberFormatException ignored) {
						continue;
					}
					String owner = value.substring(0, at);
					if (!owner.equals(mod) && now < until) {
						return owner;
					}
				}
			}
		}
		return null;
	}

	public static boolean mine(final String mod, final int channels) {
		long now = System.currentTimeMillis();
		for (int i = 0; i < KEYS.length; i++) {
			if ((channels & 1 << i) != 0) {
				String value = System.getProperty(KEYS[i]);
				if (value == null || !value.startsWith(mod + "@")) {
					return false;
				}
				try {
					if (now >= Long.parseLong(value.substring(mod.length() + 1))) {
						return false;
					}
				} catch (NumberFormatException ignored) {
					return false;
				}
			}
		}
		return true;
	}
}
