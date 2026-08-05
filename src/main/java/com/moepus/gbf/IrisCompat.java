package com.moepus.gbf;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;

public class IrisCompat {
    private IrisCompat() {
    }

    public static final boolean IS_IRIS_INSTALLED = ModList.get().isLoaded("iris");

    public static VertexFormat getEntityVertexFormat() {
        try {
            Class<?> formats = Class.forName("net.irisshaders.iris.vertices.IrisVertexFormats");
            Field field = formats.getDeclaredField("ENTITY");
            return (VertexFormat)field.get(null);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }
}
