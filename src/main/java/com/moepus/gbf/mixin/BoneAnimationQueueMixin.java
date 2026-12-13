package com.moepus.gbf.mixin;

import com.moepus.gbf.animation.BoneAnimationQueueExtension;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import software.bernie.geckolib.animation.keyframe.BoneAnimationQueue;

@Mixin(value = BoneAnimationQueue.class, remap = false)
public abstract class BoneAnimationQueueMixin implements BoneAnimationQueueExtension {
    @Unique
    private ObjectArrayList<BoneAnimationQueue> gbf$activeQueues;
    @Unique
    private boolean gbf$active;

    @Shadow public abstract void clear();

    @Override
    public void gbf$reset(ObjectArrayList<BoneAnimationQueue> activeQueues) {
        clear();
        this.gbf$activeQueues = activeQueues;
        this.gbf$active = false;
    }

    @Override
    public void gbf$activate() {
        if (!this.gbf$active && this.gbf$activeQueues != null) {
            this.gbf$active = true;
            this.gbf$activeQueues.add((BoneAnimationQueue)(Object)this);
        }
    }
}
