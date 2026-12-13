package com.pla.annoyinglib.client.cape;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Shared player adapter. Register profiles during Forge AddLayers for both player skin renderers. */
public final class PlayerPhysicsCapeLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final List<Entry> entries = new ArrayList<>();

    private PlayerPhysicsCapeLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    /** First matching profile wins; unmatched players retain their account cape. */
    public static void install(PlayerRenderer renderer, CapeType type, ResourceLocation texture,
                               Predicate<AbstractClientPlayer> equipped, Vec3 attachment) {
        PlayerPhysicsCapeLayer adapter = find(renderer);
        if (adapter == null) {
            adapter = new PlayerPhysicsCapeLayer(renderer);
            adapter.installCosmeticCapeGate(renderer);
            renderer.addLayer(adapter);
        }
        for (Entry entry : adapter.entries) {
            if (entry.texture.equals(texture) && entry.type.equals(type)) return;
        }
        adapter.entries.add(new Entry(type, texture, equipped,
                new PhysicsCapeLayer<>(renderer, type, texture, equipped, attachment)));
    }

    private static PlayerPhysicsCapeLayer find(PlayerRenderer renderer) {
        for (var layer : renderer.layers) {
            if (layer instanceof PlayerPhysicsCapeLayer adapter) return adapter;
        }
        return null;
    }

    private void installCosmeticCapeGate(PlayerRenderer renderer) {
        var layers = renderer.layers.listIterator();
        while (layers.hasNext()) {
            var layer = layers.next();
            if (layer.getClass() != CapeLayer.class) continue;
            CapeLayer original = (CapeLayer) layer;
            // Epic Fight uses the superclass of anonymous layers as its lookup key.
            layers.set(new CapeLayer(renderer) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                   float swing, float amount, float partial, float age, float yaw, float pitch) {
                    if (matchingCape(player) == null) {
                        original.render(pose, buffers, light, player, swing, amount, partial, age, yaw, pitch);
                    }
                }
            });
            return;
        }
    }

    /** Used by patched renderers that draw the account cape without invoking the original layer. */
    public static boolean replacesCosmeticCape(AbstractClientPlayer player) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            PlayerPhysicsCapeLayer adapter = find(renderer);
            return adapter != null && adapter.matchingCape(player) != null;
        }
        return false;
    }

    private Entry matchingCape(AbstractClientPlayer player) {
        if (player.isInvisible() || player.isSpectator()) return null;
        for (Entry entry : entries) {
            if (entry.equipped.test(player)) return entry;
        }
        return null;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float swing, float amount, float partial, float age, float yaw, float pitch) {
        Entry entry = matchingCape(player);
        if (entry == null) {
            PhysicsCapeRenderer.forget(player);
            return;
        }
        entry.layer.render(pose, buffers, light, player, swing, amount, partial, age, yaw, pitch);
    }

    private record Entry(CapeType type, ResourceLocation texture, Predicate<AbstractClientPlayer> equipped,
                         PhysicsCapeLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> layer) {}
}
