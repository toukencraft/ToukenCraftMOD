package com.github.toukencraft.toukencraft.client.renderer;

import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.item.equipment.TousouItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;


/** 刀剣男士のRenderer */
public class ToukenEntityRenderer extends HumanoidMobRenderer<ToukenEntity, HumanoidModel<ToukenEntity>> {
    /** モデル自体のデフォルトの身長 */
    protected final static float MODEL_BASE_HEIGHT = 2f;

    /** 刀剣男士の身長 */
    protected final float height;

    /** モデルのテクスチャの場所 */
    protected final ResourceLocation textureLocation;

    public ToukenEntityRenderer(EntityRendererProvider.Context context, ResourceLocation textureLocation, float height) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        this.textureLocation = textureLocation;
        this.height = height;

        addLayer(new RenderLayer<>(this) {
            private final HumanoidModel<ToukenEntity> armor = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, ToukenEntity mob,
                               float walk, float speed, float partial, float age, float yaw, float pitch) {
                if (!(mob.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof TousouItem item)) return;
                getParentModel().copyPropertiesTo(armor);
                armor.setAllVisible(false);
                armor.body.visible = armor.leftArm.visible = armor.rightArm.visible = true;
                var texture = ToukenCraft.id("textures/entity/equipment/humanoid/" + item.type.identifier + ".png");
                renderColoredCutoutModel(armor, texture, pose, buffers, light, mob, -1);
            }
        });
    }

    @Override public @NotNull ResourceLocation getTextureLocation(ToukenEntity mob) { return textureLocation; }

    @Override
    protected void scale(ToukenEntity mob, PoseStack pose, float partialTick) {
        float scale = height / MODEL_BASE_HEIGHT;
        pose.scale(scale, scale, scale);
    }
}
