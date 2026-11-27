package dev.kehlchen.metrion.module.items;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.core.items.BottleRegistry;
import dev.kehlchen.metrion.core.items.StrengthWithdrawal;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.strength.StrengthChange;
import dev.kehlchen.metrion.core.strength.StrengthReason;
import dev.kehlchen.metrion.core.strength.StrengthService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * {@code /strengh withdraw [amount]}: the player gives up Strength and gets one Strength Bottle per level. Drinking
 * the bottle gives the level back (to the drinker, whoever that is), so Strength can be handed to another player this
 * way. A player with no Strength left has nothing to withdraw.
 *
 * <p>Everything runs on the main thread in one go, so nothing can interleave: the batch is made first (nothing
 * changed yet if that fails), then the Strength is reduced, then the bottles are handed out. All bottles of one
 * withdrawal are one batch, so they stack. The room was counted
 * beforehand, so the bottles fit; should that ever be wrong, the rest drops at the player's feet instead of being
 * lost. Withdrawing needs the module {@code items}, because only it knows how a bottle looks and is recognised.
 *
 * <p>NOT COMPILED AND NOT RUN against Paper 26.3.
 */
public final class StrengthWithdrawHandler {

    private final StrengthService strength;
    private final BottleRegistry registry;
    private final MessageService messages;

    public StrengthWithdrawHandler(StrengthService strength, BottleRegistry registry, MessageService messages) {
        this.strength = strength;
        this.registry = registry;
        this.messages = messages;
    }

    public void withdraw(Player player, int requested) {
        UUID id = player.getUniqueId();
        if (!registry.available()) {
            messages.send(player, "withdraw.unavailable");
            return;
        }
        Optional<Integer> level = strength.find(id);
        if (level.isEmpty()) {
            messages.send(player, "error.not-loaded", ph("player", player.getName()));
            return;
        }
        StrengthWithdrawal.Plan plan =
                StrengthWithdrawal.plan(level.get(), strength.rules().min(), requested, room(player));
        switch (plan.outcome()) {
            case NOTHING_TO_WITHDRAW -> messages.send(player, "withdraw.none");
            case TOO_MUCH -> messages.send(player, "withdraw.too-much", ph("max", plan.limit()));
            case NO_SPACE -> messages.send(player, "withdraw.no-space", ph("free", plan.limit()));
            case OK -> hand(player, plan.amount());
        }
    }

    private void hand(Player player, int amount) {
        List<ItemStack> batch = registry.createBatch(amount);
        if (batch.isEmpty()) {
            messages.send(player, "withdraw.unavailable"); // nothing was changed yet
            return;
        }
        StrengthChange change = strength.add(player.getUniqueId(), -amount, StrengthReason.WITHDRAW);
        int taken = change.oldValue() - change.newValue();
        if (taken <= 0) {
            messages.send(player, "withdraw.none");
            return;
        }
        // Hand out exactly as many bottles as levels were really taken, never more. The batch records its size, which is
        // what the database lets be drunk, so a smaller number needs a new batch.
        List<ItemStack> handOut = taken == amount ? batch : registry.createBatch(taken);
        for (ItemStack stack : handOut) {
            player.getInventory().addItem(stack).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
        messages.send(player, "withdraw.done", ph("amount", taken), ph("value", change.newValue()));
    }

    /**
     * How many more bottles of a new batch fit into the inventory. Every empty slot holds a full stack. Existing stacks
     * only count when a new bottle would merge with them: with duplication protection on a new batch has its own serial
     * and never merges, with protection off all bottles are identical. That is found out by comparing two freshly made
     * batches, so no setting needs to be known here.
     */
    private int room(Player player) {
        List<ItemStack> first = registry.createBatch(1);
        List<ItemStack> second = registry.createBatch(1);
        if (first.isEmpty() || second.isEmpty()) {
            return 0;
        }
        ItemStack sample = first.get(0);
        boolean merges = sample.isSimilar(second.get(0));
        int room = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType().isAir()) {
                room += sample.getMaxStackSize();
            } else if (merges && stack.isSimilar(sample)) {
                room += Math.max(0, stack.getMaxStackSize() - stack.getAmount());
            }
        }
        return room;
    }
}
