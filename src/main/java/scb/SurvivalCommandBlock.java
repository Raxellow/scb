package scb;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CommandBlock;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;

public class SurvivalCommandBlock extends JavaPlugin implements Listener {
    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

       private boolean allowed(Player player, Block block) {
        boolean tag = player.getScoreboardTags().contains("scb_user");
        boolean marker = block.getWorld().getEntitiesByClass(Marker.class).stream()
            .anyMatch(m -> m.getScoreboardTags().contains("scb_block")
                && m.getLocation().getBlock().equals(block));
        if (!tag || !marker) {
            player.sendMessage(Component.text("SCB check: tag=" + tag + " marker=" + marker));
        }
        return tag && marker && block.getType() == Material.COMMAND_BLOCK;
    }

    @EventHandler
    public void onClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (block != null && block.getType() == Material.COMMAND_BLOCK) {
    player.sendMessage(Component.text("SCB click: allowed=" + allowed(player, block)
        + " sneaking=" + player.isSneaking()));
}
        // Sneak to place things against the block; op + creative gets the normal screen.
        if (block == null || player.isSneaking() || !allowed(player, block)) return;
        if (player.isOp() && player.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);

        String current = ((CommandBlock) block.getState()).getCommand();
        DialogInput input = DialogInput.text("command", Component.text("Command"))
            .initial(current).maxLength(32500).width(300).build();
        ActionButton save = ActionButton.builder(Component.text("Save"))
            .action(DialogAction.customClick((view, audience) -> {
                String command = view.getText("command");
                if (command == null || !allowed(player, block)) return;
                CommandBlock state = (CommandBlock) block.getState();
                state.setCommand(command);
                state.update();
                player.sendMessage(Component.text("Command saved!"));
            }, ClickCallback.Options.builder().uses(1).build()))
            .build();
        ActionButton cancel = ActionButton.builder(Component.text("Cancel")).build();

        player.showDialog(Dialog.create(b -> b.empty()
            .base(DialogBase.builder(Component.text("Survival Command Block"))
                .inputs(List.of(input)).build())
            .type(DialogType.confirmation(save, cancel))));
    }
}
