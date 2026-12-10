package com.danrus.pas.loaders.neoforge;

import com.danrus.pas.PlayerArmorStandsClient;
import com.danrus.pas.commands.PasCommandsRegistrar;
import com.danrus.pas.config.YaclConfig;
import com.danrus.pas.render.gui.DummyConfigScreen;
import com.danrus.pas.utils.mc.Id;
import com.danrus.pas.utils.mc.ModUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod(value = PlayerArmorStandsClient.MOD_ID, dist = Dist.CLIENT)
public class NeoforgeEntrypoint {

    public NeoforgeEntrypoint(IEventBus modBus, ModContainer container) {
        NeoforgeLolMemeManager memeManager = new NeoforgeLolMemeManager();
        modBus.addListener(AddClientReloadListenersEvent.class, event -> event.addListener(Id.pas("lol"), memeManager));
        PlayerArmorStandsClient.initialize(new NeoforgePlatform(), memeManager);

        container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> {
            if (ModUtils.isModLoaded(ModUtils.YACL_MOD_ID)) {
                return YaclConfig.getConfigScreen(parent);
            }
            return new DummyConfigScreen(parent);
        });

        modBus.addListener(this::addPacks);
        NeoForge.EVENT_BUS.addListener(this::registerClientCommands);
        NeoForge.EVENT_BUS.addListener(this::enableDefaultPack);
    }

    private void addPacks(AddPackFindersEvent event) {
        for (String packName : PlayerArmorStandsClient.RPS) {
            event.addPackFinders(
                    packLocation(packName),
                    PackType.CLIENT_RESOURCES,
                    Component.translatable("pas.rp." + packName),
                    PackSource.BUILT_IN,
                    false,
                    Pack.Position.TOP
            );
        }
    }

    /**
     * NeoForge never enables an optional client pack on its own, and a required one can't be
     * turned off. So enable the default pack once and leave the player's choice alone after that.
     */
    private void enableDefaultPack(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen)) return;

        Path marker = ModUtils.getGameDir().resolve("pas/default_pack_enabled");
        if (Files.exists(marker)) return;

        try {
            Files.createDirectories(marker.getParent());
            Files.createFile(marker);
        } catch (IOException e) {
            PlayerArmorStandsClient.LOGGER.error("Failed to create {}", marker, e);
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        String packId = "mod/" + packLocation(PlayerArmorStandsClient.DEFAULT_RP);
        minecraft.execute(() -> {
            if (minecraft.getResourcePackRepository().addPack(packId)) {
                minecraft.options.updateResourcePacks(minecraft.getResourcePackRepository());
            }
        });
    }

    private static Identifier packLocation(String packName) {
        return Id.pas("resourcepacks/" + packName);
    }

    private void registerClientCommands(RegisterClientCommandsEvent event) {
        new PasCommandsRegistrar<CommandSourceStack>().register(event.getDispatcher());
    }
}
