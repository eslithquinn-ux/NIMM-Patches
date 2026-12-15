package dev.nimm.purge;

import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.*;
import org.slf4j.Logger;
import java.io.IOException;
import java.nio.file.Path;
import static net.minecraft.commands.Commands.literal;

@Mod(value="nimmerland_chestdna_purge", dist=Dist.DEDICATED_SERVER)
public final class Purge {
    private static final Logger LOG = LogUtils.getLogger();
    private Path world;
    private volatile String report, progress;
    private Thread scanner;
    private boolean queued, stopping;

    public Purge() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(this::starting);
        bus.addListener(this::commands);
        bus.addListener(this::stop);
    }

    public static LevelStorageAccess beforeWorldRead(LevelStorageAccess access) {
        Path path = access.getLevelDirectory().path().toAbsolutePath().normalize();
        try {
            Migration.startupLocked(path,line -> LOG.info("[ChestDNA Purge] {}",line));
            return access;
        } catch (IOException | RuntimeException | Error failure) {
            access.safeClose();
            throw new IllegalStateException("ChestDNA Purge blocked world startup. Check "+Migration.reports(path),failure);
        }
    }

    private void starting(ServerAboutToStartEvent event) {
        world = event.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        queued = stopping = false;
        try { report = Migration.idleStatus(world); }
        catch (IOException e) { throw new IllegalStateException("Check ChestDNA Purge recovery before opening the world",e); }
    }

    private static boolean admin(CommandSourceStack src) {
        return src.hasPermission(4) && (src.source instanceof MinecraftServer || src.source instanceof ServerPlayer);
    }

    private void commands(RegisterCommandsEvent event) {
        var dispatcher = event.getDispatcher();
        if (dispatcher.getRoot().getChild("chestdnapurge") != null)
            throw new IllegalStateException("Command /chestdnapurge already registered");
        dispatcher.register(literal("chestdnapurge").requires(Purge::admin)
            .then(literal("status").executes(c -> reply(c.getSource(),queued ? "Purge queued for next startup" :
                progress != null ? progress : "Idle. " + report)))
            .then(literal("report").executes(c -> reply(c.getSource(),report)))
            .then(literal("scan").executes(c -> request(c.getSource(),false)))
            .then(literal("start").then(literal("confirm").executes(c -> request(c.getSource(),true)))));
    }

    private int reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal("[ChestDNA Purge] " + text),false);
        return 1;
    }

    private int request(CommandSourceStack src, boolean clean) {
        if (!src.getServer().isSameThread() || world == null || stopping || queued || scanner != null && scanner.isAlive()) {
            src.sendFailure(Component.literal("Busy or shutting down. Check /chestdnapurge status."));
            return 0;
        }
        if (clean) {
            try { Migration.queue(world); }
            catch (IOException e) {
                src.sendFailure(Component.literal("Cannot queue startup purge: "+e.getMessage()));
                return 0;
            }
            queued = true;
            report = "Queued for next startup. Disable auto-restart, run /stop, then start the server once.";
            return reply(src,report);
        }
        // Preview reads only files. Never consult a player, level or registry off-thread.
        progress = "Scanning saved data";
        scanner = Thread.ofPlatform().daemon(true).name("ChestDNA scan").start(() -> {
            try {
                report = Migration.preview(world, text -> progress = text);
                LOG.info("{}",report);
            } catch (Exception e) {
                report = "Scan incomplete: " + e.getMessage();
                LOG.warn("{}",report);
            } finally { progress = null; }
        });
        return reply(src,"Read-only scan started. Live saves can change. Check /chestdnapurge report.");
    }

    private void stop(ServerStoppingEvent event) {
        stopping = true;
        if (scanner != null) scanner.interrupt();
    }
}
