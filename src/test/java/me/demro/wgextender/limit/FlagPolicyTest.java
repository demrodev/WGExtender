package me.demro.wgextender.limit;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlagPolicyTest {

    @Test
    void allowAllByDefault() {
        FlagPolicy policy = FlagPolicy.allowAll();
        assertTrue(policy.allows("pvp"));
        assertTrue(policy.allows("tnt"));
        assertFalse(policy.hasRestrictions());
    }

    @Test
    void allowListRestrictsEverythingElse() {
        FlagPolicy policy = new FlagPolicy(Set.of("pvp", "use"), Set.of());
        assertTrue(policy.allows("pvp"));
        assertTrue(policy.allows("use"));
        assertFalse(policy.allows("tnt"));
    }

    @Test
    void denyOverridesAllow() {
        FlagPolicy policy = new FlagPolicy(Set.of("pvp", "tnt"), Set.of("tnt"));
        assertFalse(policy.allows("tnt"));
        assertTrue(policy.allows("pvp"));
    }

    @Test
    void supportsWildcards() {
        FlagPolicy policy = new FlagPolicy(Set.of("greet*", "use"), Set.of());
        assertTrue(policy.allows("greeting"));
        assertFalse(policy.allows("farewell"));

        FlagPolicy denied = new FlagPolicy(Set.of(), Set.of("*explosion"));
        assertFalse(denied.allows("creeper-explosion"));
        assertTrue(denied.allows("pvp"));
    }
}
