package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityCaveSpider;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** The cave spider uses the ordinary spider model and eyes at seventy percent scale. */
public class RenderCaveSpider extends RenderSpider<EntityCaveSpider> {
    private static final ResourceLocation CAVE_SPIDER_TEXTURES = new ResourceLocation("textures/entity/spider/cave_spider.png");

    public RenderCaveSpider(RenderManager renderManagerIn) {
        super(renderManagerIn);
        shadowSize *= 0.7F;
    }

    @Override protected void preRenderCallback(EntityCaveSpider entity, float partialTicks) { GlStateManager.scale(0.7F, 0.7F, 0.7F); }
    @Override protected ResourceLocation getEntityTexture(EntityCaveSpider entity) { return CAVE_SPIDER_TEXTURES; }
}
