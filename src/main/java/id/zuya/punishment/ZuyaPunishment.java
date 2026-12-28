package id.zuya.punishment;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.*;

public final class ZuyaPunishment extends JavaPlugin implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final SimpleDateFormat FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private PunishData data;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.data = new PunishData(this);
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("ZuyaPunishment enabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase(Locale.ROOT);
        switch (name) {
            case "ban" -> cmdBan(sender, args);
            case "tempban" -> cmdTempban(sender, args);
            case "unban" -> cmdUnban(sender, args);
            case "kick" -> cmdKick(sender, args);
            case "mute" -> cmdMute(sender, args);
            case "tempmute" -> cmdTempmute(sender, args);
            case "unmute" -> cmdUnmute(sender, args);
            case "warn" -> cmdWarn(sender, args);
            case "history" -> cmdHistory(sender, args);
            case "punish" -> cmdPunish(sender, args);
            default -> sender.sendMessage("Perintah tidak dikenal.");
        }
        return true;
    }

    private void cmdBan(CommandSender sender, String[] args) {
        if (args.length < 1) { sender.sendMessage("Usage: /ban <pemain> [alasan]"); return; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "Tidak ada alasan";
        data.ban(target.getUniqueId(), target.getName() == null ? args[0] : target.getName(), reason, sender.getName(), 0L);
        if (target.isOnline() && target.getPlayer() != null) target.getPlayer().kick(mm("<red>Kamu telah diban.\n<gray>Alasan: <white>" + reason));
        broadcast("<red>BAN <white>" + args[0] + " <gray>oleh " + sender.getName() + " | " + reason);
    }

    private void cmdTempban(CommandSender sender, String[] args) {
        if (args.length < 2) { sender.sendMessage("Usage: /tempban <pemain> <durasi> [alasan]"); return; }
        long ms = parseDuration(args[1]);
        if (ms <= 0) { sender.sendMessage("Durasi tidak valid."); return; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String reason = args.length > 2 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : "Tidak ada alasan";
        long until = System.currentTimeMillis() + ms;
        data.ban(target.getUniqueId(), target.getName() == null ? args[0] : target.getName(), reason, sender.getName(), until);
        if (target.isOnline() && target.getPlayer() != null) target.getPlayer().kick(mm("<red>Kamu diban sementara.\n<gray>Alasan: <white>" + reason));
        broadcast("<red>TEMPBAN <white>" + args[0] + " <gray>(" + args[1] + ")");
    }

    private void cmdUnban(CommandSender sender, String[] args) {
        if (args.length < 1) { sender.sendMessage("Usage: /unban <pemain>"); return; }
        data.unban(Bukkit.getOfflinePlayer(args[0]).getUniqueId(), sender.getName());
        broadcast("<green>UNBAN <white>" + args[0]);
    }

    private void cmdKick(CommandSender sender, String[] args) {
        if (args.length < 1) { sender.sendMessage("Usage: /kick <pemain> [alasan]"); return; }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) { sender.sendMessage("Pemain tidak online."); return; }
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "Tidak ada alasan";
        target.kick(mm("<red>Kamu di-kick.\n<gray>Alasan: <white>" + reason));
        broadcast("<yellow>KICK <white>" + target.getName());
    }

    private void cmdMute(CommandSender sender, String[] args) {
        if (args.length < 1) { sender.sendMessage("Usage: /mute <pemain> [alasan]"); return; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "Tidak ada alasan";
        data.mute(target.getUniqueId(), target.getName() == null ? args[0] : target.getName(), reason, sender.getName(), 0L);
        broadcast("<dark_red>MUTE <white>" + args[0]);
    }

    private void cmdTempmute(CommandSender sender, String[] args) {
        if (args.length < 2) { sender.sendMessage("Usage: /tempmute <pemain> <durasi> [alasan]"); return; }
        long ms = parseDuration(args[1]);
        if (ms <= 0) { sender.sendMessage("Durasi tidak valid."); return; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String reason = args.length > 2 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : "Tidak ada alasan";
        data.mute(target.getUniqueId(), target.getName() == null ? args[0] : target.getName(), reason, sender.getName(), System.currentTimeMillis() + ms);
        broadcast("<dark_red>TEMPMUTE <white>" + args[0] + " <gray>(" + args[1] + ")");
    }

    private void cmdUnmute(CommandSender sender, String[] args) {
        if (args.length < 1) { sender.sendMessage("Usage: /unmute <pemain>"); return; }
        data.unmute(Bukkit.getOfflinePlayer(args[0]).getUniqueId(), sender.getName());
        broadcast("<green>UNMUTE <white>" + args[0]);
    }

    private void cmdWarn(CommandSender sender, String[] args) {
        if (args.length < 2) { sender.sendMessage("Usage: /warn <pemain> <alasan>"); return; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        data.warn(target.getUniqueId(), target.getName() == null ? args[0] : target.getName(), reason, sender.getName());
        if (target.isOnline() && target.getPlayer() != null) target.getPlayer().sendMessage(mm("<red><bold>PERINGATAN: <reset><white>" + reason));
        broadcast("<gold>WARN <white>" + args[0] + " <gray>| " + reason);
    }

    private void cmdHistory(CommandSender sender, String[] args) {
        if (args.length < 1) { sender.sendMessage("Usage: /history <pemain>"); return; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        List<PunishData.Entry> list = data.history(target.getUniqueId());
        if (list.isEmpty()) { sender.sendMessage("Tidak ada riwayat."); return; }
        sender.sendMessage("=== Riwayat " + args[0] + " ===");
        for (PunishData.Entry e : list) {
            String until = e.until == 0 ? "permanen" : FMT.format(new Date(e.until));
            sender.sendMessage(FMT.format(new Date(e.time)) + " | " + e.type + " | " + e.reason + " | by " + e.staff + " | sampai " + until);
        }
    }

    private void cmdPunish(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Hanya untuk pemain."); return; }
        if (args.length < 1) { sender.sendMessage("Usage: /punish <pemain>"); return; }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) { sender.sendMessage("Pemain tidak online."); return; }
        openMenu(p, target);
    }

    private void openMenu(Player staff, Player target) {
        String info = "<gray>Target: <white>" + target.getName()
            + "\n<gray>Health: <white>" + (int) target.getHealth() + "/20"
            + "\n<gray>Dunia: <white>" + target.getWorld().getName();

        List<ActionButton> buttons = List.of(
            button("<red>Ban Permanen", "Ban selamanya", (v, a) -> {
                data.ban(target.getUniqueId(), target.getName(), "Ban dari menu", staff.getName(), 0L);
                target.kick(mm("<red>Kamu telah diban."));
                msg(staff, "<red>BAN <white>" + target.getName());
            }),
            button("<gold>Tempban 1 Hari", "Ban sementara 24 jam", (v, a) -> {
                data.ban(target.getUniqueId(), target.getName(), "Tempban 1 hari", staff.getName(), System.currentTimeMillis() + 86400000L);
                target.kick(mm("<red>Kamu diban 1 hari."));
                msg(staff, "<gold>TEMPBAN <white>" + target.getName());
            }),
            button("<yellow>Kick", "Kick dari server", (v, a) -> {
                target.kick(mm("<red>Kamu di-kick."));
                msg(staff, "<yellow>KICK <white>" + target.getName());
            }),
            button("<dark_red>Mute Permanen", "Mute selamanya", (v, a) -> {
                data.mute(target.getUniqueId(), target.getName(), "Mute dari menu", staff.getName(), 0L);
                msg(staff, "<dark_red>MUTE <white>" + target.getName());
            }),
            button("<gold>Warn", "Kirim peringatan", (v, a) -> {
                data.warn(target.getUniqueId(), target.getName(), "Warn dari menu", staff.getName());
                target.sendMessage(mm("<red>PERINGATAN dari staff."));
                msg(staff, "<gold>WARN <white>" + target.getName());
            }),
            button("<aqua>History", "Lihat riwayat", (v, a) -> cmdHistory(staff, new String[]{target.getName()})),
            button("<green>Unban / Unmute", "Cabut hukuman", (v, a) -> {
                data.unban(target.getUniqueId(), staff.getName());
                data.unmute(target.getUniqueId(), staff.getName());
                msg(staff, "<hijau>Hukuman dicabut untuk <white>" + target.getName());
            })
        );

        DialogBase base = DialogBase.builder(mm("<dark_red>Punish: <white>" + target.getName()))
            .body(List.of(
                DialogBody.plainMessage(mm(info)),
                DialogBody.item(
                    new ItemStack(Material.IRON_SWORD),
                    DialogBody.plainMessage(mm("<gray>Klik tombol di bawah untuk menjalankan hukuman.")),
                    false, false, 16, 16
                )
            ))
            .canCloseWithEscape(true)
            .pause(false)
            .build();

        DialogType type = DialogType.multiAction(buttons)
            .columns(2)
            .exitAction(ActionButton.builder(mm("<red>Tutup")).build())
            .build();

        staff.showDialog(Dialog.create(f -> f.empty().base(base).type(type)));
    }

    private static ActionButton button(String label, String tip, DialogActionCallback cb) {
        ClickCallback.Options opts = ClickCallback.Options.builder()
            .uses(1)
            .lifetime(Duration.ofMinutes(5))
            .build();
        return ActionButton.builder(mm(label))
            .tooltip(mm(tip))
            .width(150)
            .action(DialogAction.customClick(cb, opts))
            .build();
    }

    @EventHandler
    public void onLogin(PlayerLoginEvent e) {
        if (data.isBanned(e.getPlayer().getUniqueId())) {
            long until = data.banUntil(e.getPlayer().getUniqueId());
            e.disallow(PlayerLoginEvent.Result.KICK_BANNED, mm(until == 0 ? "<red>Kamu diban permanen." : "<red>Kamu diban sampai <white>" + FMT.format(new Date(until))));
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        if (data.isMuted(e.getPlayer().getUniqueId())) { e.setCancelled(true); e.getPlayer().sendMessage(mm("<red>Kamu sedang di-mute.")); }
    }

    private void broadcast(String msg) {
        if (!getConfig().getBoolean("broadcast-staff", true)) return;
        Component c = mm("<dark_gray>[<aqua>ZuyaPunish<dark_gray>] <reset>" + msg);
        Bukkit.getConsoleSender().sendMessage(c);
        for (Player p : Bukkit.getOnlinePlayers()) if (p.hasPermission("zuya.punish.menu")) p.sendMessage(c);
    }

    private static Component mm(String s) { return MM.deserialize(s); }

    private static void msg(Player p, String s) {
        p.sendMessage(mm("<dark_gray>[<aqua>ZuyaPunish<dark_gray>] <reset>" + s));
    }

    private static long parseDuration(String s) {
        try {
            char unit = s.charAt(s.length() - 1);
            long value = Long.parseLong(s.substring(0, s.length() - 1));
            return switch (unit) { case 's' -> value * 1000L; case 'm' -> value * 60000L; case 'h' -> value * 3600000L; case 'd' -> value * 86400000L; default -> -1; };
        } catch (Exception e) { return -1; }
    }
}
