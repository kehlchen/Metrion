package dev.kehlchen.metrion.module.weapon;

import dev.kehlchen.metrion.api.Weapon;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Marks projectiles with the weapon they were shot from and whether the passive was usable at the moment of the shot,
 * so a hit later is judged by what was true when the arrow left the weapon. Stored in the projectile's persistent
 * data container (never by name). Bow ultimate attempts carry the activation id of the run they belong to.
 */
public final class ProjectileTags {

    private final NamespacedKey weaponKey;
    private final NamespacedKey passiveKey;
    private final NamespacedKey runKey;

    public ProjectileTags(Plugin plugin) {
        this.weaponKey = new NamespacedKey(plugin, "shot_weapon");
        this.passiveKey = new NamespacedKey(plugin, "shot_passive");
        this.runKey = new NamespacedKey(plugin, "shot_run");
    }

    public void tag(Entity projectile, Weapon weapon, boolean passiveUsable) {
        PersistentDataContainer pdc = projectile.getPersistentDataContainer();
        pdc.set(weaponKey, PersistentDataType.STRING, weapon.key());
        pdc.set(passiveKey, PersistentDataType.BYTE, (byte) (passiveUsable ? 1 : 0));
    }

    public void tagRun(Entity projectile, long activationId) {
        projectile.getPersistentDataContainer().set(runKey, PersistentDataType.LONG, activationId);
    }

    public Optional<Weapon> weaponOf(Entity projectile) {
        String stored = projectile.getPersistentDataContainer().get(weaponKey, PersistentDataType.STRING);
        return stored == null ? Optional.empty() : Weapon.fromKey(stored);
    }

    public boolean isFrom(Entity projectile, Weapon weapon) {
        return weaponOf(projectile).filter(w -> w == weapon).isPresent();
    }

    /** The passive was usable when the projectile was shot from this weapon. */
    public boolean passiveAtShot(Entity projectile, Weapon weapon) {
        Byte flag = projectile.getPersistentDataContainer().get(passiveKey, PersistentDataType.BYTE);
        return isFrom(projectile, weapon) && flag != null && flag == 1;
    }

    public Optional<Long> runOf(Entity projectile) {
        return Optional.ofNullable(projectile.getPersistentDataContainer().get(runKey, PersistentDataType.LONG));
    }
}
