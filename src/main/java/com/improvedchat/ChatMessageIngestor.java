package com.improvedchat;

import com.improvedchat.model.MessageMergeRule;
import com.improvedchat.model.MessageNodeIdentity;
import com.improvedchat.model.OverlayMessage;
import com.improvedchat.overlay.OverlayMessageStore;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.ChatMessageType;
import net.runelite.api.MessageNode;
import net.runelite.api.events.ChatMessage;

final class ChatMessageIngestor
{
	private static final int MAX_POOL_SIZE = 5000;

	private static final Pattern BOSS_KC_PATTERN = Pattern.compile("Your .+ count is:");
	private static final MessageMergeRule[] MESSAGE_MERGE_RULES = {
			new MessageMergeRule("You eat", "It heals some health.", true),
			new MessageMergeRule("You drink", Pattern.compile("You have [0-9].*")),
			new MessageMergeRule("You drink", "You have finished your potion.", true),
			new MessageMergeRule("You are now a guest of", "To talk, start each", false),

	};

	private static final Set<ChatMessageType> SENDER_TYPES = EnumSet.of(ChatMessageType.PRIVATECHAT,
			ChatMessageType.PRIVATECHATOUT, ChatMessageType.MODPRIVATECHAT, ChatMessageType.PUBLICCHAT,
			ChatMessageType.MODCHAT, ChatMessageType.AUTOTYPER, ChatMessageType.MODAUTOTYPER,
			ChatMessageType.FRIENDSCHAT, ChatMessageType.CLAN_CHAT, ChatMessageType.CLAN_GUEST_CHAT,
			ChatMessageType.CLAN_GIM_CHAT);

	private static final Set<ChatMessageType> EMOJI_WATCHED_TYPES = EnumSet.of(ChatMessageType.PUBLICCHAT,
			ChatMessageType.MODCHAT, ChatMessageType.FRIENDSCHAT, ChatMessageType.CLAN_CHAT,
			ChatMessageType.CLAN_GUEST_CHAT, ChatMessageType.CLAN_GIM_CHAT, ChatMessageType.PRIVATECHAT,
			ChatMessageType.PRIVATECHATOUT, ChatMessageType.MODPRIVATECHAT);

	private static final Set<ChatMessageType> ALL_SUPPORTED_TYPES = EnumSet.of(

			ChatMessageType.GAMEMESSAGE, ChatMessageType.SPAM, ChatMessageType.CONSOLE, ChatMessageType.WELCOME,
			ChatMessageType.BROADCAST, ChatMessageType.DIDYOUKNOW, ChatMessageType.ENGINE, ChatMessageType.UNKNOWN,
			ChatMessageType.LEVELUPMESSAGE, ChatMessageType.NPC_SAY, ChatMessageType.MESBOX,
			ChatMessageType.PLAYERRELATED, ChatMessageType.TENSECTIMEOUT, ChatMessageType.SNAPSHOTFEEDBACK,
			ChatMessageType.FRIENDNOTIFICATION, ChatMessageType.FRIENDSCHATNOTIFICATION,
			ChatMessageType.IGNORENOTIFICATION, ChatMessageType.ITEM_EXAMINE, ChatMessageType.NPC_EXAMINE,
			ChatMessageType.OBJECT_EXAMINE, ChatMessageType.CLAN_MESSAGE, ChatMessageType.CLAN_GUEST_MESSAGE,
			ChatMessageType.CLAN_GIM_MESSAGE, ChatMessageType.CLAN_CREATION_INVITATION,

			ChatMessageType.TRADE, ChatMessageType.TRADE_SENT, ChatMessageType.TRADEREQ, ChatMessageType.CHALREQ_TRADE,
			ChatMessageType.CHALREQ_FRIENDSCHAT,

			ChatMessageType.PUBLICCHAT, ChatMessageType.MODCHAT, ChatMessageType.AUTOTYPER,
			ChatMessageType.MODAUTOTYPER,

			ChatMessageType.FRIENDSCHAT,

			ChatMessageType.CLAN_CHAT, ChatMessageType.CLAN_GUEST_CHAT, ChatMessageType.CLAN_GIM_CHAT,
			ChatMessageType.CHALREQ_CLANCHAT,

			ChatMessageType.PRIVATECHAT, ChatMessageType.PRIVATECHATOUT, ChatMessageType.MODPRIVATECHAT,
			ChatMessageType.LOGINLOGOUTNOTIFICATION);

	private final List<PendingMessageUpdate> pendingUpdates = new ArrayList<>();

	private static final int COMMAND_UPDATE_TICKS = 10;
	private static final Function<MessageNode, String> COMMAND_VALUE = MessageNode::getRuneLiteFormatMessage;

	private static final int EMOJI_UPDATE_TICKS = 1;
	private static final Function<MessageNode, String> EMOJI_VALUE = node ->
	{
		String value = node.getValue();
		return value == null ? null : value.trim();
	};

	private final OverlayMessageStore messages;
	private final Map<String, Long> clearedThrough;

	ChatMessageIngestor(OverlayMessageStore messages, Map<String, Long> clearedThrough)
	{
		this.messages = messages;
		this.clearedThrough = clearedThrough;
	}

	void clearPending()
	{
		pendingUpdates.clear();
	}

	static class PendingMessageUpdate
	{
		final OverlayMessage widgetMessage;
		final MessageNode messageNode;
		final MessageNodeIdentity messageIdentity;
		final Function<MessageNode, String> valueAccessor;
		final String originalText;
		int ticksRemaining;

		PendingMessageUpdate(OverlayMessage widgetMessage, MessageNode messageNode,
				Function<MessageNode, String> valueAccessor, String originalText, int ticksRemaining)
		{
			this.widgetMessage = widgetMessage;
			this.messageNode = messageNode;
			this.messageIdentity = MessageNodeIdentity.capture(messageNode);
			this.valueAccessor = valueAccessor;
			this.originalText = originalText;
			this.ticksRemaining = ticksRemaining;
		}

		boolean stillRepresentsOriginalMessage()
		{
			return messageIdentity != null && messageIdentity.matches(messageNode);
		}
	}

	void accept(ChatMessage event, Client client, java.util.function.BooleanSupplier emojiEnabled,
			java.util.function.Consumer<OverlayMessage> notify)
	{
		ChatMessageType type = event.getType();

		if (!ALL_SUPPORTED_TYPES.contains(type))
		{
			return;
		}

		if (type == ChatMessageType.LOGINLOGOUTNOTIFICATION)
		{
			int permanent = client.getVarbitValue(net.runelite.api.gameval.VarbitID.LOGINLOGOUT_PERMANENT);
			int setting = permanent != 0 ? permanent
					: client.getVarbitValue(net.runelite.api.gameval.VarbitID.LOGINLOGOUT_SETTING);
			if (setting == 2)
				return;
		}
		String message = event.getMessage();
		if (message == null || message.trim().isEmpty())
		{
			return;
		}
		message = message.trim();

		if (!SENDER_TYPES.contains(type) && type != ChatMessageType.LOGINLOGOUTNOTIFICATION
				&& message.indexOf('@') >= 0)
		{
			String expanded = client.macroExpand(message);
			if (expanded != null && !expanded.isEmpty())
			{
				message = expanded;
			}
		}

		MessageNode messageNode = event.getMessageNode();

		boolean emojiWatched = EMOJI_WATCHED_TYPES.contains(type) && !message.startsWith("!")
				&& emojiEnabled.getAsBoolean();
		if (emojiWatched && messageNode != null)
		{
			String nodeValue = messageNode.getValue();
			if (nodeValue != null && !nodeValue.trim().isEmpty())
			{
				message = nodeValue.trim();
			}
		}

		message = ChatDisplayText.normalize(type, message);
		if (message.trim().isEmpty())
			return;

		String sender = cleanSender(event.getName());
		String channelName = cleanSender(event.getSender());
		boolean isOutgoing = type == ChatMessageType.PRIVATECHATOUT;
		boolean isBossKc = BOSS_KC_PATTERN.matcher(message).find();

		if (!SENDER_TYPES.contains(type) && type != ChatMessageType.LOGINLOGOUTNOTIFICATION)
		{
			for (MessageMergeRule rule : MESSAGE_MERGE_RULES)
			{
				if (rule.matchesPreviousPrefix(message))
				{
					message = message.replace("<br>", " ");
					break;
				}
			}

			if (!messages.isEmpty())
			{
				OverlayMessage lastMsg = messages.get(messages.size() - 1);
				String merged = tryMergeMessages(lastMsg.getMessage(), message);
				if (merged != null && lastMsg.getType() == type
						&& clearedThrough.values().stream().noneMatch(boundary -> boundary >= lastMsg.getSequence()))
				{
					OverlayMessage mergedMsg = OverlayMessage.gameMessage(merged, System.currentTimeMillis(),
							lastMsg.getType(), lastMsg.isBossKc());
					messages.set(messages.size() - 1, mergedMsg);
					notify.accept(mergedMsg);
					return;
				}
			}
		}

		OverlayMessage newMsg;
		if (type == ChatMessageType.LOGINLOGOUTNOTIFICATION)
		{
			int maxFade = 5;
			newMsg = OverlayMessage.loginNotification(sender != null ? sender : "System", message,
					System.currentTimeMillis(), maxFade);
		}
		else if (SENDER_TYPES.contains(type))
		{
			newMsg = OverlayMessage.senderMessage(sender != null ? sender : "Unknown", channelName, message,
					System.currentTimeMillis(), type, isOutgoing);
		}
		else
		{
			newMsg = OverlayMessage.gameMessage(message, System.currentTimeMillis(), type, isBossKc);
		}

		messages.add(newMsg);
		notify.accept(newMsg);

		while (messages.size() > MAX_POOL_SIZE)
		{
			messages.remove(0);
		}

		if (messageNode != null && message.startsWith("!"))
		{
			pendingUpdates
					.add(new PendingMessageUpdate(newMsg, messageNode, COMMAND_VALUE, message, COMMAND_UPDATE_TICKS));
		}
		else if (emojiWatched && messageNode != null)
		{
			pendingUpdates.add(new PendingMessageUpdate(newMsg, messageNode, EMOJI_VALUE, message, EMOJI_UPDATE_TICKS));
		}
	}

	void reconcilePendingUpdates()
	{
		for (int i = pendingUpdates.size() - 1; i >= 0; i--)
		{
			PendingMessageUpdate pending = pendingUpdates.get(i);
			pending.ticksRemaining--;

			if (!pending.stillRepresentsOriginalMessage())
			{
				pendingUpdates.remove(i);
				continue;
			}

			String currentValue = pending.valueAccessor.apply(pending.messageNode);
			if (currentValue != null && !currentValue.equals(pending.originalText))
			{
				rebuildPooledMessage(pending.widgetMessage, currentValue);
				pendingUpdates.remove(i);
			}
			else if (pending.ticksRemaining <= 0)
			{
				pendingUpdates.remove(i);
			}
		}
	}

	private void rebuildPooledMessage(OverlayMessage old, String newBody)
	{
		int idx = messages.indexOf(old);
		if (idx < 0)
		{
			return;
		}
		messages.set(idx, old.withBody(ChatDisplayText.normalize(old.getType(), newBody)));
	}

	private String cleanSender(String name)
	{
		if (name == null)
		{
			return null;
		}
		return name.replace('\u00A0', ' ').trim();
	}

	private String tryMergeMessages(String previousMessage, String newMessage)
	{
		for (MessageMergeRule rule : MESSAGE_MERGE_RULES)
		{
			if (rule.matches(previousMessage, newMessage))
			{
				return rule.merge(previousMessage, newMessage);
			}
		}
		return null;
	}
}
