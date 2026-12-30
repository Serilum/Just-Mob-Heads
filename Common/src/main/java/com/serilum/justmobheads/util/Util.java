package com.serilum.justmobheads.util;

import com.natamus.collective.functions.DataFunctions;
import com.natamus.collective.objects.ExtraMobDrop;
import com.serilum.justmobheads.config.ConfigHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class Util {
	private static final String dirpath = DataFunctions.getConfigDirectory() + File.separator + "justmobheads";
	private static final File dir = new File(dirpath);
	private static final File file = new File(dirpath + File.separator + "headchances.txt");
	private static final List<String> headsOfSpecialMobs = Arrays.asList("charged_creeper", "jeb_sheep", "toast_rabbit", "killer_rabbit");

	public static List<ExtraMobDrop> getExtraMobDrops(EntityType<?> entityType) {
		List<ExtraMobDrop> extraMobDrops = new ArrayList<>();
		if (!ConfigHandler.showHeadsInLootViewers) {
			return extraMobDrops;
		}

		for (String headName : getHeadNames(entityType)) {
			double dropChance = getHeadDropChance(headName);
			if (dropChance > 0) {
				extraMobDrops.add(new ExtraMobDrop(getDroppedHead(headName), dropChance));
			}
		}

		return extraMobDrops;
	}

	public static List<String> getHeadNames(EntityType<?> entityType) {
		List<String> headNames = new ArrayList<>();
		String mobName = EntityType.getKey(entityType).getPath();
		if (isStandardHead(mobName)) {
			if (ConfigHandler.enableStandardHeads) {
				headNames.add(mobName);
			}

			return headNames;
		}

		for (String headName : HeadData.headTextureData.keySet()) {
			if (!headsOfSpecialMobs.contains(headName) && getMobNameOfHead(headName).equals(mobName)) {
				headNames.add(headName);
			}
		}
		Collections.sort(headNames);

		return headNames;
	}

	public static String getMobNameOfHead(String headName) {
		if (isVillagerProfession(headName)) {
			return "villager";
		}
		if (headName.startsWith("zombie_") && isVillagerProfession(headName.substring("zombie_".length()))) {
			return "zombie_villager";
		}

		String mobName = headName;
		while (mobName.contains("_") && !BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.withDefaultNamespace(mobName))) {
			mobName = mobName.substring(mobName.indexOf("_") + 1);
		}

		return mobName;
	}

	public static boolean isVillagerProfession(String name) {
		return BuiltInRegistries.VILLAGER_PROFESSION.containsKey(ResourceLocation.withDefaultNamespace(name));
	}

	public static boolean isStandardHead(String mobName) {
		return mobName.equals("creeper") || mobName.equals("zombie") || mobName.equals("skeleton");
	}

	public static double getHeadDropChance(String mobName) {
		if (!ConfigHandler.mobSpecificDropChances) {
			return ConfigHandler.overallDropChance;
		}

		if (HeadData.headChances.containsKey(mobName)) {
			return HeadData.headChances.get(mobName);
		}

		if (isStandardHead(mobName)) {
			return ConfigHandler.creeperSkeletonZombieDropChance;
		}

		return ConfigHandler.overallDropChance;
	}

	public static ItemStack getDroppedHead(String mobName) {
		if (isStandardHead(mobName)) {
			return MobHeads.getStandardHead(MobHeads.capitalizeFirst(mobName) + " Head");
		}

		return MobHeads.getMobHead(mobName, 1);
	}

	public static boolean generateChanceConfig(Map<String, Double> defaultchances) throws IOException {
		HeadData.headChances = new HashMap<String, Double>();
		
		PrintWriter writer;
		if (!dir.isDirectory() || !file.isFile()) {
			boolean ignored = dir.mkdirs();
			writer = new PrintWriter(dirpath + File.separator + "headchances.txt", StandardCharsets.UTF_8);
		}
		else {
			String content = new String(Files.readAllBytes(Paths.get(dirpath + File.separator + "headchances.txt")));
			String[] cspl = content.replaceAll("\n", "").split(",");
			for (String line : cspl) {
				String[] linespl = line.replace("\"", "").replaceAll(" ", "").trim().split(":");
				if (linespl.length < 2) {
					continue;
				}
				
				String mobname = linespl[0];
				double chancevalue;
				try {
					chancevalue = Double.parseDouble(linespl[1]);
				}
				catch (NumberFormatException ex) {
					continue;
				}
				
				HeadData.headChances.put(mobname, chancevalue);
			}
			
			List<String> appendkeys = new ArrayList<String>();
			
			List<String> defaultkeys = new ArrayList<String>(defaultchances.keySet());
			Collections.sort(defaultkeys);
			for (String mobname : defaultkeys) {
				if (!HeadData.headChances.containsKey(mobname)) {
					appendkeys.add(mobname);
				}
			}
			
			if (appendkeys.size() > 0) {
				writer = new PrintWriter(new BufferedWriter(new FileWriter(dirpath + File.separator + "headchances.txt", true)));
				
				Collections.sort(appendkeys);
				for (String mobname : appendkeys) {
					Double chancevalue = defaultchances.get(mobname);
					
					writer.println('"' + mobname + '"' + " : " + chancevalue + ",");
					HeadData.headChances.put(mobname, chancevalue);
				}
				
				writer.close();
			}
			
			return true;
		}
		
		if (writer != null) {
			List<String> defaultkeys = new ArrayList<String>(defaultchances.keySet());
			Collections.sort(defaultkeys);
			for (String mobname : defaultkeys) {
				Double chancevalue = defaultchances.get(mobname);
				
				writer.println('"' + mobname + '"' + " : " + chancevalue + ",");
				HeadData.headChances.put(mobname, chancevalue);
			}
			
			writer.close();
		}
		
		return false;
	}

	public static String getHeadChances() {
		List<String> headChances = new ArrayList<>();
		for (String line : getHeadChancesFileText().replaceAll("\n", "").split(",")) {
			String[] lineParts = line.replace("\"", "").replaceAll(" ", "").trim().split(":");
			if (lineParts.length < 2 || !isChance(lineParts[1]) || !HeadData.defaultHeadChances.containsKey(lineParts[0])) {
				continue;
			}

			headChances.add("minecraft:" + lineParts[0] + "=" + lineParts[1]);
		}
		return String.join(",", headChances);
	}

	public static String getDefaultHeadChances() {
		List<String> headChances = new ArrayList<>();
		for (String headName : HeadData.defaultHeadChances.keySet()) {
			headChances.add("minecraft:" + headName + "=" + HeadData.defaultHeadChances.get(headName));
		}
		return String.join(",", headChances);
	}

	public static void setHeadChances(String headChancesText) {
		List<String> lines = new ArrayList<>();
		for (String entry : headChancesText.split(",")) {
			String[] entryParts = entry.split("=");
			if (entryParts.length != 2 || !isChance(entryParts[1].strip())) {
				continue;
			}

			lines.add('"' + getHeadName(entryParts[0].strip()) + '"' + " : " + entryParts[1].strip() + ",");
		}

		try {
			PrintWriter writer = new PrintWriter(file, StandardCharsets.UTF_8);
			for (String line : lines) {
				writer.println(line);
			}
			writer.close();

			generateChanceConfig(HeadData.defaultHeadChances);
		}
		catch (IOException ignored) { }
	}

	private static String getHeadName(String headId) {
		if (headId.startsWith("minecraft:")) {
			return headId.substring("minecraft:".length());
		}
		return headId;
	}

	private static boolean isChance(String text) {
		try {
			Double.parseDouble(text);
			return true;
		}
		catch (NumberFormatException ignored) {
			return false;
		}
	}

	private static String getHeadChancesFileText() {
		try {
			return new String(Files.readAllBytes(file.toPath()));
		}
		catch (IOException ignored) {
			return "";
		}
	}
}
