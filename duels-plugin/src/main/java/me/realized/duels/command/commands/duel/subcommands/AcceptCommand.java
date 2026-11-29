package me.realized.duels.command.commands.duel.subcommands;

import java.util.Collection;
import java.util.Collections;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.realized.duels.DuelsPlugin;
import me.realized.duels.api.event.request.RequestAcceptEvent;
import me.realized.duels.command.BaseCommand;
import me.realized.duels.hook.hooks.worldguard.WorldGuardHook;
import me.realized.duels.party.Party;
import me.realized.duels.request.RequestImpl;
import me.realized.duels.setting.Settings;
import me.realized.duels.util.function.Pair;
import me.realized.duels.util.validator.ValidatorUtil;

public class AcceptCommand extends BaseCommand {

    private final WorldGuardHook worldGuard;

    public AcceptCommand(final DuelsPlugin plugin) {
        super(plugin, "accept", "accept [player]", "Accepts a duel request.", 2, true);
        this.worldGuard = hookManager.getHook(WorldGuardHook.class);
    }

    @Override
    protected void execute(final CommandSender sender, final String label, final String[] args) {
        final Player player = (Player) sender;
        final Player target = Bukkit.getPlayerExact(args[1]);
        final boolean targetFound = target != null && player.canSee(target);
        // Party checks only for a party request (favela fork): a 1v1 request stays a 1v1 even if a player is in a party.
        final RequestImpl pending = targetFound ? requestManager.get(target, player) : null;
        final Party ownParty = partyManager.get(player);
        final Party otherParty = targetFound ? partyManager.get(target) : null;
        final boolean partyDuel = pending != null ? pending.isPartyDuel() : ownParty != null && otherParty != null;
        final Party party = partyDuel ? ownParty : null;
        final Collection<Player> players = party == null ? Collections.singleton(player) : party.getOnlineMembers();

        if (!ValidatorUtil.validate(validatorManager.getDuelAcceptSelfValidators(), player, party, players)) {
            return;
        }

        if (!targetFound) {
            lang.sendMessage(sender, "ERROR.player.not-found", "name", args[1]);
            return;
        }

        final Party targetParty = partyDuel ? otherParty : null;
        final Collection<Player> targetPlayers = targetParty == null ? Collections.singleton(target) : targetParty.getOnlineMembers();

        if (!ValidatorUtil.validate(validatorManager.getDuelAcceptTargetValidators(), new Pair<>(player, target), targetParty, targetPlayers)) {
            return;
        }
        
        final RequestImpl request = requestManager.remove(target, player);
        final RequestAcceptEvent event = new RequestAcceptEvent(player, target, request);
        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return;
        }

        final Settings settings = request.getSettings();
        final String kit = settings.getKit() != null ? settings.getKit().getName() : lang.getMessage("GENERAL.not-selected");
        final String ownInventory = settings.isOwnInventory() ? lang.getMessage("GENERAL.enabled") : lang.getMessage("GENERAL.disabled");
        final String arena = settings.getArena() != null ? settings.getArena().getName() : lang.getMessage("GENERAL.random");

        if (request.isPartyDuel()) {
            final Collection<Player> senderPartyMembers = request.getSenderParty().getOnlineMembers();
            final Collection<Player> targetPartyMembers = request.getTargetParty().getOnlineMembers();
            lang.sendMessage(senderPartyMembers, "COMMAND.duel.party-request.accept.receiver-party",
            "owner", player.getName(), "name", target.getName(), "kit", kit, "own_inventory", ownInventory, "arena", arena);
            lang.sendMessage(targetPartyMembers, "COMMAND.duel.party-request.accept.sender-party",
            "owner", target.getName(), "name", player.getName(), "kit", kit, "own_inventory", ownInventory, "arena", arena);
        } else {
            final double bet = settings.getBet();
            final String itemBetting = settings.isItemBetting() ? lang.getMessage("GENERAL.enabled") : lang.getMessage("GENERAL.disabled");
            lang.sendMessage(player, "COMMAND.duel.request.accept.receiver",
                "name", target.getName(), "kit", kit, "arena", arena, "bet_amount", bet, "item_betting", itemBetting);
            lang.sendMessage(target, "COMMAND.duel.request.accept.sender",
                "name", player.getName(), "kit", kit, "arena", arena, "bet_amount", bet, "item_betting", itemBetting);
        }

        // Party duels never open the betting GUI; DuelManager refuses a party duel that carries a bet (favela fork).
        if (settings.isItemBetting() && !request.isPartyDuel()) {
            players.forEach(all -> {
                settings.setBaseLoc(all);
                settings.setDuelzone(all, worldGuard != null ? worldGuard.findDuelZone(all) : null);
            });
            bettingManager.open(settings, target, player);
        } else {
            duelManager.startMatch(target, player, settings, null, null);
        }
    }
}
