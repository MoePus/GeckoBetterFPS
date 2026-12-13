package com.moepus.gbf.renderer;

import org.joml.Matrix3f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.util.RenderUtil;

public final class QuadNormal {
    private QuadNormal() {}

    public static void transform(GeoCube cube, GeoQuad quad, Matrix3f normalMatrix, Vector3f firstPosition, Vector3f normal) {
        quad.normal().mul(normalMatrix, normal);
        if (RenderUtil.isFlatQuad(cube, quad) && !RenderUtil.isFacingCamera(normal, firstPosition)) {
            normal.negate();
        }
    }
}
