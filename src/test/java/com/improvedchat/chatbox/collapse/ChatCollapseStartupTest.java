package com.improvedchat.chatbox.collapse;

import com.improvedchat.ImprovedChatConfig;
import com.improvedchat.chatbox.opacity.ChatboxOpacityModule;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.gameval.VarClientID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.input.KeyManager;
import org.junit.Test;
import static org.mockito.Mockito.*;

public class ChatCollapseStartupTest
{
	@Test
	public void startupWaitsForLoginBeforeReadingChatVariables() throws Exception
	{
		Client client = mock(Client.class);
		ClientThread thread = mock(ClientThread.class);
		ImprovedChatConfig config = mock(ImprovedChatConfig.class);
		ChatCollapseModule module = new ChatCollapseModule();
		List<Runnable> pending = new ArrayList<>();
		doAnswer(call -> pending.add(call.getArgument(0))).when(thread).invokeLater(any(Runnable.class));
		when(config.enableCollapsibleChat()).thenReturn(true);
		when(client.getGameState()).thenReturn(GameState.STARTING);
		when(client.getVarcIntValue(VarClientID.CHAT_VIEW)).thenThrow(new NullPointerException());
		inject(module, "client", client);
		inject(module, "clientThread", thread);
		inject(module, "config", config);
		inject(module, "eventBus", new EventBus());
		inject(module, "keyManager", mock(KeyManager.class));
		inject(module, "widgetManager", mock(ChatWidgetManager.class));
		inject(module, "chatboxOpacityModule", new ChatboxOpacityModule());
		module.startUp();
		pending.forEach(Runnable::run);
		module.onBeforeRender(new BeforeRender());
		verify(client, never()).getVarcIntValue(anyInt());
		doReturn(0).when(client).getVarcIntValue(VarClientID.CHAT_VIEW);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		module.onBeforeRender(new BeforeRender());
		verify(client).getVarcIntValue(VarClientID.CHAT_VIEW);
	}

	private static void inject(Object target, String name, Object value) throws Exception
	{
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		field.set(target, value);
	}
}
