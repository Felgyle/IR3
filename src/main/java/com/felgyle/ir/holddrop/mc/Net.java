package com.felgyle.ir.holddrop.mc;

import com.felgyle.ir.IndustrialReNew;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class Net {
	public static final Identifier CHANNEL = IndustrialReNew.id("holddrop_main");
	public static final List<Class<?>> TYPES = List.of(
		Charge.class,
		Throw.class,
		Pose.class,
		RulesNow.class,
		SetRule.class,
		ListsNow.class,
		SetList.class,
		Story.class,
		AskStory.class,
		PutRules.class
	);

	private Net() {
	}

	public static int idOf(final Object message) {
		return TYPES.indexOf(message.getClass());
	}

	public static void write(final Object message, final FriendlyByteBuf buf) {
		if (message instanceof Story m) {
			buf.writeByte(m.kind());
			buf.writeUtf(m.text());
		} else if (message instanceof AskStory m) {
			buf.writeUtf(m.what(), 32);
		} else if (message instanceof PutRules m) {
			buf.writeUtf(m.how(), 64);
			buf.writeUtf(m.lines());
		} else if (message instanceof Charge m) {
			buf.writeBoolean(m.on());
		} else if (message instanceof Throw m) {
			buf.writeVarInt(m.slot());
			buf.writeFloat(m.power());
		} else if (message instanceof Pose m) {
			buf.writeVarInt(m.entity());
			buf.writeByte(m.state());
		} else if (message instanceof RulesNow m) {
			buf.writeVarIntArray(m.values());
			buf.writeBoolean(m.mayChange());
			buf.writeUtf(m.changedBy(), 64);
			buf.writeVarLong(m.ago());
		} else if (message instanceof SetRule m) {
			buf.writeUtf(m.key(), 32);
			buf.writeVarInt(m.value());
		} else if (message instanceof ListsNow m) {
			buf.writeVarInt(m.lists().size());
			for (List<String> list : m.lists()) {
				buf.writeVarInt(list.size());
				for (String id : list) {
					buf.writeUtf(id, 128);
				}
			}
		} else if (message instanceof SetList m) {
			buf.writeUtf(m.key(), 32);
			buf.writeUtf(m.id(), 128);
			buf.writeBoolean(m.add());
		}
	}

	public static Object read(final int id, final FriendlyByteBuf buf) {
		return switch (id) {
			case 0 -> new Charge(buf.readBoolean());
			case 1 -> new Throw(buf.readVarInt(), buf.readFloat());
			case 2 -> new Pose(buf.readVarInt(), buf.readByte());
			case 3 -> new RulesNow(buf.readVarIntArray(64), buf.readBoolean(), buf.readUtf(64), buf.readVarLong());
			case 4 -> new SetRule(buf.readUtf(32), buf.readVarInt());
			case 5 -> {
				int count = Math.min(buf.readVarInt(), 16);
				List<List<String>> lists = new ArrayList<>();
				for (int i = 0; i < count; i++) {
					int size = Math.min(buf.readVarInt(), 512);
					List<String> list = new ArrayList<>(size);
					for (int k = 0; k < size; k++) {
						list.add(buf.readUtf(128));
					}
					lists.add(List.copyOf(list));
				}
				yield new ListsNow(List.copyOf(lists));
			}
			case 6 -> new SetList(buf.readUtf(32), buf.readUtf(128), buf.readBoolean());
			case 7 -> new Story(buf.readByte(), buf.readUtf());
			case 8 -> new AskStory(buf.readUtf(32));
			case 9 -> new PutRules(buf.readUtf(64), buf.readUtf());
			default -> null;
		};
	}

	public static void fromPlayer(final ServerPlayer player, final Object message) {
		if (player == null || message == null) {
			return;
		}
		if (message instanceof Charge m) {
			Throwing.charge(player, m.on());
		} else if (message instanceof Throw m) {
			Throwing.throwFrom(player, m.slot(), Float.isFinite(m.power()) ? m.power() : 0.0F);
		} else if (message instanceof AskStory m) {
			RuleSync.askedStory(player, m.what());
		} else if (message instanceof PutRules m) {
			RuleSync.askedMany(player, m.how(), m.lines());
		} else if (message instanceof SetRule m) {
			RuleSync.asked(player, m.key(), m.value());
		} else if (message instanceof SetList m) {
			RuleSync.askedList(player, m.key(), m.id(), m.add());
		}
	}

	public static void setList(final String key, final String id, final boolean add) {
		Loader.Client c = Loader.client();
		if (c != null) {
			c.toServer(new SetList(key, id, add));
		}
	}

	public static void setRule(final String key, final int value) {
		Loader.Client c = Loader.client();
		if (c != null) {
			c.toServer(new SetRule(key, value));
		}
	}

	static void pose(final ServerPlayer player, final boolean on) {
		Loader.get().toWatchers(player, new Pose(player.getId(), (byte) (on ? 1 : 0)));
	}

	static void thrown(final ServerPlayer player) {
		Loader.get().toWatchers(player, new Pose(player.getId(), (byte) 2));
	}

	public record Payload(int id, Object message) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(CHANNEL);
		public static final StreamCodec<FriendlyByteBuf, Payload> STREAM_CODEC = StreamCodec.of(
			(buf, payload) -> {
				buf.writeVarInt(payload.id());
				Net.write(payload.message(), buf);
			},
			buf -> {
				int id = buf.readVarInt();
				Object msg = Net.read(id, buf);
				return new Payload(id, msg);
			}
		);

		public static Payload of(final Object message) {
			int id = Net.idOf(message);
			if (id < 0) {
				throw new IllegalArgumentException("Unknown HoldDrop message type: " + message);
			}
			return new Payload(id, message);
		}

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record AskStory(String what) {
	}

	public record Charge(boolean on) {
	}

	public record ListsNow(List<List<String>> lists) {
	}

	public record Pose(int entity, byte state) {
	}

	public record PutRules(String how, String lines) {
	}

	public record RulesNow(int[] values, boolean mayChange, String changedBy, long ago) {
	}

	public record SetList(String key, String id, boolean add) {
	}

	public record SetRule(String key, int value) {
	}

	public record Story(int kind, String text) {
	}

	public record Throw(int slot, float power) {
	}
}
