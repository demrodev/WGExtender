/*
 * Derived from WorldGuardExtraFlags by isokissa3 and contributors.
 * Copyright (c) 2016 isokissa3. Licensed under the MIT License.
 * See THIRD_PARTY_NOTICES.md in the project root.
 */
package me.demro.wgextender.extraflags.flags.data;

import java.util.concurrent.TimeUnit;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PotionEffectDetails
{
	@Getter private final long endTime;
	@Getter private final int amplifier;
	@Getter private final boolean ambient;
	@Getter private final boolean particles;
	
	public long getTimeLeft()
	{
		return (this.endTime - System.nanoTime());
	}
	
	public int getTimeLeftInTicks()
	{
		return (int)(this.getTimeLeft() / TimeUnit.MILLISECONDS.toNanos(50L));
	}
}
