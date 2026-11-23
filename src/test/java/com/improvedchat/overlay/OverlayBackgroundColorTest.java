package com.improvedchat.overlay;

import java.awt.Color;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class OverlayBackgroundColorTest
{
	@Test
	public void newOverlaysInheritRuneLiteWithoutEnablingHiddenBackgrounds()
	{
		OverlayConfig config = OverlayConfig.createDefault("Example", Collections.emptySet(), false);
		assertTrue(config.isUseRuneLiteBackground());
		assertEquals(0, config.getRenderBackgroundColour(Color.BLUE).getAlpha());
		config.setBackgroundEnabled(true);
		assertEquals(Color.BLUE, config.getRenderBackgroundColour(Color.BLUE));
		assertEquals(Color.GREEN, config.getRenderBackgroundColour(Color.GREEN));
		config.setBackgroundEnabled(false);
		assertEquals(0, config.getRenderBackgroundColour(Color.GREEN).getAlpha());
	}

	@Test
	public void legacyAndCustomBackgroundsRetainTheirSavedColor()
	{
		OverlayConfig config = new OverlayConfig();
		Color saved = new Color(80, 40, 20, 100);
		config.setBackgroundColour(saved);
		assertEquals(saved, config.getRenderBackgroundColour(Color.BLUE));
		config.setUseRuneLiteBackground(true);
		assertEquals(Color.BLUE, config.getRenderBackgroundColour(Color.BLUE));
		config.setUseRuneLiteBackground(false);
		assertEquals(saved, config.getRenderBackgroundColour(Color.BLUE));
	}
}
