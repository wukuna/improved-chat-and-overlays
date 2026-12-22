package com.improvedchat.input;

import com.improvedchat.ImprovedChatConfig;
import com.improvedchat.model.MessageCategory;
import com.improvedchat.model.OverlayMessage;
import java.util.Set;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.clan.ClanID;

public enum ChatInputMode
{
	PUBLIC("Public", 0, MessageCategory.PUBLIC_CHAT),
	CLAN("Clan", 2, MessageCategory.CLAN_CHAT),
	CHANNEL("Channel", 1, MessageCategory.FRIENDS_CHAT),
	GIM("GIM", 4, MessageCategory.GIM_CLAN_CHAT);

	private static final ChatInputMode[] MODES = values();

	public final String label;
	public final int value;
	public final Set<ChatMessageType> types;

	ChatInputMode(String label, int value, MessageCategory category)
	{
		this.label = label;
		this.value = value;
		types = Set.copyOf(category.getTypes());
	}

	static ChatInputMode forInput(int value)
	{
		for (ChatInputMode mode : MODES)
			if (mode.value == value)
				return mode;
		return null;
	}

	static ChatInputMode forMessage(OverlayMessage message)
	{
		if (message.getType() == null)
			return null;
		for (ChatInputMode mode : MODES)
			if (mode.types.contains(message.getType()))
				return mode;
		return null;
	}

	public boolean selected(ImprovedChatConfig config)
	{
		switch (this)
		{
			case PUBLIC:
				return config.inputDockPublic();
			case CLAN:
				return config.inputDockClan();
			case CHANNEL:
				return config.inputDockChannel();
			default:
				return config.inputDockGim();
		}
	}

	public boolean available(Client client)
	{
		switch (this)
		{
			case CLAN:
				return client.getClanChannel(ClanID.CLAN) != null;
			case CHANNEL:
				return client.getFriendsChatManager() != null;
			case GIM:
				return client.getClanChannel(ClanID.GROUP_IRONMAN) != null;
			default:
				return true;
		}
	}
}
