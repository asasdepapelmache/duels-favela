package me.realized.duels.party;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import me.realized.duels.Permissions;

/**
 * Pure decision logic for hosting party duels (favela fork). No Bukkit state, so it can be unit tested.
 */
public final class PartyHostPolicy {

    // Ordered from lowest to highest tier. A higher tier allows everything a lower tier allows.
    private static final String[] TIERS = {Permissions.PARTY_HOST_2V2, Permissions.PARTY_HOST_3V3, Permissions.PARTY_HOST_4V4, Permissions.PARTY_HOST_LARGE};

    private PartyHostPolicy() {}

    /**
     * @return the tier index required for these team sizes, or -1 when no host permission is needed (both teams have 1 player).
     */
    static int requiredTier(final int firstSize, final int secondSize) {
        final int largest = Math.max(firstSize, secondSize);

        if (largest <= 1) {
            return -1;
        }

        return Math.min(largest, 5) - 2;
    }

    /**
     * @return the permission required to host a match with these team sizes, or null when none is needed.
     */
    public static String requiredPermission(final int firstSize, final int secondSize) {
        final int tier = requiredTier(firstSize, secondSize);
        return tier < 0 ? null : TIERS[tier];
    }

    /**
     * Higher tiers are checked in code too, so it does not depend on plugin.yml children being applied.
     */
    public static boolean canHost(final Predicate<String> hasPermission, final int firstSize, final int secondSize) {
        final int tier = requiredTier(firstSize, secondSize);

        if (tier < 0) {
            return true;
        }

        for (int i = tier; i < TIERS.length; i++) {
            if (hasPermission.test(TIERS[i])) {
                return true;
            }
        }

        return false;
    }

    /**
     * @return true only when the current members are exactly the members recorded when the request was sent.
     * A missing snapshot counts as changed (ambiguous, so deny).
     */
    public static boolean isSameTeam(final Set<UUID> snapshot, final Collection<UUID> current) {
        return snapshot != null && current != null && snapshot.equals(new HashSet<>(current));
    }
}
