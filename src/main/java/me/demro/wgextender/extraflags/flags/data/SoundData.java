/*
 * Derived from WorldGuardExtraFlags by isokissa3 and contributors.
 * Copyright (c) 2016 isokissa3. Licensed under the MIT License.
 * See THIRD_PARTY_NOTICES.md in the project root.
 */
package me.demro.wgextender.extraflags.flags.data;

import org.bukkit.SoundCategory;

public record SoundData(String sound, int interval, SoundCategory source, float volume, float pitch)
{
}
