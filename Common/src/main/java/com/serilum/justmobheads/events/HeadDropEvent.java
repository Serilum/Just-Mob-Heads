package com.serilum.justmobheads.events;

import com.mojang.authlib.GameProfile;
import com.natamus.collective.functions.MessageFunctions;
import com.natamus.collective.functions.StringFunctions;
import com.serilum.justmobheads.config.ConfigHandler;
import com.serilum.justmobheads.util.HeadData;
import com.serilum.justmobheads.util.MobHeads;
import com.serilum.justmobheads.util.Util;
import joptsimple.internal.Strings;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlayerHeadItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class HeadDropEvent {	
	public static void mobItemDrop(Level level, Entity entity, DamageSource damageSource) {
		if (level.isClientSide) {
			return;
		}
		
		if (ConfigHandler.onlyDropHeadsByChargedCreeper || ConfigHandler.onlyDropHeadsByPlayerKill) {
			Entity sourceentity = damageSource.getDirectEntity();
			if (ConfigHandler.onlyDropHeadsByChargedCreeper) {
				if (sourceentity instanceof Creeper) {
					Creeper creeper = (Creeper)sourceentity;
					if (!creeper.isPowered()) {
						return;
					}
				}
				else {
					return;
				}
			}
			else if (ConfigHandler.onlyDropHeadsByPlayerKill) {
				if (!(sourceentity instanceof Player)) {
					return;
				}
			}
		}
		
		if (ConfigHandler.onlyAdultMobsDropTheirHead) {
			if (entity instanceof TamableAnimal) {
				TamableAnimal te = (TamableAnimal)entity;
				if (te.isBaby()) {
					return;
				}
			}
		}
		
		String mobName = MobHeads.getName(entity);
		if (mobName.isEmpty()) {
			return;
		}

		double extraChance = 0;
		Entity source = damageSource.getEntity();
		if (ConfigHandler.enableLootingEnchant && source instanceof Player) {
			int looting = EnchantmentHelper.getMobLooting((LivingEntity)source);
			if (looting > 0) {
				extraChance = 0.025 + (looting/100F);
			}
		}
		
		if (Util.isStandardHead(mobName) && !ConfigHandler.enableStandardHeads) {
			return;
		}

		double chance = Util.getHeadDropChance(mobName);
		if (chance <= 0) {
			return;
		}

		if (Math.random() > chance + extraChance) {
			return;
		}

		ItemStack headStack = Util.getDroppedHead(mobName);
		if (headStack == null) {
			return;
		}

		BlockPos pos = entity.blockPosition();
		level.addFreshEntity(new ItemEntity(level, pos.getX(), pos.getY()+1, pos.getZ(), headStack));
	}
	
	public static void onItemPickup(Level level, Player player, ItemStack itemStack) {
		if (level.isClientSide) {
			return;
		}

		Item item = itemStack.getItem();
		if (!(item instanceof PlayerHeadItem)) {
			return;
		}

		String headName = "";
		CompoundTag compoundTagItemStack = itemStack.getTag();
		if (compoundTagItemStack == null) {
			return;
		}

		if (compoundTagItemStack.contains("SkullOwner", 8)) {
			headName = compoundTagItemStack.getString("SkullOwner");
		} else if (compoundTagItemStack.contains("SkullOwner", 10)) {
			CompoundTag compoundTagSkullOwner = compoundTagItemStack.getCompound("SkullOwner");
			if (compoundTagSkullOwner.contains("Name", 8)) {
				headName = compoundTagSkullOwner.getString("Name");
			}
		}

		if (headName.isEmpty()) {
			return;
		}

		String dataHeadName = headName.toLowerCase().replace(" ", "_");
		if (!HeadData.headTextureData.containsKey(dataHeadName)) {
			return;
		}

		if (!compoundTagItemStack.contains("note_block_sound")) {
			if (HeadData.headNoteBlockSounds.containsKey(dataHeadName)) {
				compoundTagItemStack.putString("note_block_sound", HeadData.headNoteBlockSounds.get(dataHeadName));
			}
		}

		itemStack.setHoverName(MessageFunctions.getTranslatableComponent("collective.justmobheads.gui.head", StringFunctions.capitalizeEveryWord(headName.replace("_", " "))));
	}

	// Legacy code for previously generated mob heads. Might be removed in the future.
	public static boolean onPlayerHeadBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		Block block = state.getBlock();
		if (block instanceof SkullBlock || block instanceof WallSkullBlock) {
			if (player.isCreative()) {
				return true;
			}

			BlockEntity targetBlockEntity = level.getBlockEntity(pos);
			if (!(targetBlockEntity instanceof SkullBlockEntity)) {
				return true;
			}

			SkullBlockEntity sbe = (SkullBlockEntity)targetBlockEntity;
			if (sbe == null) {
				return true;
			}

			String headName = "";
			CompoundTag compoundTagItemStack = targetBlockEntity.getUpdateTag();
			if (compoundTagItemStack.contains("SkullOwner", 8)) {
				headName = compoundTagItemStack.getString("SkullOwner");
			} else if (compoundTagItemStack.contains("SkullOwner", 10)) {
				CompoundTag compoundTagSkullOwner = compoundTagItemStack.getCompound("SkullOwner");
				if (compoundTagSkullOwner.contains("Name", 8)) {
					headName = compoundTagSkullOwner.getString("Name");
				}
			}

			if (!headName.isEmpty()) {
				return true;
			}

			GameProfile profile = sbe.getOwnerProfile();
			if (profile == null) {
				return true;
			}

			if (!Strings.isNullOrEmpty(profile.getName())) {
				return true;
			}

			UUID uuid = profile.getId();
			if (uuid == null) {
				return true;
			}

			String headid = uuid.toString();

			String correctheadname = "";
			for (String headname : HeadData.headTextureData.keySet()) {
				String headnameid = HeadData.headTextureData.get(headname).getFirst();
				if (headid.equals(headnameid)) {
					correctheadname = headname;
					break;
				}
			}

			ItemStack named_headstack = MobHeads.getMobHead(correctheadname, 1);
			if (named_headstack != null ) {
				level.destroyBlock(pos, false);

				level.addFreshEntity(new ItemEntity(level, pos.getX(), pos.getY()+0.5, pos.getZ(), named_headstack));
				return false;
			}
		}

		return true;
	}
}
