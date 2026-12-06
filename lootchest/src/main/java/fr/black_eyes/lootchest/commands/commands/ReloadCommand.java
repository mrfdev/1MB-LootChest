package fr.black_eyes.lootchest.commands.commands;

import java.util.List;

import fr.black_eyes.lootchest.Messages;

import org.bukkit.command.CommandSender;

import fr.black_eyes.lootchest.Main;
import fr.black_eyes.lootchest.commands.ArgType;
import fr.black_eyes.lootchest.commands.SubCommand;

public class ReloadCommand extends SubCommand {
	private static final String WARN_UNLOADED = "--warn-unloaded";
	
	public ReloadCommand() {
		super("reload", List.of(), List.of(ArgType.STRING));
	}

	@Override
	public String getUsage() {
		return "/lc reload [" + WARN_UNLOADED + "]";
	}

	@Override
	public List<String> getTabList(String[] args) {
		return args.length == 2 ? List.of(WARN_UNLOADED) : List.of();
	}
	
	@Override
	protected void onCommand(CommandSender sender, String[] args) {
		boolean warnUnloaded = args.length == 2;
		if (warnUnloaded && !WARN_UNLOADED.equals(args[1])) {
			Messages.send(sender, "<#f38ba8>Usage: <#bac2de>[Usage]", "[Usage]", getUsage());
			return;
		}
		Main main = Main.getInstance();
		Runnable failure = () -> Messages.msg(sender, "PluginReloadFailed");
		Runnable committedActivationFailure = () -> Messages.msg(sender, "PluginReloadActivationFailed");
		if (!main.reloadLootChests(
					warnUnloaded,
				() -> {
					if (main.hasInactiveSavedChestDefinitions()) {
						Messages.msg(
								sender,
								"PluginReloadedWithIssues",
								"[Rejected]", Integer.toString(main.getConfigFiles().getRejectedChestDefinitions().size()),
								"[Deferred]", Integer.toString(main.getUnavailableChestDefinitions().size()),
								"[Failed]", Integer.toString(main.getFailedChestDefinitions().size()));
					} else {
						Messages.msg(sender, "PluginReloaded", " ", " ");
					}
				},
				failure,
				committedActivationFailure)) {
			failure.run();
		}
	}
}
