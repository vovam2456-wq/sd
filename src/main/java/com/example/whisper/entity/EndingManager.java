package com.example.whisper.entity;

import com.example.whisper.EndingState;
import com.example.whisper.NameState;
import com.example.whisper.world.ChamberBuilder;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.message.SignedMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

/** Комната на Y = -45, двойник и три концовки. */
public final class EndingManager {

    private static boolean hintGiven;

    private EndingManager() {}

    public static void tick(MinecraftServer server) {
        if (!NameState.seized || NameState.ended || NameState.localUuid == null) return;

        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.getUuid().equals(NameState.localUuid)) continue;
            ServerWorld world = p.getServerWorld();

            // 1) игрок достиг Y = -45: мир перестраивается вокруг него
            if (!NameState.roomBuilt && p.getY() <= -45 && p.isOnGround()) {
                int floorY = p.getBlockY() - 1;
                NameState.roomX = p.getBlockX();
                NameState.roomY = floorY;
                NameState.roomZ = p.getBlockZ();
                ChamberBuilder.build(world, NameState.roomX, floorY, NameState.roomZ);

                DoubleEntity d = ModEntities.DOUBLE.create(world);
                if (d != null) {
                    d.setMimic(NameState.roomX + 0.5, NameState.roomZ + 0.5);
                    d.refreshPositionAndAngles(NameState.roomX + 0.5, floorY + 1, NameState.roomZ - 3.5, 0f, 0f);
                    world.spawnEntity(d);
                }
                NameState.roomBuilt = true;
                NameState.save();
                p.sendMessage(Text.literal("Бей первым! Он не настоящий!"), true);
                continue;
            }

            // 2) концовка 2: подняться наверх без вещей и без света
            if (NameState.roomBuilt && p.getY() > NameState.roomY + 10) {
                boolean empty = p.getInventory().isEmpty();
                boolean dark = !ChamberBuilder.hasTorches(world, NameState.roomX, NameState.roomY, NameState.roomZ);
                if (empty && dark) {
                    endingTwo();
                } else if (!hintGiven) {
                    hintGiven = true;
                    p.sendMessage(Text.literal("Он видит всё, что ты несёшь."), true);
                }
            }
        }
    }

    /** Концовка 1 «Подмена»: ударил двойника. */
    public static void endingOne(ServerPlayerEntity p, DoubleEntity d) {
        if (NameState.ended) return;
        NameState.ended = true;
        NameState.ending1 = true;
        NameState.save();

        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 1200, 9, false, false, false));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 1200, 0, false, false, false));
        p.requestTeleport(NameState.roomX + 3.5, NameState.roomY + 1, NameState.roomZ - 3.5); // место пустой стойки
        d.startLeaving();
        EndingState.pending = 1;
    }

    /** Концовка 2 «Побег вслепую»: возвращается настоящее имя. */
    public static void endingTwo() {
        if (NameState.ended) return;
        NameState.ended = true;
        NameState.seized = false;
        NameState.save();
        EndingState.pending = 2;
    }

    /** Концовка 3 «Нарушитель»: в чат написано настоящее имя. Возвращает true, если сработала. */
    public static boolean onChat(SignedMessage message, ServerPlayerEntity sender) {
        if (!NameState.seized || NameState.ended || !NameState.roomBuilt) return false;
        if (NameState.localUuid == null || !sender.getUuid().equals(NameState.localUuid)) return false;
        String real = NameState.realName;
        if (real == null || !message.getSignedContent().trim().equalsIgnoreCase(real.trim())) return false;

        NameState.rememberedName = real;       // «...я запомню» (глобально, для всех миров)
        NameState.saveGlobal();
        NameState.resetWorldFlags();           // интро в этом мире пройдёт заново
        EndingState.pending = 3;
        return true;
    }
}
