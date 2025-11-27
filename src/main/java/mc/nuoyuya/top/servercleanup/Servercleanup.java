package mc.nuoyuya.top.servercleanup;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collection;
import java.util.List;

public final class Servercleanup extends JavaPlugin {
    private static Servercleanup instance;
    private int sweepTime;
    private BukkitRunnable sweepTask;

    @Override
    public void onEnable() {
        instance = this;
        保存默认配置();
        初始化插件();
        getLogger().info("服务器清理插件已启用~~~清理间隔：" + sweepTime + "分钟");
    }

    @Override
    public void onDisable() {
        禁用插件();
        getLogger().info("服务器清理插件已禁用");
    }

    public void 初始化插件() {
        重新加载配置();

        ServercleanupCommand commandExecutor = new ServercleanupCommand(this);
        this.getCommand("cleanup").setExecutor(commandExecutor);
        this.getCommand("cleanup").setTabCompleter(commandExecutor);

        开始清理任务();
    }

    public void 禁用插件() {
        if (sweepTask != null) {
            sweepTask.cancel();
            sweepTask = null;
        }

        Bukkit.getScheduler().cancelTasks(this);

        this.getCommand("cleanup").setExecutor(null);
        this.getCommand("cleanup").setTabCompleter(null);
    }

    public void 完全重载插件() {
        getLogger().info("开始重新加载服务器清理插件...");
        禁用插件();
        初始化插件();
        getLogger().info("服务器清理插件重载完成！");
    }

    private void 保存默认配置() {
        saveDefaultConfig();
    }

    public void 重新加载配置() {
        reloadConfig();
        FileConfiguration config = getConfig();
        sweepTime = config.getInt("清理间隔时间.时间间隔", 10);
    }

    public void 开始清理任务() {
        if (sweepTask != null) {
            sweepTask.cancel();
        }

        if (!getConfig().getBoolean("清理间隔时间.自动清理", true)) {
            getLogger().info("服务器清理插件未开启自动清理");
            return;
        }

        sweepTask = new 主清理任务();
        long intervalTicks = sweepTime * 60L * 20L;
        sweepTask.runTaskTimer(this, intervalTicks, intervalTicks);
    }

    private void 执行倒计时() {
        String warningMessage = getConfig().getString("消息配置.警告消息", "&6【服务器清理bot】：&c清理将在30秒后开始，bot不长眼，请及时清理重要物品！");
        Bukkit.broadcastMessage(warningMessage.replace("&", "§"));

        new 警告任务("警告消息10秒", "&6【服务器清理bot】：&c清理将在10秒后开始").runTaskLater(this, 20 * 20L);
        new 警告任务("警告消息3秒", "&6【服务器清理bot】：&c清理将在3秒后开始").runTaskLater(this, 27 * 20L);
        new 警告任务("警告消息2秒", "&6【服务器清理bot】：&c清理将在2秒后开始").runTaskLater(this, 28 * 20L);
        new 警告任务("警告消息1秒", "&6【服务器清理bot】：&c清理将在1秒后开始").runTaskLater(this, 29 * 20L);

        new 清理执行任务().runTaskLater(this, 30 * 20L);
    }

    public void 执行清理() {
        int itemCount = 0;
        int expCount = 0;

        String cleaningMessage = getConfig().getString("消息配置.清理中消息", "&6【服务器清理bot】：&a正在清理中...");
        Bukkit.broadcastMessage(cleaningMessage.replace("&", "§"));

        boolean cleanItems = getConfig().getBoolean("清理的目标.掉落物", true);
        boolean cleanExp = getConfig().getBoolean("清理的目标.经验球", true);
        List<String> excludedItems = getConfig().getStringList("清理的目标.排除物品");

        for (World world : Bukkit.getWorlds()) {
            if (cleanItems) {
                Collection<Item> items = world.getEntitiesByClass(Item.class);
                for (Item item : items) {
                    if (!是否被排除(item, excludedItems)) {
                        item.remove();
                        itemCount++;
                    }
                }
            }

            if (cleanExp) {
                Collection<ExperienceOrb> expOrbs = world.getEntitiesByClass(ExperienceOrb.class);
                expCount += expOrbs.size();
                expOrbs.forEach(ExperienceOrb::remove);
            }
        }

        String completedMessage = getConfig().getString("消息配置.完成消息", "&6【服务器清理bot】：&a清理完成{item_count}个物品和{exp_count}个经验球");
        completedMessage = completedMessage.replace("{item_count}", String.valueOf(itemCount))
                .replace("{exp_count}", String.valueOf(expCount))
                .replace("&", "§");
        Bukkit.broadcastMessage(completedMessage);
    }

    private boolean 是否被排除(Item item, List<String> excludedItems) {
        String itemId = item.getItemStack().getType().getKey().toString();
        return excludedItems.contains(itemId);
    }

    public void 设置清理间隔(int minutes) {
        getConfig().set("清理间隔时间.时间间隔", minutes);
        saveConfig();
        重新加载配置();
        开始清理任务();
    }

    public void 设置清理目标(String target, boolean value) {
        if (target.equalsIgnoreCase("item")) {
            getConfig().set("清理的目标.掉落物", value);
        } else if (target.equalsIgnoreCase("exp")) {
            getConfig().set("清理的目标.经验球", value);
        }
        saveConfig();
    }

    public static Servercleanup getInstance() {
        return instance;
    }

    private class 主清理任务 extends BukkitRunnable {
        @Override
        public void run() {
            执行倒计时();
        }
    }

    private class 警告任务 extends BukkitRunnable {
        private final String 配置路径;
        private final String 默认消息;

        public 警告任务(String 配置路径, String 默认消息) {
            this.配置路径 = 配置路径;
            this.默认消息 = 默认消息;
        }

        @Override
        public void run() {
            String message = getConfig().getString("消息配置." + 配置路径, 默认消息);
            Bukkit.broadcastMessage(message.replace("&", "§"));
        }
    }

    private class 清理执行任务 extends BukkitRunnable {
        @Override
        public void run() {
            执行清理();
        }
    }
}