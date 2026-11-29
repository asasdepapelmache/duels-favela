package me.realized.duels.util;

import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public final class EventUtil {

    public static Player getDamager(final EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            return (Player) event.getDamager();
        } else if (event.getDamager() instanceof Projectile && ((Projectile) event.getDamager()).getShooter() instanceof Player) {
            return (Player) ((Projectile) event.getDamager()).getShooter();
        }

        return null;
    }

    /**
     * Arrows (normal, tipped and spectral; not tridents) ignore party friendly fire (favela fork):
     * the server meta is to shoot your own team and yourself.
     */
    public static boolean isArrow(final EntityDamageByEntityEvent event) {
        return event.getDamager() instanceof AbstractArrow && !(event.getDamager() instanceof Trident);
    }

    private EventUtil() {}
}
