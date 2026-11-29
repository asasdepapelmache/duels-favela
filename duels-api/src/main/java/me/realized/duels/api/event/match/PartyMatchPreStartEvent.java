package me.realized.duels.api.event.match;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.ArrayList;
import me.realized.duels.api.arena.Arena;
import me.realized.duels.api.kit.Kit;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Called right before a party duel starts, after the built-in host checks passed and before any side effect
 * (arena reservation, money, inventory, teleport, countdown).
 * <p>
 * Cancelling this event aborts the match with no side effects.
 */
public class PartyMatchPreStartEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();

    private final Player host;
    private final List<Player> hostTeam;
    private final List<Player> opponentTeam;
    private final Kit kit;
    private final Arena arena;
    private boolean cancelled;

    public PartyMatchPreStartEvent(@NotNull final Player host, @NotNull final Collection<Player> hostTeam, @NotNull final Collection<Player> opponentTeam,
        @Nullable final Kit kit, @NotNull final Arena arena) {
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(hostTeam, "hostTeam");
        Objects.requireNonNull(opponentTeam, "opponentTeam");
        Objects.requireNonNull(arena, "arena");
        this.host = host;
        this.hostTeam = Collections.unmodifiableList(new ArrayList<>(hostTeam));
        this.opponentTeam = Collections.unmodifiableList(new ArrayList<>(opponentTeam));
        this.kit = kit;
        this.arena = arena;
    }

    /**
     * The player who authorized the match: the sender of the duel request, who is the owner of {@link #getHostTeam()}'s party.
     */
    @NotNull
    public Player getHost() {
        return host;
    }

    /**
     * Final members of the host's team, as they will be placed in the arena.
     */
    @NotNull
    public List<Player> getHostTeam() {
        return hostTeam;
    }

    /**
     * Final members of the opposing team, as they will be placed in the arena.
     */
    @NotNull
    public List<Player> getOpponentTeam() {
        return opponentTeam;
    }

    /**
     * The kit of the match, or null when players use their own inventory.
     */
    @Nullable
    public Kit getKit() {
        return kit;
    }

    /**
     * The arena selected for the match. It is not reserved yet.
     */
    @NotNull
    public Arena getArena() {
        return arena;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(final boolean cancelled) {
        this.cancelled = cancelled;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
