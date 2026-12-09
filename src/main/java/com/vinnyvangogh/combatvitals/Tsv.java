package com.vinnyvangogh.combatvitals;

import com.google.common.base.Charsets;
import java.io.*;
import java.util.*;
import lombok.extern.slf4j.Slf4j;

/** Reads tab-separated resource tables beside this class, skipping blanks and {@code #} comments. */
@Slf4j
final class Tsv
{
	static List<String[]> rows(String resource)
	{
		try (InputStream in = Tsv.class.getResourceAsStream(resource))
		{
			if (in == null)
			{
				log.warn("{} is missing from the plugin jar", resource);
				return Collections.emptyList();
			}
			List<String[]> out = new ArrayList<>();
			BufferedReader r = new BufferedReader(new InputStreamReader(in, Charsets.UTF_8));
			String line;
			while ((line = r.readLine()) != null)
			{
				if (!line.trim().isEmpty() && !line.startsWith("#"))
				{
					out.add(line.split("\t", -1));
				}
			}
			return out;
		}
		catch (IOException e)
		{
			log.warn("Could not read {}", resource, e);
			return Collections.emptyList();
		}
	}
}
