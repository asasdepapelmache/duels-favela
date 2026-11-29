package me.realized.duels.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import me.realized.duels.Permissions;
import me.realized.duels.party.PartyHostPolicy.Revalidation;
import me.realized.duels.party.PartyHostPolicy.Side;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PartyHostPolicyTest {

    private static Set<String> perms(final String... permissions) {
        return new HashSet<>(Arrays.asList(permissions));
    }

    @Nested
    class SizePermission {

        @ParameterizedTest(name = "{0}v{1} requires {2}")
        @CsvSource({
            "2, 2, duels.party.host.2v2",
            "2, 1, duels.party.host.2v2",
            "1, 2, duels.party.host.2v2",
            "3, 3, duels.party.host.3v3",
            "3, 2, duels.party.host.3v3",
            "2, 3, duels.party.host.3v3",
            "4, 4, duels.party.host.4v4",
            "4, 1, duels.party.host.4v4",
            "5, 5, duels.party.host.large",
            "10, 10, duels.party.host.large",
            "10, 2, duels.party.host.large",
        })
        void requiredPermissionFollowsLargestTeam(final int first, final int second, final String expected) {
            assertEquals(expected, PartyHostPolicy.requiredPermission(first, second));
        }

        @Test
        void oneVersusOneNeedsNoPermission() {
            assertNull(PartyHostPolicy.requiredPermission(1, 1));
            assertTrue(PartyHostPolicy.canHost(permission -> false, 1, 1));
        }

        @Test
        void noPermissionDeniesEveryPartySize() {
            for (int first = 1; first <= 10; first++) {
                for (int second = 1; second <= 10; second++) {
                    if (first == 1 && second == 1) {
                        continue;
                    }

                    assertFalse(PartyHostPolicy.canHost(permission -> false, first, second), first + "v" + second);
                }
            }
        }

        @Test
        void exactTierAllowsItsSize() {
            assertTrue(PartyHostPolicy.canHost(perms(Permissions.PARTY_HOST_2V2)::contains, 2, 2));
            assertTrue(PartyHostPolicy.canHost(perms(Permissions.PARTY_HOST_3V3)::contains, 3, 3));
            assertTrue(PartyHostPolicy.canHost(perms(Permissions.PARTY_HOST_4V4)::contains, 4, 4));
            assertTrue(PartyHostPolicy.canHost(perms(Permissions.PARTY_HOST_LARGE)::contains, 7, 7));
        }

        @Test
        void higherTierIncludesLowerSizes() {
            final Set<String> host4 = perms(Permissions.PARTY_HOST_4V4);
            assertTrue(PartyHostPolicy.canHost(host4::contains, 2, 2));
            assertTrue(PartyHostPolicy.canHost(host4::contains, 3, 3));
            assertTrue(PartyHostPolicy.canHost(host4::contains, 4, 3));

            final Set<String> large = perms(Permissions.PARTY_HOST_LARGE);
            assertTrue(PartyHostPolicy.canHost(large::contains, 2, 2));
            assertTrue(PartyHostPolicy.canHost(large::contains, 10, 10));
        }

        @Test
        void lowerTierDeniesLargerSizes() {
            final Set<String> host2 = perms(Permissions.PARTY_HOST_2V2);
            assertFalse(PartyHostPolicy.canHost(host2::contains, 3, 3));
            assertFalse(PartyHostPolicy.canHost(host2::contains, 3, 2));
            assertFalse(PartyHostPolicy.canHost(host2::contains, 2, 3));

            final Set<String> host3 = perms(Permissions.PARTY_HOST_3V3);
            assertFalse(PartyHostPolicy.canHost(host3::contains, 4, 4));

            final Set<String> host4 = perms(Permissions.PARTY_HOST_4V4);
            assertFalse(PartyHostPolicy.canHost(host4::contains, 5, 5));
            assertFalse(PartyHostPolicy.canHost(host4::contains, 5, 1));
        }

        @Test
        void unrelatedPermissionsDoNotCount() {
            final Set<String> other = perms(Permissions.PARTY_CREATE, Permissions.PARTY_JOIN, Permissions.PARTY, "duels.party.host.5v5");
            assertFalse(PartyHostPolicy.canHost(other::contains, 2, 2));
        }
    }

    @Nested
    class StartRevalidation {

        private final UUID senderOwner = UUID.randomUUID();
        private final UUID senderMate = UUID.randomUUID();
        private final UUID targetOwner = UUID.randomUUID();
        private final UUID targetMate = UUID.randomUUID();
        private final UUID outsider = UUID.randomUUID();

        private final Set<UUID> senderSnapshot = new HashSet<>(Arrays.asList(senderOwner, senderMate));
        private final Set<UUID> targetSnapshot = new HashSet<>(Arrays.asList(targetOwner, targetMate));

        private Side unchangedSender() {
            return new Side(senderOwner, senderOwner, senderSnapshot, Arrays.asList(senderMate, senderOwner));
        }

        private Side unchangedTarget() {
            return new Side(targetOwner, targetOwner, targetSnapshot, Arrays.asList(targetOwner, targetMate));
        }

        @Test
        void unchangedPartiesPass() {
            assertEquals(Revalidation.OK, PartyHostPolicy.revalidate(unchangedSender(), unchangedTarget()));
        }

        @Test
        void senderTransferredOwnershipIsDenied() {
            final Side sender = new Side(senderOwner, senderMate, senderSnapshot, Arrays.asList(senderOwner, senderMate));
            assertEquals(Revalidation.OWNER_CHANGED, PartyHostPolicy.revalidate(sender, unchangedTarget()));
        }

        @Test
        void accepterTransferredOwnershipIsDenied() {
            final Side target = new Side(targetOwner, targetMate, targetSnapshot, Arrays.asList(targetOwner, targetMate));
            assertEquals(Revalidation.OWNER_CHANGED, PartyHostPolicy.revalidate(unchangedSender(), target));
        }

        @Test
        void partyWithoutOwnerIsDenied() {
            final Side sender = new Side(senderOwner, null, senderSnapshot, Arrays.asList(senderOwner, senderMate));
            assertEquals(Revalidation.OWNER_CHANGED, PartyHostPolicy.revalidate(sender, unchangedTarget()));
        }

        @Test
        void ownerChangeWinsOverTeamChange() {
            final Side sender = new Side(senderOwner, senderMate, senderSnapshot, Arrays.asList(senderOwner, senderMate, outsider));
            assertEquals(Revalidation.OWNER_CHANGED, PartyHostPolicy.revalidate(sender, unchangedTarget()));
        }

        @Test
        void memberJoinedIsDenied() {
            final Side sender = new Side(senderOwner, senderOwner, senderSnapshot, Arrays.asList(senderOwner, senderMate, outsider));
            assertEquals(Revalidation.TEAM_CHANGED, PartyHostPolicy.revalidate(sender, unchangedTarget()));
        }

        @Test
        void memberLeftIsDenied() {
            final Side target = new Side(targetOwner, targetOwner, targetSnapshot, Collections.singletonList(targetOwner));
            assertEquals(Revalidation.TEAM_CHANGED, PartyHostPolicy.revalidate(unchangedSender(), target));
        }

        @Test
        void memberSwappedWithSameSizeIsDenied() {
            final Side sender = new Side(senderOwner, senderOwner, senderSnapshot, Arrays.asList(senderOwner, outsider));
            assertEquals(Revalidation.TEAM_CHANGED, PartyHostPolicy.revalidate(sender, unchangedTarget()));
        }

        @Test
        void missingSnapshotIsDenied() {
            final Side sender = new Side(senderOwner, senderOwner, null, Arrays.asList(senderOwner, senderMate));
            assertEquals(Revalidation.TEAM_CHANGED, PartyHostPolicy.revalidate(sender, unchangedTarget()));
        }

        @Test
        void sameTeamIgnoresOrder() {
            final List<UUID> reordered = Arrays.asList(senderMate, senderOwner);
            assertTrue(PartyHostPolicy.isSameTeam(senderSnapshot, reordered));
        }
    }
}
