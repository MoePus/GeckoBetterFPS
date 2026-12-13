package com.moepus.gbf.mixin;

import com.moepus.gbf.renderer.IrisCubeRenderer;
import com.moepus.gbf.renderer.IrisEntityVertex;
import com.moepus.gbf.renderer.QuadNormal;
import com.moepus.gbf.renderer.SodiumCubeRenderer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoRenderer;

@Mixin(value = GeoRenderer.class, remap = false)
public interface GeoRendererMixin {
    /**
     * @author MoePus
     * @reason Faster Rendering
     */
    @Overwrite(remap = false)
    default void renderCube(PoseStack poseStack, GeoCube cube, VertexConsumer buffer, int packedLight,
                            int packedOverlay, int colour) {
        Vec3 rotation = cube.rotation();
        if (!rotation.equals(Vec3.ZERO)) {
            Vec3 pivot = cube.pivot();
            poseStack.rotateAround(
                    (new Quaternionf()).rotationZYX((float) rotation.z(), (float) rotation.y(), (float) rotation.x()),
                    (float) (pivot.x() / 16.0F), (float) (pivot.y() / 16.0F), (float) (pivot.z() / 16.0F));
        }

        VertexBufferWriter writer = VertexBufferWriter.tryOf(buffer);
        if (writer != null) {
            int sodiumColour = ColorARGB.toABGR(colour);
            if (buffer instanceof BufferBuilder bb) {
                if (bb.format == DefaultVertexFormat.NEW_ENTITY) {
                    SodiumCubeRenderer.renderCube(poseStack, cube, writer, packedLight, packedOverlay, sodiumColour);
                    return;
                } else if (bb.format == IrisEntityVertex.FORMAT) {
                    IrisCubeRenderer.renderCube(poseStack, cube, writer, packedLight, packedOverlay, sodiumColour);
                    return;
                }
            }
        }

        Matrix3f normalisedPoseState = poseStack.last().normal();
        Matrix4f poseState = poseStack.last().pose();
        Vector3f normal = new Vector3f();
        Vector3f position = new Vector3f();
        for (GeoQuad quad : cube.quads()) {
            if (quad == null)
                continue;

            GeoVertex[] vertices = quad.vertices();
            for (int i = 0; i < vertices.length; i++) {
                GeoVertex vertex = vertices[i];
                vertex.position().mulPosition(poseState, position);
                if (i == 0) {
                    QuadNormal.transform(cube, quad, normalisedPoseState, position, normal);
                }
                buffer.addVertex(position.x(), position.y(), position.z(), colour, vertex.texU(), vertex.texV(),
                        packedOverlay, packedLight, normal.x(), normal.y(), normal.z());
            }
        }
    }
}
