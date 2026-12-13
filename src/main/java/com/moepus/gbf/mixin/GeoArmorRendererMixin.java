package com.moepus.gbf.mixin;

import com.moepus.gbf.renderer.plan.BoneRenderPlan;
import com.moepus.gbf.renderer.plan.BoneRenderPlanProvider;
import com.moepus.gbf.renderer.plan.SelectedBoneRenderPlan;
import org.mixinlite.injector.InjectLite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

@Mixin(value = GeoArmorRenderer.class, remap = false)
public abstract class GeoArmorRendererMixin implements BoneRenderPlanProvider {
    @Shadow protected GeoBone head;
    @Shadow protected GeoBone body;
    @Shadow protected GeoBone rightArm;
    @Shadow protected GeoBone leftArm;
    @Shadow protected GeoBone rightLeg;
    @Shadow protected GeoBone leftLeg;
    @Shadow protected GeoBone rightBoot;
    @Shadow protected GeoBone leftBoot;

    @Unique
    private final SelectedBoneRenderPlan gbf$boneRenderPlan = new SelectedBoneRenderPlan(true);

    @Override
    public BoneRenderPlan gbf$getBoneRenderPlan() {
        return this.gbf$boneRenderPlan;
    }

    @InjectLite(method = {"applyBoneVisibilityBySlot", "applyBoneVisibilityByPart"}, at = @At("RETURN"),
            require = 2, allow = 2, remap = false)
    private void gbf$updateBoneRenderPlan() {
        this.gbf$boneRenderPlan.disable();
        gbf$includeVisible(this.head);
        gbf$includeVisible(this.body);
        gbf$includeVisible(this.rightArm);
        gbf$includeVisible(this.leftArm);
        gbf$includeVisible(this.rightLeg);
        gbf$includeVisible(this.leftLeg);
        gbf$includeVisible(this.rightBoot);
        gbf$includeVisible(this.leftBoot);
    }

    @Unique
    private void gbf$includeVisible(GeoBone bone) {
        if (bone != null && !bone.isHidden()) {
            this.gbf$boneRenderPlan.include(bone);
        }
    }

    @InjectLite(method = "doPostRenderCleanup", at = @At("HEAD"), remap = false)
    private void gbf$disableBoneRenderPlan() {
        this.gbf$boneRenderPlan.disable();
    }
}
