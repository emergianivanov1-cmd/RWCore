package com.myclient;

import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Config {
    public static final int DEFAULT_ACCENT = 0xFF7B2FF7;
    public static int accent = DEFAULT_ACCENT;
    public static int slot = 1;
    public static final String[] macroText = {"", "", ""};
    public static final int[] macroKey = {-1, -1, -1};

    private static Path file(int n) {
        return FabricLoader.getInstance().getConfigDir().resolve("rwcore-" + n + ".properties");
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("accent", String.valueOf(accent));
        for (Module m : Client.MODULES) {
            p.setProperty(m.name + ".on", String.valueOf(m.enabled));
            p.setProperty(m.name + ".key", String.valueOf(m.key));
        }
        for (int i = 0; i < 3; i++) {
            p.setProperty("macro" + i, macroText[i]);
            p.setProperty("macro" + i + ".key", String.valueOf(macroKey[i]));
        }
        try (Writer w = Files.newBufferedWriter(file(slot))) {
            p.store(w, "RWCore");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void load(int n) {
        slot = n;
        if (!Files.exists(file(n))) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file(n))) {
            p.load(r);
            accent = Integer.parseInt(p.getProperty("accent", "" + DEFAULT_ACCENT));
            for (Module m : Client.MODULES) {
                boolean on = Boolean.parseBoolean(p.getProperty(m.name + ".on", "false"));
                if (on != m.enabled) m.toggle();
                m.key = Integer.parseInt(p.getProperty(m.name + ".key", "-1"));
            }
            for (int i = 0; i < 3; i++) {
                macroText[i] = p.getProperty("macro" + i, "");
                macroKey[i] = Integer.parseInt(p.getProperty("macro" + i + ".key", "-1"));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void reset() {
        accent = DEFAULT_ACCENT;
        for (Module m : Client.MODULES) {
            if (m.enabled) m.toggle();
            m.key = -1;
        }
        for (int i = 0; i < 3; i++) {
            macroText[i] = "";
            macroKey[i] = -1;
        }
    }
}
