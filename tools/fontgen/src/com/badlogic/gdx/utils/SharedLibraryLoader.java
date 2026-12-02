package com.badlogic.gdx.utils;

import java.io.File;

/**
 * 裁剪版 gdx.jar 缺失的原生库加载器占位（仅字体生成器构建期使用）。
 * 直接从 java.library.path 加载已解压的 Windows x64 DLL；先载入 gdx 核心库。
 */
public class SharedLibraryLoader {

    static {
        loadLib("gdx");
    }

    public void load(String name) {
        loadLib(name);
    }

    private static void loadLib(String name) {
        String arch = System.getProperty("os.arch", "");
        String suffix = arch.contains("64") ? "64" : "";
        File dir = new File(System.getProperty("java.library.path", "."));
        File f = new File(dir, name + suffix + ".dll");
        if (!f.exists()) f = new File(dir, name + ".dll");
        System.load(f.getAbsolutePath());
    }
}
