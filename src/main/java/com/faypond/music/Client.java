package com.faypond.music;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "faypondmusic", value = Dist.CLIENT)
public class Client {
    // Para añadir canciones: nombre aquí + .ogg en assets/.../sounds + entrada en sounds.json
    static final String[] SONGS = {"descubrimiento", "ámbar", "ambar"};
    static Song current;

    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent e) {
        var music = Commands.literal("music").executes(c -> {
            for (String s : new String[]{"descubrimiento", "ámbar"})
                c.getSource().sendSuccess(() -> Component.literal("♪ /music " + s)
                        .withStyle(st -> st.withColor(0xFFD83D)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/music " + s))), false);
            return 1;
        });
        for (String s : SONGS)
            music.then(Commands.literal(s)
                    .executes(c -> play(s, ""))
                    .then(Commands.argument("texto", StringArgumentType.greedyString())
                            .executes(c -> play(s, StringArgumentType.getString(c, "texto")))));
        e.getDispatcher().register(music);
        e.getDispatcher().register(Commands.literal("stopmusic").executes(c -> {
            if (current != null) current.fadeOut();
            Cinematic.stop();
            Title.clear();
            return 1;
        }));
    }

    static int play(String name, String text) {
        Minecraft mc = Minecraft.getInstance();
        if (current != null) current.fadeOut();
        mc.getMusicManager().stopPlaying();
        // calla la música y los tocadiscos que ya estuvieran sonando
        mc.getSoundManager().stop(null, SoundSource.MUSIC);
        mc.getSoundManager().stop(null, SoundSource.RECORDS);
        boolean ambar = !name.equals("descubrimiento");
        // quita las comillas si se escriben alrededor del texto
        text = text.trim().replaceAll("^[\"“”]+|[\"“”]+$", "");
        if (ambar && text.isEmpty()) text = "Ámbar reyno de las arenas";
        current = new Song(ambar ? "ambar" : name, ambar);
        mc.getSoundManager().play(current);
        Title.start(text);
        Cinematic.start();
        return 1;
    }

    // Mientras suena una canción del mod, no entra ninguna otra música
    @SubscribeEvent
    public static void muteOthers(PlaySoundEvent e) {
        var sound = e.getSound();
        if (sound == null || sound instanceof Song || (current == null && !Cinematic.active())) return;
        if (sound.getSource() == SoundSource.MUSIC || sound.getSource() == SoundSource.RECORDS) e.setSound(null);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            if (current != null) mc.getSoundManager().stop(current);
            current = null;
            Cinematic.stop();
            Title.clear();
            return;
        }
        if (mc.isPaused()) return;
        if (current != null) {
            mc.getMusicManager().stopPlaying(); // que no se mezcle la música de Minecraft
            if (current.age > 40 && !mc.getSoundManager().isActive(current)) current = null;
            else current.age++;
        }
        Title.tick();
        Cinematic.tick();
    }

    @SubscribeEvent
    public static void hideHud(RenderGuiOverlayEvent.Pre e) {
        if (Cinematic.active() && !e.getOverlay().id().getNamespace().equals("faypondmusic")) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void noClicks(InputEvent.InteractionKeyMappingTriggered e) {
        if (Cinematic.active()) {
            e.setSwingHand(false);
            e.setCanceled(true);
        }
    }
}
