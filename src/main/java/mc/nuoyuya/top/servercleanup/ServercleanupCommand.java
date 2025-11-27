package mc.nuoyuya.top.servercleanup;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ServercleanupCommand implements CommandExecutor, TabCompleter {
    private final Servercleanup plugin;

    public ServercleanupCommand(Servercleanup plugin) {
        this.plugin = plugin;
    }

    @Override
    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (!sender.hasPermission("servercleanup.cleanup")) {
            return completions;
        }

        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("now", "set", "settime", "gettime", "getsetting", "reload");
            for (String subCommand : subCommands) {
                if (subCommand.toLowerCase().startsWith(args[0].toLowerCase())) {
                    completions.add(subCommand);
                }
            }
        } else if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "set":
                    if ("item".startsWith(args[1].toLowerCase())) {
                        completions.add("item");
                    }
                    if ("exp".startsWith(args[1].toLowerCase())) {
                        completions.add("exp");
                    }
                    break;
            }
        } else if (args.length == 3) {
            if ("set".equalsIgnoreCase(args[0])) {
                if ("true".startsWith(args[2].toLowerCase())) {
                    completions.add("true");
                }
                if ("false".startsWith(args[2].toLowerCase())) {
                    completions.add("false");
                }
            }
        }
        Collections.sort(completions);
        return completions;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (args.length == 0) {
            显示帮助(sender);
            return true;
        }

        if (!sender.hasPermission("servercleanup.cleanup")) {
            sender.sendMessage(ChatColor.RED + "你没有权限使用此命令！");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "now":
                plugin.执行清理();
                sender.sendMessage(ChatColor.GREEN + "已执行立即清理！");
                break;

            case "set":
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "用法: /cleanup set <item/exp> <true/false>");
                    return true;
                }
                String target = args[1];
                boolean value = Boolean.parseBoolean(args[2]);

                if (!target.equalsIgnoreCase("item") && !target.equalsIgnoreCase("exp")) {
                    sender.sendMessage(ChatColor.RED + "目标必须是 item 或 exp！");
                    return true;
                }

                plugin.设置清理目标(target, value);
                String targetName = target.equalsIgnoreCase("item") ? "掉落物" : "经验球";
                String valueText = value ? "开启" : "关闭";
                String message = plugin.getConfig().getString("消息配置.目标修改消息", "&6【服务器清理bot】：&a清理目标已修改为{target}")
                        .replace("{target}", targetName + "：" + valueText)
                        .replace("&", "§");
                sender.sendMessage(message);
                break;

            case "settime":
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "用法: /cleanup settime <时间(分钟)>");
                    return true;
                }
                try {
                    int minutes = Integer.parseInt(args[1]);
                    if (minutes < 1) {
                        sender.sendMessage(ChatColor.RED + "清理间隔必须大于0分钟！");
                        return true;
                    }
                    plugin.设置清理间隔(minutes);
                    String timeMessage = plugin.getConfig().getString("消息配置.间隔修改消息", "&6【服务器清理插件】：&a清理时间间隔已修改为{sweeptime}分钟")
                            .replace("{sweeptime}", String.valueOf(minutes))
                            .replace("&", "§");
                    sender.sendMessage(timeMessage);
                } catch (NumberFormatException e) {
                    sender.sendMessage(ChatColor.RED + "请输入有效的数字！");
                }
                break;

            case "gettime":
                int currentTime = plugin.getConfig().getInt("清理间隔时间.时间间隔", 10);
                sender.sendMessage(ChatColor.GREEN + "当前清理间隔: " + ChatColor.YELLOW + currentTime + " 分钟");
                break;

            case "getsetting":
                boolean cleanItems = plugin.getConfig().getBoolean("清理的目标.掉落物", true);
                boolean cleanExp = plugin.getConfig().getBoolean("清理的目标.经验球", true);
                List<String> excludedItems = plugin.getConfig().getStringList("清理的目标.排除物品");
                sender.sendMessage(ChatColor.GOLD + "=== 当前清理设置 ===");
                sender.sendMessage(ChatColor.AQUA + "清理掉落物: " + (cleanItems ? ChatColor.GREEN + "是" : ChatColor.RED + "否"));
                sender.sendMessage(ChatColor.AQUA + "清理经验球: " + (cleanExp ? ChatColor.GREEN + "是" : ChatColor.RED + "否"));
                sender.sendMessage(ChatColor.AQUA + "清理间隔: " + ChatColor.YELLOW + plugin.getConfig().getInt("清理间隔时间.时间间隔") + " 分钟");
                sender.sendMessage(ChatColor.AQUA + "排除物品: " + ChatColor.YELLOW + excludedItems.toString());
                break;

            case "reload":
                plugin.完全重载插件();
                sender.sendMessage(ChatColor.GREEN + "配置已重新加载！");
                break;

            default:
                显示帮助(sender);
                break;
        }
        return true;
    }

    private void 显示帮助(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== 服务器清理插件帮助 ===");
        sender.sendMessage(ChatColor.AQUA + "/cleanup" + ChatColor.GRAY + " - 查看帮助");
        sender.sendMessage(ChatColor.AQUA + "/cleanup now" + ChatColor.GRAY + " - 立即清除所有掉落物和经验球");
        sender.sendMessage(ChatColor.AQUA + "/cleanup set <item/exp> <true/false>" + ChatColor.GRAY + " - 设置是否清理物品或经验球");
        sender.sendMessage(ChatColor.AQUA + "/cleanup settime <时间>" + ChatColor.GRAY + " - 设置清理时间间隔(分钟)");
        sender.sendMessage(ChatColor.AQUA + "/cleanup gettime" + ChatColor.GRAY + " - 查看清理时间间隔");
        sender.sendMessage(ChatColor.AQUA + "/cleanup getsetting" + ChatColor.GRAY + " - 查看当前设置");
        sender.sendMessage(ChatColor.AQUA + "/cleanup reload" + ChatColor.GRAY + " - 重新加载配置文件");
    }
}