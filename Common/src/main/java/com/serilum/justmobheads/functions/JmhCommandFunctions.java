package com.serilum.justmobheads.functions;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.serilum.justmobheads.util.HeadData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;

public class JmhCommandFunctions {
	public static final SuggestionProvider<CommandSourceStack> mobHeadSuggestions = SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(
		HeadData.headTextureData.keySet(), builder,
		value -> value,
		value -> Component.literal(value)
	));
}
