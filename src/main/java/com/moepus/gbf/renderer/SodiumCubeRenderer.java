package com.moepus.gbf.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.caffeinemc.mods.sodium.api.util.NormI8;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

public class SodiumCubeRenderer {
    private static final long SCRATCH_BUFFER = MemoryUtil.nmemAlignedAlloc(64, 4 * EntityVertex.STRIDE);

    static public void renderCube(PoseStack poseStack, GeoCube cube, VertexBufferWriter writer, int packedLight,
                                  int packedOverlay, int color) {
        Matrix3f normalisedPoseState = poseStack.last().normal();
        Matrix4f poseState = poseStack.last().pose();
        Vector3f normal = new Vector3f();
        Vector3f position = new Vector3f();
        for (GeoQuad quad : cube.quads()) {
            if (quad == null || quad.vertices().length != 4)
                continue;

            GeoVertex[] vertices = quad.vertices();
            long ptr = SCRATCH_BUFFER;
            int packedNormal = 0;
            for (int i = 0; i < 4; i++) {
                GeoVertex vertex = vertices[i];
                vertex.position().mulPosition(poseState, position);
                if (i == 0) {
                    QuadNormal.transform(cube, quad, normalisedPoseState, position, normal);
                    packedNormal = NormI8.pack(normal);
                }
                EntityVertex.write(ptr, position.x(), position.y(), position.z(), color,
                        vertex.texU(), vertex.texV(), packedOverlay, packedLight, packedNormal);
                ptr += EntityVertex.STRIDE;
            }
            try (MemoryStack stack = MemoryStack.stackPush()) {
                writer.sodium$push(stack, SCRATCH_BUFFER, 4, EntityVertex.FORMAT);
            }
        }
    }
}
