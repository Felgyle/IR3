package com.felgyle.ir.world.level.block.entity;

import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.world.inventory.SewingTableMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Shaped 3x3 tailoring recipes for all cosmetic accessories crafted at the Sewing Table.
 */
public final class SewingTableRecipes {
	public static final int DEFAULT_SEW_TIME = 40;

	public record Recipe(
		int width,
		int height,
		@Nullable Item[] pattern,
		Item resultItem,
		int resultCount,
		int sewTime
	) {
		public ItemStack createResult() {
			return new ItemStack(this.resultItem, this.resultCount);
		}

		public @Nullable Item at(final int x, final int y) {
			return this.pattern[y * this.width + x];
		}
	}

	public record Match(Recipe recipe, int offsetX, int offsetY) {
	}

	private static final List<Recipe> RECIPES = buildRecipes();

	private SewingTableRecipes() {
	}

	public static List<Recipe> allRecipes() {
		return RECIPES;
	}

	public static @Nullable Match findMatch(final Container container) {
		ItemStack currentOutput = container.getItem(SewingTableMenu.OUTPUT_SLOT);
		for (Recipe recipe : RECIPES) {
			if (!canAcceptOutput(currentOutput, recipe)) {
				continue;
			}
			Match match = tryMatchRecipe(container, recipe);
			if (match != null) {
				return match;
			}
		}
		return null;
	}

	private static boolean canAcceptOutput(final ItemStack currentOutput, final Recipe recipe) {
		if (currentOutput.isEmpty()) {
			return true;
		}
		return currentOutput.is(recipe.resultItem())
			&& currentOutput.getCount() + recipe.resultCount() <= currentOutput.getMaxStackSize();
	}

	private static @Nullable Match tryMatchRecipe(final Container container, final Recipe recipe) {
		int maxOffsetX = SewingTableMenu.GRID_SIZE - recipe.width();
		int maxOffsetY = SewingTableMenu.GRID_SIZE - recipe.height();
		for (int offsetY = 0; offsetY <= maxOffsetY; offsetY++) {
			for (int offsetX = 0; offsetX <= maxOffsetX; offsetX++) {
				if (matchesAt(container, recipe, offsetX, offsetY)) {
					return new Match(recipe, offsetX, offsetY);
				}
			}
		}
		return null;
	}

	private static boolean matchesAt(
		final Container container,
		final Recipe recipe,
		final int offsetX,
		final int offsetY
	) {
		for (int gy = 0; gy < SewingTableMenu.GRID_SIZE; gy++) {
			for (int gx = 0; gx < SewingTableMenu.GRID_SIZE; gx++) {
				int px = gx - offsetX;
				int py = gy - offsetY;
				@Nullable Item expected = (px >= 0 && px < recipe.width() && py >= 0 && py < recipe.height())
					? recipe.at(px, py)
					: null;
				ItemStack stack = container.getItem(gy * SewingTableMenu.GRID_SIZE + gx);
				if (expected == null) {
					if (!stack.isEmpty()) {
						return false;
					}
				} else if (stack.isEmpty() || !stack.is(expected)) {
					return false;
				}
			}
		}
		return true;
	}

	private static void add(
		final List<Recipe> list,
		final Item result,
		final String[] rows,
		final Map<Character, Item> key
	) {
		int height = rows.length;
		int width = rows[0].length();
		@Nullable Item[] pattern = new Item[width * height];
		for (int y = 0; y < height; y++) {
			String row = rows[y];
			if (row.length() != width) {
				throw new IllegalArgumentException("Inconsistent recipe row width for " + result);
			}
			for (int x = 0; x < width; x++) {
				char c = row.charAt(x);
				if (c == ' ') {
					pattern[y * width + x] = null;
				} else {
					Item item = key.get(c);
					if (item == null) {
						throw new IllegalArgumentException("Missing recipe key '" + c + "' for " + result);
					}
					pattern[y * width + x] = item;
				}
			}
		}
		list.add(new Recipe(width, height, pattern, result, 1, DEFAULT_SEW_TIME));
	}

	private static List<Recipe> buildRecipes() {
		List<Recipe> r = new ArrayList<>();

		// --- Glasses (9) ---
		add(r, ModItems.SUNGLASSES, new String[]{"GIG", "S S"}, Map.of(
			'G', Items.STAINED_GLASS_PANE.black(), 'I', Items.IRON_NUGGET, 'S', ModItems.SILICONE
		));
		add(r, ModItems.SPORT_SUNGLASSES, new String[]{"BKB", "S S"}, Map.of(
			'B', Items.STAINED_GLASS_PANE.blue(), 'K', Items.WOOL.black(), 'S', ModItems.SILICONE
		));
		add(r, ModItems.SUMMER_DANGERESQUE_SHADES, new String[]{"RWB", "S S"}, Map.of(
			'R', Items.STAINED_GLASS_PANE.red(), 'W', Items.GLASS_PANE, 'B', Items.STAINED_GLASS_PANE.blue(), 'S', Items.STICK
		));
		add(r, ModItems.CIRCULAR_GLASSES, new String[]{"GSG"}, Map.of(
			'G', Items.GLASS_PANE, 'S', ModItems.SILVER_NUGGET
		));
		add(r, ModItems.RIM_GLASSES, new String[]{"GKG", "I I"}, Map.of(
			'G', Items.GLASS_PANE, 'K', Items.WOOL.black(), 'I', Items.IRON_NUGGET
		));
		add(r, ModItems.DORK_GLASSES, new String[]{"GPG", "I I"}, Map.of(
			'G', Items.GLASS, 'P', Items.PAPER, 'I', Items.IRON_NUGGET
		));
		add(r, ModItems.MONOCLE, new String[]{" N ", "NGC", "  C"}, Map.of(
			'N', Items.GOLD_NUGGET, 'G', Items.GLASS_PANE, 'C', Items.IRON_CHAIN
		));
		add(r, ModItems.DISGUISE_HAT, new String[]{"GNG", "CCC"}, Map.of(
			'G', Items.GLASS_PANE, 'N', Items.WOOL.pink(), 'C', Items.CARPET.black()
		));
		add(r, ModItems.NECOARC_EYES, new String[]{"WMW", "P L"}, Map.of(
			'W', Items.WOOL.white(), 'M', Items.GLASS_PANE, 'P', Items.DYE.pink(), 'L', Items.DYE.lime()
		));

		// --- Masks (7) ---
		add(r, ModItems.RESPIRATOR, new String[]{"SLS", "QCQ"}, Map.of(
			'S', Items.STRING, 'L', Items.LEATHER, 'Q', ModItems.SILICONE, 'C', Items.CHARCOAL
		));
		add(r, ModItems.BEEKEEPER_MASK, new String[]{"WWW", "SGS", "SHS"}, Map.of(
			'W', Items.WOOL.white(), 'S', Items.STRING, 'G', Items.GLASS_PANE, 'H', Items.HONEYCOMB
		));
		add(r, ModItems.DOCTORS_GEAR, new String[]{"LML", " G "}, Map.of(
			'L', Items.LEATHER, 'M', Items.STAINED_GLASS_PANE.lightBlue(), 'G', ModItems.SILVER_INGOT
		));
		add(r, ModItems.CHEESE_SLICE, new String[]{"MY"}, Map.of(
			'M', Items.MILK_BUCKET, 'Y', Items.DYE.yellow()
		));
		add(r, ModItems.CIGARETTE_HAT, new String[]{"PDC"}, Map.of(
			'P', Items.PAPER, 'D', ModItems.DRIED_RUBBER_LEAF_CARPET, 'C', Items.COAL
		));
		add(r, ModItems.BINKY, new String[]{"PSP", " N "}, Map.of(
			'P', Items.WOOL.pink(), 'S', ModItems.SILICONE, 'N', ModItems.TIN_NUGGET
		));
		add(r, ModItems.TOAST, new String[]{"B", "M"}, Map.of(
			'B', Items.BREAD, 'M', Items.MILK_BUCKET
		));

		// --- Ears (5) ---
		add(r, ModItems.BUNNY_EARS, new String[]{"R R", "P P", "SLS"}, Map.of(
			'R', Items.RABBIT_HIDE, 'P', Items.WOOL.pink(), 'S', Items.STRING, 'L', Items.LEATHER
		));
		add(r, ModItems.NEKO_EARS, new String[]{"B B", "PLP"}, Map.of(
			'B', Items.WOOL.black(), 'P', Items.WOOL.pink(), 'L', Items.LEATHER
		));
		add(r, ModItems.CHI_EARS, new String[]{"W W", "PQP"}, Map.of(
			'W', Items.WOOL.white(), 'P', Items.WOOL.pink(), 'Q', Items.QUARTZ
		));
		add(r, ModItems.LONG_FOX_EARS, new String[]{"W W", "O O", "OLO"}, Map.of(
			'W', Items.WOOL.white(), 'O', Items.WOOL.orange(), 'L', Items.LEATHER
		));
		add(r, ModItems.HEADPHONES, new String[]{"ILI", "R R", "D D"}, Map.of(
			'I', Items.IRON_INGOT, 'L', Items.LEATHER, 'R', Items.WOOL.red(), 'D', Items.REDSTONE
		));

		// --- Hats (59) ---
		add(r, ModItems.CHEMICAL_RESPIRATOR, new String[]{"BGB", "SCS", "LRL"}, Map.of(
			'B', ModItems.BRASS_SHEET, 'G', Items.GLASS_PANE, 'S', ModItems.SILICONE,
			'C', Items.CHARCOAL, 'L', Items.LEATHER, 'R', Items.STRING
		));
		add(r, ModItems.SAFETY_HELMET, new String[]{"YIY", "ILI"}, Map.of(
			'Y', Items.DYE.yellow(), 'I', Items.IRON_INGOT, 'L', Items.LEATHER
		));
		add(r, ModItems.KABUTO_HELMET, new String[]{" G ", "IBI", "K K"}, Map.of(
			'G', Items.GOLD_INGOT, 'I', Items.IRON_INGOT, 'B', ModItems.BRONZE_INGOT, 'K', Items.WOOL.black()
		));
		add(r, ModItems.COWBOY_HAT, new String[]{" L ", "LSL", "LLL"}, Map.of(
			'L', Items.LEATHER, 'S', Items.STRING
		));
		add(r, ModItems.TOP_HAT, new String[]{" B ", " R ", "BBB"}, Map.of(
			'B', Items.WOOL.black(), 'R', Items.WOOL.red()
		));
		add(r, ModItems.TALL_TOP_HAT, new String[]{" B ", "BGB", "BBB"}, Map.of(
			'B', Items.WOOL.black(), 'G', Items.GOLD_NUGGET
		));
		add(r, ModItems.USHANKA, new String[]{"BBB", "BWB", "L L"}, Map.of(
			'B', Items.WOOL.brown(), 'W', Items.WOOL.white(), 'L', Items.RABBIT_HIDE
		));
		add(r, ModItems.CHEF_TOQUE, new String[]{"WWW", "CSC"}, Map.of(
			'W', Items.WOOL.white(), 'C', Items.CARPET.white(), 'S', Items.STRING
		));
		add(r, ModItems.BLACK_CHEF_TOQUE, new String[]{"BBB", "CSC"}, Map.of(
			'B', Items.WOOL.black(), 'C', Items.CARPET.black(), 'S', Items.STRING
		));
		add(r, ModItems.RED_CHEF_TOQUE, new String[]{"RRR", "CSC"}, Map.of(
			'R', Items.WOOL.red(), 'C', Items.CARPET.red(), 'S', Items.STRING
		));
		add(r, ModItems.SUMMER_HAT, new String[]{" W ", "WRW", "WWW"}, Map.of(
			'W', Items.WHEAT, 'R', Items.WOOL.red()
		));
		add(r, ModItems.PROPELLER_HAT, new String[]{" B ", "RYO", "KLK"}, Map.of(
			'B', ModItems.BRASS_NUGGET, 'R', Items.WOOL.red(), 'Y', Items.WOOL.yellow(),
			'O', Items.WOOL.orange(), 'K', Items.WOOL.black(), 'L', Items.LEATHER
		));
		add(r, ModItems.FINN_HOOD, new String[]{"W W", "W W", "WSW"}, Map.of(
			'W', Items.WOOL.white(), 'S', Items.STRING
		));
		add(r, ModItems.DEJIKO_HAT, new String[]{"W W", "WGW", "S S"}, Map.of(
			'W', Items.WOOL.white(), 'G', Items.GOLD_NUGGET, 'S', Items.STRING
		));
		add(r, ModItems.FOX_HAT, new String[]{"O O", "OOO", "WBW"}, Map.of(
			'O', Items.WOOL.orange(), 'W', Items.WOOL.white(), 'B', Items.SWEET_BERRIES
		));
		add(r, ModItems.GREY_FOX_HAT, new String[]{"G G", "GGG", "WBW"}, Map.of(
			'G', Items.WOOL.lightGray(), 'W', Items.WOOL.white(), 'B', Items.SWEET_BERRIES
		));
		add(r, ModItems.FROG_HAT, new String[]{"S S", "OOO", " P "}, Map.of(
			'S', Items.SLIME_BALL, 'O', Items.WOOL.orange(), 'P', Items.LILY_PAD
		));
		add(r, ModItems.SHEEP_HEAD, new String[]{"WWW", "PWP", " H "}, Map.of(
			'W', Items.WOOL.white(), 'P', Items.WOOL.pink(), 'H', Items.WHEAT
		));
		add(r, ModItems.SLIME_HEAD, new String[]{"SSS", "SLS", "S S"}, Map.of(
			'S', Items.SLIME_BALL, 'L', Items.STAINED_GLASS.lime()
		));
		add(r, ModItems.DUNGEON_SLIME_CUBE, new String[]{"LSL", "BKB", "LSL"}, Map.of(
			'L', Items.STAINED_GLASS.lime(), 'S', Items.SLIME_BALL, 'B', Items.BONE, 'K', Items.SLIME_BLOCK
		));
		add(r, ModItems.FROZEN_HEAD, new String[]{"III", "PBP", " S "}, Map.of(
			'I', Items.ICE, 'P', Items.PACKED_ICE, 'B', Items.BLUE_ICE, 'S', Items.SNOWBALL
		));
		add(r, ModItems.POTION_HEAD, new String[]{"GGG", "RPL", "GGG"}, Map.of(
			'G', Items.GLASS_PANE, 'R', Items.REDSTONE, 'P', Items.GLASS_BOTTLE, 'L', Items.LAPIS_LAZULI
		));
		add(r, ModItems.BEEHOLDER, new String[]{"FHF", "YEY", " H "}, Map.of(
			'F', Items.FEATHER, 'H', Items.HONEYCOMB, 'Y', Items.WOOL.yellow(), 'E', Items.ENDER_EYE
		));
		add(r, ModItems.MIMIC, new String[]{" B ", "NCN", "BRB"}, Map.of(
			'B', Items.BONE, 'N', Items.IRON_NUGGET, 'C', Items.CHEST, 'R', Items.WOOL.red()
		));
		add(r, ModItems.DARK_MIMIC, new String[]{" B ", "DCD", "BPB"}, Map.of(
			'B', Items.BONE, 'D', Items.DARK_OAK_PLANKS, 'C', Items.CHEST, 'P', Items.WOOL.purple()
		));
		add(r, ModItems.GOLD_MIMIC, new String[]{" B ", "GCG", "BRB"}, Map.of(
			'B', Items.BONE, 'G', Items.GOLD_INGOT, 'C', Items.CHEST, 'R', Items.WOOL.red()
		));
		add(r, ModItems.DRAGON_SKULL, new String[]{"B B", "CKC", "B B"}, Map.of(
			'B', Items.BONE, 'C', Items.COAL, 'K', Items.BONE_BLOCK
		));
		add(r, ModItems.ENDER_DRAGON_SKULL, new String[]{"B B", "EKE", "O O"}, Map.of(
			'B', Items.BONE, 'E', Items.ENDER_PEARL, 'K', Items.BONE_BLOCK, 'O', Items.OBSIDIAN
		));
		add(r, ModItems.ICE_DRAGON_SKULL, new String[]{"B B", "PKP", "I I"}, Map.of(
			'B', Items.BONE, 'P', Items.PACKED_ICE, 'K', Items.BONE_BLOCK, 'I', Items.BLUE_ICE
		));
		add(r, ModItems.CROWN, new String[]{"G G", "GDG", "GGG"}, Map.of(
			'G', Items.GOLD_INGOT, 'D', Items.DIAMOND
		));
		add(r, ModItems.BLUE_CROWN, new String[]{"G G", "GLG", "GGG"}, Map.of(
			'G', Items.GOLD_INGOT, 'L', Items.LAPIS_LAZULI
		));
		add(r, ModItems.CYAN_CROWN, new String[]{"G G", "GPG", "GGG"}, Map.of(
			'G', Items.GOLD_INGOT, 'P', Items.PRISMARINE_SHARD
		));
		add(r, ModItems.GREEN_CROWN, new String[]{"G G", "GEG", "GGG"}, Map.of(
			'G', Items.GOLD_INGOT, 'E', Items.EMERALD
		));
		add(r, ModItems.ORANGE_CROWN, new String[]{"G G", "GCG", "GGG"}, Map.of(
			'G', Items.GOLD_INGOT, 'C', Items.COPPER_INGOT
		));
		add(r, ModItems.PURPLE_CROWN, new String[]{"G G", "GAG", "GGG"}, Map.of(
			'G', Items.GOLD_INGOT, 'A', Items.AMETHYST_SHARD
		));
		add(r, ModItems.SILVER_CROWN, new String[]{"S S", "SQS", "SSS"}, Map.of(
			'S', ModItems.SILVER_INGOT, 'Q', Items.QUARTZ
		));
		add(r, ModItems.ANGEL_AND_DEVIL, new String[]{"G R", "F N", " S "}, Map.of(
			'G', Items.GOLD_NUGGET, 'R', Items.WOOL.red(), 'F', Items.FEATHER, 'N', Items.NETHERRACK, 'S', Items.STRING
		));
		add(r, ModItems.REINDEER_ANTLERS, new String[]{"T T", "T T", "LBL"}, Map.of(
			'T', Items.STICK, 'L', Items.LEATHER, 'B', Items.WOOL.red()
		));
		add(r, ModItems.APPLE_HAT, new String[]{"A", "S"}, Map.of(
			'A', Items.APPLE, 'S', Items.STRING
		));
		add(r, ModItems.APPLE_WITH_ARROW_HAT, new String[]{"RA", " S"}, Map.of(
			'R', Items.ARROW, 'A', Items.APPLE, 'S', Items.STRING
		));
		add(r, ModItems.ARROW_HAT, new String[]{"ASA"}, Map.of(
			'A', Items.ARROW, 'S', Items.STRING
		));
		add(r, ModItems.FIRE_HAT, new String[]{" B ", "BFB", "CNC"}, Map.of(
			'B', Items.BLAZE_POWDER, 'F', Items.FIRE_CHARGE, 'C', Items.COAL, 'N', Items.NETHERRACK
		));
		add(r, ModItems.SOUL_FIRE_HAT, new String[]{" T ", "TFT", "NSN"}, Map.of(
			'T', Items.SOUL_TORCH, 'F', Items.FIRE_CHARGE, 'N', Items.SOUL_SAND, 'S', Items.SOUL_SOIL
		));
		add(r, ModItems.RAINCLOUD, new String[]{"WGW", "BLB"}, Map.of(
			'W', Items.WOOL.white(), 'G', Items.WOOL.lightGray(), 'B', Items.LAPIS_LAZULI, 'L', Items.WATER_BUCKET
		));
		add(r, ModItems.SPROUT, new String[]{"P", "S"}, Map.of(
			'P', ModItems.RUBBER_SAPLING, 'S', Items.STRING
		));
		add(r, ModItems.TANUKI_LEAF, new String[]{"L", "T"}, Map.of(
			'L', ModItems.RUBBER_LEAVES, 'T', Items.STICK
		));
		add(r, ModItems.CANDLE_HAT, new String[]{" C ", "HSH"}, Map.of(
			'C', Items.CANDLE, 'H', Items.HONEYCOMB, 'S', ModItems.BRASS_NUGGET
		));
		add(r, ModItems.BURGER_HAT, new String[]{" B ", "KCT", " B "}, Map.of(
			'B', Items.BREAD, 'K', Items.KELP, 'C', Items.COOKED_BEEF, 'T', Items.DYE.yellow()
		));
		add(r, ModItems.CARTOON_EGG, new String[]{" W ", "WEW", " W "}, Map.of(
			'W', Items.WOOL.white(), 'E', Items.EGG
		));
		add(r, ModItems.SHAKE_HEAD, new String[]{" T ", "PMP", "SCS"}, Map.of(
			'T', Items.SUGAR_CANE, 'P', Items.PAPER, 'M', Items.MILK_BUCKET, 'S', Items.SUGAR, 'C', Items.COCOA_BEANS
		));
		add(r, ModItems.STUCK_LOLLIPOP, new String[]{" S ", "SRS", " T "}, Map.of(
			'S', Items.SUGAR, 'R', Items.DYE.red(), 'T', Items.STICK
		));
		add(r, ModItems.SOMIE, new String[]{" W ", "WCW", "WSW"}, Map.of(
			'W', Items.WOOL.white(), 'C', Items.WOOL.black(), 'S', Items.STRING
		));
		add(r, ModItems.PLUSHIE, new String[]{" W ", "WSW", "W W"}, Map.of(
			'W', Items.WOOL.white(), 'S', Items.STRING
		));
		add(r, ModItems.SUMMER_FLAG, new String[]{"TRW", "T B", "T  "}, Map.of(
			'T', Items.STICK, 'R', Items.WOOL.red(), 'W', Items.WOOL.white(), 'B', Items.WOOL.lightBlue()
		));
		add(r, ModItems.BUNNY_ON_HEAD, new String[]{"W W", "WCW", " R "}, Map.of(
			'W', Items.WOOL.white(), 'C', Items.CARROT, 'R', Items.RABBIT_HIDE
		));
		add(r, ModItems.BEE_FRIEND, new String[]{"F F", "YBY", " H "}, Map.of(
			'F', Items.FEATHER, 'Y', Items.WOOL.yellow(), 'B', Items.WOOL.black(), 'H', Items.HONEYCOMB
		));
		add(r, ModItems.BEETLE_FRIEND, new String[]{"S S", "LCL", " B "}, Map.of(
			'S', Items.STRING, 'L', Items.WOOL.brown(), 'C', Items.COPPER_INGOT, 'B', Items.LEATHER
		));
		add(r, ModItems.CATERPILLAR_FRIEND, new String[]{" G ", "LGL", " R "}, Map.of(
			'G', Items.WOOL.green(), 'L', Items.WOOL.lime(), 'R', ModItems.RUBBER_LEAVES
		));
		add(r, ModItems.TICK_FRIEND, new String[]{"R R", "BEB", "S S"}, Map.of(
			'R', Items.WOOL.red(), 'B', Items.WOOL.brown(), 'E', Items.SPIDER_EYE, 'S', Items.STRING
		));
		add(r, ModItems.DIGLETT, new String[]{" B ", "BPB", "CDC"}, Map.of(
			'B', Items.WOOL.brown(), 'P', Items.WOOL.pink(), 'C', Items.COBBLESTONE, 'D', Items.DIRT
		));

		return List.copyOf(r);
	}
}
