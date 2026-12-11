package com.improvedchat.chatbox.resize;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.VarClientID;
import org.junit.Test;
import static org.mockito.Mockito.*;

public class ChatScrollStartupTest
{
	@Test
	public void waitsForLoginBeforeReadingChatVariables()
	{
		Client client = mock(Client.class);
		ChatScrollRetainer retainer = new ChatScrollRetainer(client, null, null);
		when(client.getGameState()).thenReturn(GameState.STARTING);
		when(client.getVarcIntValue(VarClientID.CHAT_VIEW)).thenThrow(new NullPointerException());
		retainer.sync();
		verify(client, never()).getVarcIntValue(anyInt());
		doReturn(0).when(client).getVarcIntValue(VarClientID.CHAT_VIEW);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		retainer.sync();
		verify(client).getVarcIntValue(VarClientID.CHAT_VIEW);
	}
}
