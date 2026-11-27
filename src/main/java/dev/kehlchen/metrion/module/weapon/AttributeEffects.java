package dev.kehlchen.metrion.module.weapon;

import java.util.function.DoubleUnaryOperator;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;

/**
 * Transient attribute changes that set an attribute to a wanted total regardless of what the held item contributes
 * (Spear and Trident attack speed and damage, Sword Ultimate attack speed). The change is not saved with the player,
 * so a crash cannot leave it behind. NOT COMPILED AGAINST THE REAL PAPER API; the attribute and modifier constructors
 * are ZU TESTEN.
 */
public final class AttributeEffects {

    private AttributeEffects() {}

    private static AttributeModifier find(AttributeInstance instance, NamespacedKey key) {
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (key.equals(modifier.getKey())) {
                return modifier;
            }
        }
        return null;
    }

    /** Sets the attribute so that its total equals {@code target(valueWithoutOurChange)}. */
    public static void setTotal(Player player, Attribute attribute, NamespacedKey key, DoubleUnaryOperator target) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier existing = find(instance, key);
        double without = instance.getValue() - (existing == null ? 0.0 : existing.getAmount());
        double delta = target.applyAsDouble(without) - without;
        if (existing != null && Math.abs(existing.getAmount() - delta) < 1e-6) {
            return;
        }
        if (existing != null) {
            instance.removeModifier(existing);
        }
        if (Math.abs(delta) >= 1e-6) {
            instance.addTransientModifier(new AttributeModifier(
                    key, delta, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
        }
    }

    public static void clear(Player player, Attribute attribute, NamespacedKey key) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier existing = find(instance, key);
        if (existing != null) {
            instance.removeModifier(existing);
        }
    }
}
