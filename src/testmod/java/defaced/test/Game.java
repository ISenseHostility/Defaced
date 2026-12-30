package defaced.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/** What tests and scripts ask of the game that isn't called the same in every version. */
final class Game {
	private Game() {
	}

	// ---- worlds ----

	static boolean openToNetwork(net.minecraft.server.MinecraftServer server, int port) {
		//? if >=26.4 {
		/*server.setDefaultGameType(GameType.SURVIVAL);
		return server.publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN, false, port);
		*///?} else {
		return server.publishServer(GameType.SURVIVAL, false, port);
		//?}
	}

	/** The commands for these haven't changed as much as the code behind them. */
	static void command(ServerLevel level, String command) {
		var server = level.getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}

	/**
	 * The start of the command for a rule that goes by different names. Newer versions have two for mobs, and when the one for
	 * all of them is off while a server starts, turning it on later doesn't bring any monsters.
	 */
	static String rule(String name) {
		return "gamerule " + switch (name) {
			//? if >=26 {
			/*case "mob_spawning" -> "spawn_monsters";
			case "time" -> "advance_time";
			*///?} else {
			case "mob_spawning" -> "doMobSpawning";
			case "time" -> "doDaylightCycle";
			case "mob_griefing" -> "mobGriefing";
			//?}
			default -> name;
		};
	}

	static void connect(Minecraft client, String address) {
		ConnectScreen.startConnecting(new TitleScreen(), client, ServerAddress.parseString(address), new ServerData("Server", address, /*? if >=1.21 {*/ServerData.Type.OTHER/*?} else {*//*false*//*?}*/), false/*? if >=1.21 {*/, null/*?}*/);
	}

	static void setTime(ServerLevel level, int time) {
		command(level, "time set " + time);
	}

	static void stopTheWorld(ServerLevel level) {
		for (String rule : /*? if >=26 {*//*List.of("spawn_mobs", "advance_time", "advance_weather")*//*?} else {*/List.of("doMobSpawning", "doDaylightCycle", "doWeatherCycle")/*?}*/) {
			command(level, "gamerule " + rule + " false");
		}
	}

	static void setMobLoot(ServerLevel level, boolean on) {
		command(level, "gamerule " + /*? if >=26 {*//*"mob_drops"*//*?} else {*/"doMobLoot"/*?}*/ + " " + on);
	}

	static void createWorld(Minecraft client, String name, boolean flat) {
		var preset = flat ? WorldPresets.FLAT : WorldPresets.NORMAL;
		WorldOptions options = new WorldOptions(1, !flat, false);
		//? if >=26 {
		/*var settings = new LevelSettings(name, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT);
		client.createWorldOpenFlows().createFreshLevel(name, settings, options,
			registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(preset).value().createWorldDimensions(), client.screen);
		*///?} else {
		var settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, new net.minecraft.world.level.GameRules(), WorldDataConfiguration.DEFAULT);
		client.createWorldOpenFlows().createFreshLevel(name, settings, options,
			registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(preset).value().createWorldDimensions()/*? if >=1.21 {*/, client.screen/*?}*/);
		//?}
	}

	static void openWorld(Minecraft client, String name) {
		//? if >=1.21 {
		client.createWorldOpenFlows().openWorld(name, () -> client.setScreen(new TitleScreen()));
		//?} else {
		/*client.createWorldOpenFlows().loadLevel(new TitleScreen(), name);
		*///?}
	}

	static void leaveWorld(Minecraft client) {
		//? if >=26 {
		/*client.disconnectFromWorld(Component.translatable("menu.savingLevel"));
		*///?} else {
		client.level.disconnect();
		//?}
		//? if <26 && >=1.21
		client.disconnect(new net.minecraft.client.gui.screens.GenericMessageScreen(Component.translatable("menu.savingLevel")));
		//? if <1.21
		/*client.clearLevel(new net.minecraft.client.gui.screens.GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));*/
		client.setScreen(new TitleScreen());
	}

	/** How many milliseconds the server has lately needed for a tick. */
	static double tickTime(net.minecraft.server.MinecraftServer server) {
		//? if >=1.21 {
		return server.getAverageTickTimeNanos() / 1e6;
		//?} else {
		/*return server.getAverageTickTime();
		*///?}
	}

	static DynamicOps<Tag> ops(Level level) {
		//? if >=1.21 {
		return level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		//?} else {
		/*return net.minecraft.resources.RegistryOps.create(NbtOps.INSTANCE, level.registryAccess());
		*///?}
	}

	static <T> T ok(DataResult<T> result) {
		return result.result().orElseThrow(() -> new AssertionError(result.toString()));
	}

	static CompoundTag parse(String nbt) throws Exception {
		return TagParser./*? if >=26 {*//*parseCompoundFully*//*?} else {*/parseTag/*?}*/(nbt);
	}

	/** What this makes on a crafting table: three rows of three. */
	static ItemStack craft(ServerLevel level, List<ItemStack> grid) {
		//? if >=1.21 {
		var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid);
		return level.getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
			.map(recipe -> recipe.value().assemble(input/*? if <26 {*/, level.registryAccess()/*?}*/)).orElse(ItemStack.EMPTY);
		//?} else {
		/*var input = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
			@Override
			public ItemStack quickMoveStack(Player player, int slot) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(Player player) {
				return true;
			}
		}, 3, 3, net.minecraft.core.NonNullList.of(ItemStack.EMPTY, grid.toArray(ItemStack[]::new)));
		return level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
			.map(recipe -> recipe.assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
		*///?}
	}

	// ---- creatures ----

	static <T extends Entity> T create(EntityType<T> type, Level level) {
		//? if >=26 {
		/*return type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		*///?} else {
		return type.create(level);
		//?}
	}

	static void move(Entity entity, double x, double y, double z, float yaw, float pitch) {
		//? if >=26 {
		/*entity.snapTo(x, y, z, yaw, pitch);
		*///?} else {
		entity.moveTo(x, y, z, yaw, pitch);
		//?}
	}

	static void move(Entity entity, Vec3 to) {
		move(entity, to.x, to.y, to.z, entity.getYRot(), entity.getXRot());
	}

	static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
		//? if >=26 {
		/*player.teleportTo(level, x, y, z, java.util.Set.of(), yaw, pitch, true);
		*///?} else {
		player.teleportTo(level, x, y, z, yaw, pitch);
		//?}
	}

	static void hurt(LivingEntity victim, DamageSource source, float amount) {
		//? if >=26 {
		/*victim.hurtServer((ServerLevel) victim.level(), source, amount);
		*///?} else {
		victim.hurt(source, amount);
		//?}
	}

	static void attack(Mob mob, Entity victim) {
		mob.doHurtTarget(/*? if >=26 {*//*(ServerLevel) mob.level(), *//*?}*/victim);
	}

	static void ignite(Entity entity, int seconds) {
		entity./*? if >=1.21 {*/igniteForSeconds/*?} else {*//*setSecondsOnFire*//*?}*/(seconds);
	}

	static boolean notices(TargetingConditions conditions, Mob mob, LivingEntity target) {
		return conditions.test(/*? if >=26 {*//*(ServerLevel) mob.level(), *//*?}*/mob, target);
	}

	static boolean isAngryAt(NeutralMob mob, Player player) {
		return mob.isAngryAt(player/*? if >=26 {*//*, (ServerLevel) player.level()*//*?}*/);
	}

	/** Whether a pet won't walk or teleport to its owner. */
	static boolean staysBehind(TamableAnimal pet) {
		//? if >=1.21 {
		return pet.unableToMoveToOwner();
		//?} else {
		/*return !new net.minecraft.world.entity.ai.goal.FollowOwnerGoal(pet, 1, 0, 0, false).canUse();
		*///?}
	}

	static <T extends Mob> T convert(Mob mob, EntityType<T> type) {
		//? if >=26 {
		/*return mob.convertTo(type, net.minecraft.world.entity.ConversionParams.single(mob, true, true), converted -> { });
		*///?} else {
		return mob.convertTo(type, true);
		//?}
	}

	static CompoundTag save(Entity entity) {
		//? if >=26 {
		/*var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
		*///?} else {
		return entity.saveWithoutId(new CompoundTag());
		//?}
	}

	static void load(Entity entity, CompoundTag saved) {
		//? if >=26 {
		/*entity.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess(), saved));
		*///?} else {
		entity.load(saved);
		//?}
	}

	// ---- players ----

	/** Vanilla leaves players and mobs alone for half a second after they have been hit, and longer when they have just joined. */
	static void makeTouchable(LivingEntity victim) {
		//? if >=26.4 {
		/*victim.setInvulnerableTime(0);
		victim.damageCooldownTime = 0;
		*///?} else {
		victim.invulnerableTime = 0;
		//?}
	}

	/** Throws away everything in the player's hand. Returns whether there was anything. */
	static boolean throwHeld(Minecraft client) {
		//? if >=26.4 {
		/*boolean any = !client.player.getMainHandItem().isEmpty();
		client.gameMode.dropItem(client.player, true);
		return any;
		*///?} else {
		return client.player.drop(true);
		//?}
	}

	/** The first thing like this in a player's pockets, or an empty stack. */
	static ItemStack find(Player player, Predicate<ItemStack> like) {
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (like.test(player.getInventory().getItem(i))) {
				return player.getInventory().getItem(i);
			}
		}
		return ItemStack.EMPTY;
	}

	static boolean knowsRecipe(ServerPlayer player, String name) {
		//? if >=26 {
		/*return player.getRecipeBook().contains(net.minecraft.resources.ResourceKey.create(Registries.RECIPE, defaced.Defaced.id(name)));
		*///?} else {
		return player.getRecipeBook().contains(defaced.Defaced.id(name));
		//?}
	}

	static void select(Player player, int slot) {
		//? if >=26 {
		/*player.getInventory().setSelectedSlot(slot);
		*///?} else {
		player.getInventory().selected = slot;
		//?}
	}

	/** Newer versions ignore whatever a player does until their game has finished loading. */
	static boolean takesOrders(Minecraft client) {
		//? if >=26 {
		/*var server = client.getSingleplayerServer();
		var player = server == null ? null : server.getPlayerList().getPlayer(client.player.getUUID());
		return server == null || player != null && player.connection.hasClientLoaded();
		*///?} else {
		return true;
		//?}
	}

	// ---- the screen ----

	static void hideGui(Minecraft client, boolean hide) {
		//? if >=26.4 {
		/*if (client.gui.hud.isHidden() != hide) {
			client.gui.hud.toggle();
		}
		*///?} else {
		client.options.hideGui = hide;
		//?}
	}

	static boolean hasDrawnEverything(Minecraft client) {
		return client.levelRenderer./*? if >=1.21 {*/hasRenderedAllSections/*?} else {*//*hasRenderedAllChunks*//*?}*/();
	}

	/** The name of the picture that crumbs of this item have. For a Peeler with a mob's face, that is the face. */
	static String picture(Minecraft client, ItemStack stack) {
		//? if >=26 {
		/*var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
		client.getItemModelResolver().updateForLiving(state, stack, net.minecraft.world.item.ItemDisplayContext.GUI, client.player);
		var material = state.pickParticleMaterial(net.minecraft.util.RandomSource.create());
		return material == null ? "nothing" : material.sprite().contents().name().toString();
		*///?} else {
		return client.getItemRenderer().getModel(stack, client.level, client.player, 0).getParticleIcon().contents().name().toString();
		//?}
	}

	/** Red is in the lowest 8 bits, then green, then blue. */
	static int pixel(NativeImage image, int x, int y) {
		//? if >=26 {
		/*return net.minecraft.util.ARGB.toABGR(image.getPixel(x, y));
		*///?} else {
		return image.getPixelRGBA(x, y);
		//?}
	}
}
