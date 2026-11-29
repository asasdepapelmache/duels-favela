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

    /** Outcome of the start-time revalidation of one party duel. */
    public enum Revalidation {
        OK,
        OWNER_CHANGED,
        TEAM_CHANGED
    }

    /**
     * Start-time state of one side of a party duel.
     *
     * @param requester the player who sent (or accepted) the request for this side
     * @param owner the party owner now
     * @param snapshot party members when the request was sent
     * @param members party members now
     */
    public static final class Side {

        private final UUID requester;
        private final UUID owner;
        private final Set<UUID> snapshot;
        private final Collection<UUID> members;

        public Side(final UUID requester, final UUID owner, final Set<UUID> snapshot, final Collection<UUID> members) {
            this.requester = requester;
            this.owner = owner;
            this.snapshot = snapshot;
            this.members = members;
        }
    }

    /**
     * Both requesters must still own their party, and both teams must be unchanged since the request.
     * Ownership is checked first, so a transfer always reports OWNER_CHANGED.
     */
    public static Revalidation revalidate(final Side sender, final Side target) {
        if (!isOwner(sender) || !isOwner(target)) {
            return Revalidation.OWNER_CHANGED;
        }

        if (!isSameTeam(sender.snapshot, sender.members) || !isSameTeam(target.snapshot, target.members)) {
            return Revalidation.TEAM_CHANGED;
        }

        return Revalidation.OK;
    }

    private static boolean isOwner(final Side side) {
        return side.requester != null && side.requester.equals(side.owner);
    }

    /**
     * @return true only when the current members are exactly the members recorded when the request was sent.
     * A missing snapshot counts as changed (ambiguous, so deny).
     */
    public static boolean isSameTeam(final Set<UUID> snapshot, final Collection<UUID> current) {
        return snapshot != null && current != null && snapshot.equals(new HashSet<>(current));
    }
}
