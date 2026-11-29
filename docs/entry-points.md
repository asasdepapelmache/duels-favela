# Match entry points (Phase 4 audit)

Paths are relative to `duels-plugin/src/main/java/me/realized/duels/`.

A `PartyDuelMatch` is created only in `ArenaImpl.startMatch`, and that method is called only from
`DuelManager.startMatch(host, first, second, …)`, **after** the party gate. Every caller reaches the gate:

| Entry point | Path | Reaches |
|---|---|---|
| `/duel <player>` → settings GUI → Send | `DuelCommand` → `RequestSendButton` → `RequestManager.send` → `RequestImpl` (team snapshot) | request only |
| `/duel <player> <bet> <items> <kit>` | `DuelCommand` → `RequestManager.send`. Extra args are refused for parties. | request only |
| `/1v1 …`, `/duels:duel …`, `/duels:1v1 …` | Bukkit alias / namespaced label of the same `duel` command, so the same executor | same as above |
| `/duel accept <player>` | `AcceptCommand` (`SelfPartyValidator` on accept) → `DuelManager.startMatch(Player, Player)` | **gate** |
| Chat `[ACCEPT]` click | runs `/duel accept <name>` (`RequestManager.sendClickableMessage`) | **gate** |
| Item betting GUI | `BettingGui` → `DuelManager.startMatch(Player, Player)`. It is never opened for party duels. | **gate** (refuses any bet) |
| Queues and queue signs | `QueueManager` → `DuelManager.startMatch(Player, Player)` with a `Settings` that has no parties | never a party match (see below) |
| Third-party plugins | `DuelManager.startMatch(Player, Player)` goes through the gate. The public `startMatch(Collection, Collection, …)` has no host, so a party duel started this way is denied. | **gate** |

## Gate order inside `DuelManager`

1. `startMatch(Player sender, Player target, …)`, party branch: same party objects as the request → both
   still owners → members equal the request snapshot. Otherwise deny.
2. `startMatch(host, first, second, …)`: match validators → **no betting on party duels** → **host permission**
   (`duels.party.host` when the largest final team has 2+ players) → arena pick → **`PartyMatchPreStartEvent`** → money → arena reservation →
   inventory/teleport → countdown → `MatchStartEvent`.

## Party duel or 1v1

A duel is a party duel only when **both** players are in a party (`favela.6`):
- `/duel` passes parties to the validators and to `Settings` only when both players have one. Otherwise it is a 1v1.
- `/duel accept` follows the pending request (`isPartyDuel()`), or both-in-party when there is no request.
- `DuelManager.startMatch(Player, Player)` follows `settings.isPartyDuel()`. A party request whose party is gone
  is refused (`party-changed`). It never falls back to a 1v1.

## Queues

Queue settings never carry parties, so `settings.isPartyDuel()` is false and the party gate does not apply.
A matched player who is in a party plays a normal 1v1 (since `favela.6`; before, the start was refused).
Queues stay 1v1 and cannot start a party match.

## No betting on party duels

Three layers:
- `DuelCommand` clears item betting left over from an earlier 1v1 when the sender is in a party.
- `AcceptCommand` never opens the betting GUI for a party duel.
- `DuelManager` refuses any party duel with a money bet, item betting or items (`DUEL.party-start-failure.option-unavailable`).
