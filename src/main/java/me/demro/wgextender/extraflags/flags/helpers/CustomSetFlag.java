/*
 * Derived from WorldGuardExtraFlags by isokissa3 and contributors.
 * Copyright (c) 2016 isokissa3. Licensed under the MIT License.
 * See THIRD_PARTY_NOTICES.md in the project root.
 */
package me.demro.wgextender.extraflags.flags.helpers;

import java.util.LinkedHashSet;
import java.util.Set;

import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.FlagContext;
import com.sk89q.worldguard.protection.flags.InvalidFlagFormat;
import com.sk89q.worldguard.protection.flags.SetFlag;

public class CustomSetFlag<T> extends SetFlag<T>
{
	public CustomSetFlag(String name, Flag<T> subFlag)
	{
		super(name, subFlag);
	}
	
	@Override
    public Set<T> parseInput(FlagContext context) throws InvalidFlagFormat
	{
        String input = context.getUserInput();
        if (input.isEmpty())
        {
            return new LinkedHashSet<>();
        }
        else
        {
            Set<T> items = new LinkedHashSet<>();

            for (String str : input.split(",(?=([^\"]*\"[^\"]*\")*[^\"]*$)", -1))
            {
            	if (str.startsWith("\"") && str.endsWith("\""))
            	{
            		str = str.substring(1, str.length() - 1);
            	}

                FlagContext copy = context.copyWith(null, str, null);
                items.add(this.getType().parseInput(copy));
            }

            return items;
        }
    }

    @Override
    public Set<T> unmarshal(Object o)
    {
        if (!(o instanceof Iterable<?> iterable))
        {
            return null;
        }

        Set<T> items = new LinkedHashSet<>();

        iterable.forEach(i ->
        {
            final T value = this.getType().unmarshal(i);
            if (value != null)
            {
                items.add(value);
            }
        });

        return items;
    }
}
