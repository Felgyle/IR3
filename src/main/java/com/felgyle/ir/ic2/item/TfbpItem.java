package com.felgyle.ir.ic2.item;

import net.minecraft.world.item.Item;

/**
 * Classic IC2 Terraformer Blueprint (TFBP): insert into a {@code ir:terraformer} to reshape terrain!
 */
public class TfbpItem extends Item {
	public enum Mode {
		BLANK("blank", 0),
		CULTIVATION("cultivation", 4_000),
		IRRIGATION("irrigation", 3_000),
		CHILLING("chilling", 2_000),
		DESERTIFICATION("desertification", 2_500),
		FLATIFICATION("flatification", 4_000),
		MUSHROOM("mushroom", 3_500);

		public final String id;
		public final int euPerAction;

		Mode(final String id, final int euPerAction) {
			this.id = id;
			this.euPerAction = euPerAction;
		}

		public static Mode byId(final String id) {
			for (Mode m : values()) {
				if (m.id.equals(id)) {
					return m;
				}
			}
			return BLANK;
		}
	}

	private final Mode mode;

	public TfbpItem(final Properties properties, final Mode mode) {
		super(properties);
		this.mode = mode;
	}

	public Mode getMode() {
		return this.mode;
	}
}
