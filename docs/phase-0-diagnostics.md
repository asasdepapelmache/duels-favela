# Phase 0 — Diagnostics

No production code was changed in this phase.

Paths below are relative to `duels-plugin/src/main/java/me/realized/duels/` unless noted.

## Base

- Commit: `c1335b611e147c26c5b04cb5a14e4cb7431b8137` ("Add duel.send-death-messages config option",
  Realized, 2022-06-15). Same tip as `upstream/party`.
- Version: `3.5.3-SNAPSHOT` (root `build.gradle`).
- License: GPL-3.0 (`LICENSE.md`), `author: Realized` in `plugin.yml`.

## Build system

| Item | Value |
|---|---|
| Gradle wrapper | 7.3.3 (`gradle/wrapper/gradle-wrapper.properties`) |
| Shadow plugin | `com.github.jengelman.gradle.plugins:shadow:2.0.4` (very old) |
| Java target | `sourceCompatibility = targetCompatibility = 1.8` |
| API compiled against | `org.spigotmc:spigot-api:1.14.4-R0.1-SNAPSHOT` (`duels-api`, `duels-plugin`, `duels-worldguard`) |
| `plugin.yml` | `api-version: 1.14` |
| Lombok | 1.18.22 (does **not** support JDK 21; needs ≥ 1.18.30) |
| Modules | `duels-api`, `duels-plugin`, `duels-worldguard`, `duels-worldguard-v6`, `duels-worldguard-v7` |
| Local jars | `libs/` (Vault, CombatTagPlus, PvPManager, Factions, MassiveCore, MyPet, BountyHunters, SimpleClans, LeaderHeadsAPI, MVdWPlaceholderAPI) |
| Tests | **None.** No `src/test` in any module, no test dependencies. |

**Does it build on Java 21? No.** `./gradlew help` with JDK 21.0.13 fails before configuration:
`Unsupported class file major version 65`. Gradle 7.3.3 supports running on at most Java 17.
Only JDK 21 is installed on this machine, so the build could not run on its original toolchain.

Phase 1 will need (each one needs approval, because it bumps a build dependency):
- Gradle wrapper ≥ 8.5 (first version that runs on Java 21).
- A shadow plugin that works with Gradle 8 (`com.github.johnrengelman.shadow` 8.1.1, or its successor `com.gradleup.shadow`).
- Lombok ≥ 1.18.30.
- `spigot-api 1.14.4` → `io.papermc.paper:paper-api:1.20.4-R0.1-SNAPSHOT` (repo `https://repo.papermc.io/repository/maven-public/`).
- The `oss.sonatype.org` snapshot repo and the old WorldGuard 6 snapshot may no longer resolve. To be checked.

## Code map

| Component | File |
|---|---|
| `PartyCommand` (`/party <player>` = create + invite) | `command/commands/party/PartyCommand.java` |
| Party subcommands | `command/commands/party/subcommands/` — `Toggle`, `Accept`, `List`, `Leave`, `Kick`, `Friendlyfire`, `Transfer`, `Disband` |
| `TransferCommand` | `command/commands/party/subcommands/TransferCommand.java` — `party.setOwner(target)`, no other checks (line 45) |
| `PartyManagerImpl` | `party/PartyManagerImpl.java` — `getOrCreate`, `sendInvite`, `join` (max size = `party.max-size`, default **10**) |
| `Party` | `party/Party.java` — mutable member set; `size()` counts offline members too |
| `ValidatorManager` | `validator/ValidatorManager.java` |
| `SelfPartyValidator` | `validator/validators/request/self/SelfPartyValidator.java` — owner check + all members online. **Not registered.** |
| `PartyValidator` (match) | `validator/validators/match/PartyValidator.java` — same-size and all-online, at match start |
| `TargetPartyValidator` | `validator/validators/request/target/TargetPartyValidator.java` |
| `DuelCommand` | `command/commands/duel/DuelCommand.java` |
| `AcceptCommand` (duel) | `command/commands/duel/subcommands/AcceptCommand.java` |
| `RequestManager` | `request/RequestManager.java` — party requests are keyed by the **target party owner's UUID** at send time (line 65) |
| Settings GUI | `gui/settings/SettingsGui.java`, send button `gui/settings/buttons/RequestSendButton.java` |
| `DuelManager` | `duel/DuelManager.java` — `startMatch(Player, Player, …)` (line 311) and `startMatch(Collection, Collection, …)` (line 261) |
| Arena reservation | `arena/ArenaImpl.java#startMatch` — creates `PartyDuelMatch` when `settings.isPartyDuel()` |
| Permissions | `Permissions.java`: `duels.party`, `duels.party.list.others`, `duels.party.toggle` |

### Order of effects inside `DuelManager.startMatch(Collection, Collection, …)`

1. Match validators (messages only), refund betting items on failure.
2. Arena pick (`randomArena`) and availability check.
3. **Money:** `vault.remove(bet, players)` (line 295).
4. **Arena reservation:** `arena.startMatch(...)` (line 298).
5. **Inventory + teleport:** `addPlayers(...)` (lines 299–300).
6. **Countdown:** `arena.startCountdown()` (line 303).
7. `MatchStartEvent` (line 306). It is not cancelable and fires after all of the above.

The Phase 3 gate must run before step 2, or at least before step 3. That is after the validators,
which only send messages.

## Entry points that can start a party match

Every party match **starts** from one method: `DuelManager.startMatch(Player sender, Player target, …)`,
which goes to the collection overload when both players are in parties. *Requests* are created in two places:

**Request creation (not a start, but carries the teams into `Settings`):**
1. `/duel <player> <bet> <itemBetting> <kit|->`: `DuelCommand.executeFirst` → `requestManager.send` (line 188).
   For parties, `args.length > 1` is rejected (`ERROR.party-duel.option-unavailable`), so in practice parties use path 2.
2. `/duel <player>` → Settings GUI (or kit GUI when own-inventory is disabled) → `RequestSendButton` → `requestManager.send` (line 53).

**Match start:**
3. `/duel accept <player>` → `AcceptCommand` → `duelManager.startMatch(target, player, settings, null, null)` (line 89).
   - The chat-click `[ACCEPT]` runs `/duel accept <name>` (`RequestManager.sendClickableMessage`, line 94), so it is the same path.
   - `/1v1 accept` (alias) and `/duels:duel accept` (Bukkit namespaced label) go to the same `DuelCommand` executor.
4. `/duel accept` with item betting → `BettingGui` → `duelManager.startMatch(sender, target, settings, items, null)` (BettingGui line 302).
   Item betting is blocked for parties in `ItemBettingButton` and in the `/duel` args path, but `AcceptCommand` does not check it again.
5. Queue matchmaking → `QueueManager` line 192 → `duelManager.startMatch(player, other, new Settings, null, queue)`.
   The `Settings` object has no parties, so it is never a party match. See risk R5.

The public API (`duels-api`) exposes no way to start a match or a party duel.

## Findings / risks relevant to the premium gate

- **R1 — Any party member can send a party duel.** `SelfPartyValidator` is not in `duelSelfValidators`
  (`ValidatorManager` lines 88–95), so `DuelCommand` accepts requests from non-owners.
- **R2 — Accept after ownership transfer.** Requests are stored under the target owner's UUID at send time.
  After `/party transfer`, the former owner can still `/duel accept`, and `DuelManager` checks only
  party *identity*, not ownership.
- **R3 — Team composition can change between request and start.** `Settings` holds a reference to the
  mutable `Party` object. `DuelManager` line 316 compares with `equals` (identity), so joins, kicks and leaves
  after the request are not detected. Teams are read from `getOnlineMembers()` at start time.
  `PartyValidator` checks only same size (when `party.same-size-only: true`) and all-online.
- **R4 — Size not bounded to 4.** `party.max-size` defaults to 10, and `same-size-only` can be `false`,
  which allows uneven matches such as 2v3. Phase 3 must decide how to map uneven or >4 teams to a permission
  (proposal: deny anything that is not exactly 2v2, 3v3 or 4v4).
- **R5 — Queue + party player.** Queue join does not check parties. If both matched players are in parties,
  `DuelManager` line 316 calls `settings.getSenderParty().equals(...)` on `null` and throws a **NullPointerException**.
  If only one is in a party, the match is refused with `party-changed`. Existing behavior, but Phase 4 must keep
  queues from ever reaching the party path.
- **R6 — Upstream registration bug in `ValidatorManager.handleLoad` (lines 74–78).**
  `SelfBlacklistedWorldValidator`, `SelfCombatTagValidator`, `SelfDuelZoneValidator`, `SelfCheckMatchValidator`
  and `SelfCheckSpectateValidator` are mapped to **`SelfEmptyInventoryValidator` / `SelfPreventCreativeValidator`
  instances**. Those five request-time checks never run. This affects 1v1 too.
  Fixing it changes 1v1 request behavior (it makes it stricter), so it needs an explicit decision.
- **R7 — `duels.party` is not declared in `plugin.yml`.** Bukkit's default for undeclared permissions is `op`,
  so parties are currently op-only unless granted. `duels.queue` and `duels.party.toggle` are also undeclared.
- **R8 — 1-member parties.** A party of 1 against a party of 1 is technically a "party duel" (`PartyDuelMatch`).
  Phase 3 must decide whether it is denied or needs a permission.

## Owner decisions (after Phase 0 review)

1. Phase 1 may download/upgrade build tooling as needed (Gradle, shadow, Lombok, paper-api).
2. R6 (validator registration bug): **leave as is**.
3. R8: a 1-member party vs a 1-member party is a normal 1v1. Payment applies only to teams of 2+ players.
4. R4: keep `party.max-size: 10` and allow uneven teams (no extra size restriction beyond the config).
   How sizes above 4 or uneven teams map to `duels.party.host.*` is still open for Phase 3.
