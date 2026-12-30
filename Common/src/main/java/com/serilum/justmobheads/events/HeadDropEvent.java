package com.serilum.justmobheads.events;

import com.mojang.authlib.GameProfile;
import com.natamus.collective.functions.MessageFunctions;
import com.serilum.justmobheads.config.ConfigHandler;
import com.serilum.justmobheads.util.HeadData;
import com.serilum.justmobheads.util.MobHeads;
import com.serilum.justmobheads.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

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
			int looting = EnchantmentHelper.getEnchantmentLevel(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOOTING), (LivingEntity)source);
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

		if (itemStack.has(DataComponents.CUSTOM_NAME)) {
			if (!itemStack.has(DataComponents.NOTE_BLOCK_SOUND)) {
				String headName = itemStack.get(DataComponents.CUSTOM_NAME).getString();
				String dataHeadName = headName.replace(" Head", "").toLowerCase().replace(" ", "_");
				if (HeadData.headNoteBlockSounds.containsKey(dataHeadName)) {
					itemStack.set(DataComponents.NOTE_BLOCK_SOUND, ResourceLocation.parse(HeadData.headNoteBlockSounds.get(dataHeadName)));
				}
			}

			return;
		}

		ResolvableProfile resolvableProfile = itemStack.get(DataComponents.PROFILE);
		if (resolvableProfile == null) {
			return;
		}

		GameProfile gameProfile = resolvableProfile.gameProfile();
		if (gameProfile == null) {
			return;
		}

		String headName = gameProfile.getName();
		if (headName == null) {
			return;
		}

		if (headName.isEmpty()) {
			return;
		}

		if (!HeadData.headTextureData.containsKey(headName.toLowerCase().replace(" ", "_"))) {
			return;
		}

		itemStack.set(DataComponents.CUSTOM_NAME, MessageFunctions.getTranslatableComponent("collective.justmobheads.gui.head", MobHeads.capitalizeFirst(headName.replace("_", " "))));
	}
}
