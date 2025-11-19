package mc.nuoyuya.top.servercleanup;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collection;

public final class Servercleanup extends JavaPlugin {
    private static Servercleanup instance;
    private int sweepTime; // 清理间隔时间（分钟）
    private BukkitRunnable sweepTask; // 清理任务

    @Override
    public void onEnable() {
        // Plugin startup logic
        instance = this;
        保存默认配置();
        重新加载配置();

        //注册清理命令
        this.getCommand("cleanup").setExecutor(new ServercleanupCommand(this));

        //启动清理任务
        开始清理任务();

        getLogger().info("服务器清理插件已启用~清理间隔：" + sweepTime + "分钟");
    }

    @Override
    public void onDisable() {
        if (sweepTask != null) {
            sweepTask.cancel();
        }
        getLogger().info("服务器清理插件已禁用");
    }

    private void 保存默认配置() {
        saveDefaultConfig();
    }

    // 改为公共方法
    public void 重新加载配置() {
        reloadConfig();
        FileConfiguration config = getConfig();
        sweepTime = config.getInt("清理间隔时间.时间间隔", 10);
    }

    // 改为公共方法
    public void 开始清理任务() {
        // 取消现有任务
        if (sweepTask != null) {
            sweepTask.cancel();
        }

        //检查清理任务是否开启
        if (!getConfig().getBoolean("清理间隔时间.自动清理", true)) {
            getLogger().info("服务器清理插件未开启自动清理");
            return;
        }

        sweepTask = new BukkitRunnable() {
            @Override
            public void run() {
                // 清理警告
                String warningMessage = getConfig().getString("消息配置.警告消息", "&6【服务器清理插件】：&c清理将在30秒后开始，请及时清理重要物品！");
                Bukkit.broadcastMessage(warningMessage.replace("&", "§"));

                // 30秒后执行清理
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        执行清理();
                    }
                }.runTaskLater(Servercleanup.this, 30 * 20L); // 30秒 = 30 * 20 tick
            }
        };

        // 启动定时任务 (20 tick = 1秒)
        long intervalTicks = sweepTime * 60L * 20L;
        sweepTask.runTaskTimer(this, intervalTicks - (30 * 20L), intervalTicks);
    }

    public void 执行清理() {
        int itemCount = 0;
        int expCount = 0;

        // 发送清理中消息
        String cleaningMessage = getConfig().getString("消息配置.清理中消息", "&6【服务器清理插件】：&a正在清理中...");
        Bukkit.broadcastMessage(cleaningMessage.replace("&", "§"));

        // 获取配置
        boolean cleanItems = getConfig().getBoolean("清理的目标.掉落物", true);
        boolean cleanExp = getConfig().getBoolean("清理的目标.经验球", true);

        for (World world : Bukkit.getWorlds()) {
            // 清理掉落物
            if (cleanItems) {
                Collection<Item> items = world.getEntitiesByClass(Item.class);
                itemCount += items.size();
                items.forEach(Item::remove);
            }

            // 清理经验球
            if (cleanExp) {
                Collection<ExperienceOrb> expOrbs = world.getEntitiesByClass(ExperienceOrb.class);
                expCount += expOrbs.size();
                expOrbs.forEach(ExperienceOrb::remove);
            }
        }

        // 发送完成消息
        String completedMessage = getConfig().getString("消息配置.完成消息", "&6【服务器清理插件】：&a清理完成{item_count}个物品和{exp_count}个经验球");
        completedMessage = completedMessage.replace("{item_count}", String.valueOf(itemCount))
                .replace("{exp_count}", String.valueOf(expCount))
                .replace("&", "§");
        Bukkit.broadcastMessage(completedMessage);
    }

    public void 设置清理间隔(int minutes) {
        getConfig().set("清理间隔时间.时间间隔", minutes);
        saveConfig();
        重新加载配置();
        开始清理任务(); // 重新启动任务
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
}