package com.github.toukencraft.toukencraft.client.init;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.client.renderer.ToukenEntityRenderer;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;


/** 刀剣男士の描画を行うRendererを登録するクラス */
public class ToukenCraftEntityRenderers {
    private static void loadTouken(ToukenEnum toukenEnum) {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
                ToukenCraft.id(toukenEnum.property.entityIdentifier()),
                ToukenEntityRenderer.provider(toukenEnum)
        );
    }

    public static void load() {
        for (var touken : ToukenEnum.values()) {
            loadTouken(touken);
        }
    }
}
