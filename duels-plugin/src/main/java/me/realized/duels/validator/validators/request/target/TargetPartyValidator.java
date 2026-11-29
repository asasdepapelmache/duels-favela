package me.realized.duels.validator.validators.request.target;

import java.util.Collection;

import org.bukkit.entity.Player;

import me.realized.duels.DuelsPlugin;
import me.realized.duels.party.Party;
import me.realized.duels.util.function.Pair;
import me.realized.duels.validator.BaseTriValidator;

public class TargetPartyValidator extends BaseTriValidator<Pair<Player, Player>, Party, Collection<Player>> {

    public TargetPartyValidator(final DuelsPlugin plugin) {
        super(plugin);
    }

    @Override
    public boolean validate(final Pair<Player, Player> pair, final Party party, final Collection<Player> players)  {
        final Party senderParty = partyManager.get(pair.getKey());
        // Skip for 1v1s. Callers pass a target party only when both players are in a party (favela fork).
        if (party == null) {
            return true;
        }

        if (senderParty == null) {
            lang.sendMessage(pair.getKey(), "ERROR.party.not-in-party.sender", "name", pair.getKey().getName());
            return false;
        }

        // If sender is in the same party as target
        if (senderParty.equals(party)) {
            lang.sendMessage(pair.getKey(), "ERROR.party.in-same-party", "name", pair.getValue().getName());
            return false;
        }
        
        if (config.isPartySameSizeOnly() && senderParty.size() != party.size()) {
            lang.sendMessage(pair.getKey(), "ERROR.party.is-not-same-size");
            return false;
        }

        if (players.size() != party.size()) {
            lang.sendMessage(pair.getKey(), "ERROR.party.is-not-online.target", "name", pair.getValue().getName());
            return false;
        }
        
        return true;
    }

}
