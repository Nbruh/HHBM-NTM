package com.hbm.addons;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

public class AddonsCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "aggro";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/aggro <status|reset>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {

        if (!AddonsConfig.systemEnabled) {
            sender.addChatMessage(new ChatComponentText("System is off in cfg.")
                    .setChatStyle(new net.minecraft.util.ChatStyle().setColor(EnumChatFormatting.RED)));
            return;
        }

        if (!(sender instanceof EntityPlayer)) {
            sender.addChatMessage(new ChatComponentText("This command is for players only.")
                    .setChatStyle(new net.minecraft.util.ChatStyle().setColor(EnumChatFormatting.RED)));
            return;
        }

        EntityPlayer player = (EntityPlayer) sender;

        if (args.length == 0) {
            sender.addChatMessage(new ChatComponentText("Usage: /aggro status or /aggro reset")
                    .setChatStyle(new net.minecraft.util.ChatStyle().setColor(EnumChatFormatting.YELLOW)));
            return;
        }

        String subCommand = args[0].toLowerCase();

        if ("status".equals(subCommand)) {
            int pts = AggressionManager.getPoints(player);
            int lvl = AggressionManager.getAggroLevel(player);
            sender.addChatMessage(new ChatComponentText("Aggro level: " + lvl + " (" + pts + " points)")
                    .setChatStyle(new net.minecraft.util.ChatStyle().setColor(EnumChatFormatting.GREEN)));
        } else if ("reset".equals(subCommand)) {
            AggressionManager.resetPlayer(player);
            sender.addChatMessage(new ChatComponentText("Aggro reset. Your items stay counted — new loot only.")
                    .setChatStyle(new net.minecraft.util.ChatStyle().setColor(EnumChatFormatting.GOLD)));
        } else {
            sender.addChatMessage(new ChatComponentText("Unknown argument. Use: /aggro status or /aggro reset")
                    .setChatStyle(new net.minecraft.util.ChatStyle().setColor(EnumChatFormatting.DARK_RED)));
        }
    }
}