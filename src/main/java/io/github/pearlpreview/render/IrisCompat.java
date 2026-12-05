package io.github.pearlpreview.render;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;

final class IrisCompat {
    private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("iris");

    private IrisCompat() {}

    static boolean isShaderPackActive() {
        return LOADED && Api.shaderPackInUse();
    }

    static boolean isShadowPass() {
        return LOADED && Api.renderingShadows();
    }

    // Separate class so Iris types are only loaded when Iris is installed
    private static final class Api {
        static boolean shaderPackInUse() {
            return IrisApi.getInstance().isShaderPackInUse();
        }

        static boolean renderingShadows() {
            return IrisApi.getInstance().isRenderingShadowPass();
        }
    }
}
