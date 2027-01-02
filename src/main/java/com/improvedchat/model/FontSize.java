package com.improvedchat.model;

public final class FontSize
{
	public static final int MIN = 8, MAX = 48, DEFAULT = 16;
	private static final FontSize[] SIZES = new FontSize[MAX + 1];

	static
	{
		for (int i = MIN; i <= MAX; i++)
			SIZES[i] = new FontSize(i);
	}

	public static final FontSize REGULAR = pixels(DEFAULT);
	public static final FontSize LARGE = pixels(20);
	public static final FontSize EXTRA_LARGE = pixels(24);
	// The original Small preset uses a distinct RuneScape face and smaller icons.
	public static final FontSize SMALL = new FontSize(12);

	private final int pixels;

	private FontSize(int pixels)
	{
		this.pixels = pixels;
	}

	public static FontSize pixels(int value)
	{
		return SIZES[Math.max(MIN, Math.min(MAX, value))];
	}

	public static FontSize saved(String preset, int size)
	{
		if (size > 0)
			return pixels(size);
		if ("SMALL".equals(preset))
			return SMALL;
		if ("LARGE".equals(preset))
			return LARGE;
		if ("EXTRA_LARGE".equals(preset))
			return EXTRA_LARGE;
		return REGULAR;
	}

	public int getPixels(String family)
	{
		return this == SMALL && "RuneScape".equalsIgnoreCase(family) ? DEFAULT : pixels;
	}

	public float getScale()
	{
		return pixels / (float) DEFAULT;
	}

	public static FontSize[] values()
	{
		return new FontSize[] { REGULAR, SMALL, LARGE, EXTRA_LARGE };
	}

	@Override
	public String toString()
	{
		return this == SMALL ? "Small" : pixels + " px";
	}
}
