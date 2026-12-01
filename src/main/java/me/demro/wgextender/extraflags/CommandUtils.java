/*
 * Derived from WorldGuardExtraFlags by isokissa3 and contributors.
 * Copyright (c) 2016 isokissa3. Licensed under the MIT License.
 * See THIRD_PARTY_NOTICES.md in the project root.
 */
package me.demro.wgextender.extraflags;

import com.sk89q.worldedit.entity.Player;

public class CommandUtils
{
	public static String formatCommand(String command, Player player)
	{
		return command
				.replace("%username%", player.getName())
				.replace("%uuid%", player.getUniqueId().toString());
	}
}
