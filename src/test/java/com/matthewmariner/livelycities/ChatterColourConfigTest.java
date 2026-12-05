package com.matthewmariner.livelycities;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The chatter colour dropdown as it sits in the config: its key, its place on the
 * screen, and the keys it must not disturb.
 *
 * <p>The config source is read as text rather than reflected on, for the reason
 * {@code RegionDataLoaderTest.visibleConfigKeys} gives: reflection is not used in this
 * project, shipped or not.
 */
public class ChatterColourConfigTest
{
	private static final String SOURCE_PATH =
		"src/main/java/com/matthewmariner/livelycities/LivelyCitiesConfig.java";

	/** Every key that existed before this setting did. None may be renamed or removed. */
	private static final List<String> EXISTING_KEYS = Arrays.asList(
		"cullRadius", "crowdDensity", "cameos", "overheadText", "remarkIntervalTicks",
		"remarkDwellTicks", "chatterRadius", "maxConcurrentRemarks",
		"cityAlKharid", "cityArdougne", "cityCatherby", "cityDraynor", "cityEdgeville",
		"cityFalador", "cityGrandExchange", "cityLumbridge", "cityVarrock",
		CitizenOverrides.UNHIDE_ALL_KEY, CitizenOverrides.UNMUTE_ALL_KEY,
		CitizenOverrides.HIDDEN_KEY, CitizenOverrides.MUTED_KEY);

	@Test
	public void theKeyIsNewAndNoExistingKeyWentAway() throws IOException
	{
		List<String> keys = keyNames();

		assertEquals("keyNames are unique: " + keys, new HashSet<>(keys).size(), keys.size());
		assertEquals("exactly one chatterColour key", 1, Collections.frequency(keys, "chatterColour"));
		assertFalse("not a reused existing key", EXISTING_KEYS.contains("chatterColour"));
		for (String existing : EXISTING_KEYS)
		{
			assertTrue("'" + existing + "' must still be declared: " + keys, keys.contains(existing));
		}
	}

	@Test
	public void theDropdownIsTheFirstItemOfTheChatterSection() throws IOException
	{
		String source = source();
		int at = source.indexOf("keyName = \"chatterColour\"");
		assertTrue(at >= 0);
		String annotation = source.substring(at, source.indexOf("default ChatterColour chatterColour()", at));

		assertTrue("in the chatter section: " + annotation, annotation.contains("section = chatterSection"));
		Matcher position = Pattern.compile("position\\s*=\\s*(\\d+)").matcher(annotation);
		assertTrue(position.find());
		int mine = Integer.parseInt(position.group(1));

		// Every item of the section, mine included: mine is the lowest and nobody shares it.
		Matcher all = Pattern.compile(
			"position\\s*=\\s*(\\d+),\\s*section\\s*=\\s*chatterSection").matcher(source);
		List<Integer> positions = new ArrayList<>();
		while (all.find())
		{
			positions.add(Integer.parseInt(all.group(1)));
		}
		assertTrue("the chatter section has its other items: " + positions, positions.size() >= 6);
		assertEquals("lowest position in the section", mine, (int) Collections.min(positions));
		assertEquals("and nobody else holds it", 1, Collections.frequency(positions, mine));
	}

	@Test
	public void theOptionsAreMagentaThenYellowAndMagentaIsTheDefault()
	{
		assertEquals(Arrays.asList(ChatterColour.MAGENTA, ChatterColour.YELLOW),
			Arrays.asList(ChatterColour.values()));
		assertEquals("Magenta", ChatterColour.MAGENTA.toString());
		assertEquals("Yellow, like the game", ChatterColour.YELLOW.toString());
		assertEquals(0xFFFF00, ChatterColour.YELLOW.getTextColour().getRGB() & 0xFFFFFF);
		assertEquals(CitizenLabel.FAKE_RGB, ChatterColour.MAGENTA.getTextColour().getRGB() & 0xFFFFFF);
		assertFalse(ChatterColour.MAGENTA.hasMarker());
		assertTrue("yellow keeps its marker", ChatterColour.YELLOW.hasMarker());
	}

	private static List<String> keyNames() throws IOException
	{
		String source = source();
		Matcher constant = Pattern.compile("String\\s+(KEY_\\w+)\\s*=\\s*\"([^\"]+)\"").matcher(source);
		java.util.Map<String, String> constants = new java.util.HashMap<>();
		while (constant.find())
		{
			constants.put(constant.group(1), constant.group(2));
		}
		constants.put("CitizenOverrides.HIDDEN_KEY", CitizenOverrides.HIDDEN_KEY);
		constants.put("CitizenOverrides.MUTED_KEY", CitizenOverrides.MUTED_KEY);
		constants.put("CitizenOverrides.UNHIDE_ALL_KEY", CitizenOverrides.UNHIDE_ALL_KEY);
		constants.put("CitizenOverrides.UNMUTE_ALL_KEY", CitizenOverrides.UNMUTE_ALL_KEY);

		List<String> keys = new ArrayList<>();
		Matcher keyName = Pattern.compile(
			"@ConfigItem\\((?:(?!@ConfigItem).)*?keyName\\s*=\\s*(?:\"([^\"]+)\"|([\\w.]+))",
			Pattern.DOTALL).matcher(source);
		while (keyName.find())
		{
			String key = keyName.group(1) != null ? keyName.group(1) : constants.get(keyName.group(2));
			assertTrue("unresolved key " + keyName.group(2), key != null);
			keys.add(key);
		}
		assertTrue("the scan found the declarations: " + keys, keys.size() >= 20);
		return keys;
	}

	private static String source() throws IOException
	{
		return new String(Files.readAllBytes(new File(SOURCE_PATH).toPath()), StandardCharsets.UTF_8);
	}
}
