# AGENTS.md — Duels fork (favelayaw)

Private fork of **Duels** by Realized (https://github.com/Realizedd/Duels), branch `party`,
base commit `c1335b611e147c26c5b04cb5a14e4cb7431b8137`. Target server: **Paper 1.20.4, Java 21, LuckPerms**.

Goal: sell the right to **host** party duels (2v2, 3v3, 4v4, ...) as one premium (`duels.party.host`).
Invited players always play for free.

## Permanent rules

- **GPL-3.0.** Keep `LICENSE.md` and the original author's credits (`author: Realized` in `plugin.yml`,
  README, source headers). This fork is for our server only: **never publish or distribute the jar**
  without explicit owner approval (distributing triggers the obligation to release the source).
- Minimal, readable diffs. Do not rewrite code that does not need to change. No NMS, no reflection,
  no new dependencies without asking first. Existing code may stay as it is.
- Keep the plugin name `Duels` so configs and data keep working. Version scheme: `3.5.3-favela.N`.
- **1v1 duels and queues must not change behavior.**
- **Forbidden:** custom arena, matchmaking, team-queue or combat systems.
- No premium-only rewards, stats or rankings, and no betting on party matches
  (Mojang usage guidelines: no paid competitive advantage).
- Player-facing messages must be configurable (`lang.yml`). Identifiers and technical docs in English.
  `docs/TESTING.md` is in Portuguese.
- Git: never commit to `main`. One branch per phase (`feat/<phase>-<slug>`), open a PR.
  **Do not add a Claude `Co-Authored-By` trailer to commits.** Delete the branch after merge.
- End of each phase: build, run tests, list changed files, explain decisions and limitations, and
  **stop for approval**. Never claim something was tested on a server if it was only compiled.

## Build

- Modules: `duels-api`, `duels-plugin`, `duels-worldguard`, `duels-worldguard-v6`, `duels-worldguard-v7`.
- `./gradlew clean build` → shaded jar in `out/` (reproducible: no file timestamps, fixed order).
- Gradle 8.10.2 (wrapper, SHA-256 pinned), `com.gradleup.shadow` 8.3.5, Lombok 1.18.34,
  compiled against `io.papermc.paper:paper-api:1.20.4-R0.1-SNAPSHOT` with `--release 21`.
- Java 21 lives at `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot` (not on PATH; set `JAVA_HOME`).

## Key code locations (duels-plugin, package `me.realized.duels`)

- Party commands: `command/commands/party/PartyCommand.java` (+ `subcommands/`).
- Party state: `party/PartyManagerImpl.java`, `party/Party.java`.
- Duel request/accept: `command/commands/duel/DuelCommand.java`, `.../duel/subcommands/AcceptCommand.java`,
  `request/RequestManager.java`, `gui/settings/buttons/RequestSendButton.java`.
- Validators: `validator/ValidatorManager.java`, `validator/validators/**`.
- Match start: `duel/DuelManager.java#startMatch` (both overloads).

See `docs/phase-0-diagnostics.md` for the full map and the list of match entry points.

## Product decisions

- Teams of 1 are a normal 1v1 (free). Hosting is paid only when a team has 2+ players.
- `party.max-size` stays 10 and uneven teams stay allowed.
- The upstream `ValidatorManager` registration bug (R6) is intentionally left unfixed.
- Host = the duel request sender. At match start they must still own their party, and need `duels.party.host`
  when the largest final team has 2+ players. One premium covers every size (no tiers since `favela.6`).
- A duel is a party duel only when both players are in a party; otherwise `/duel` and queues are a normal 1v1.
  The request decides the mode at start (`Settings#isPartyDuel`).
- Arrows (`AbstractArrow` except tridents) ignore party friendly fire: shooting teammates and yourself is the server meta.
- Any owner change or member join/leave between request and start denies the match (send a new request).
- The gate lives in `DuelManager.startMatch` and runs before arena reservation, money, inventory, teleport and countdown.
  `PartyMatchPreStartEvent` (cancelable, duels-api) fires after the built-in gate, still before any side effect.
