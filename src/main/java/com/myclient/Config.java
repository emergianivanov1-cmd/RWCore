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
        p.setProperty("accent", "" + accent);
        for (Module m : Client.MODULES) {
            p.setProperty(m.name + ".on", "" + m.enabled);
            p.setProperty(m.name + ".key", "" + m.key);
            p.setProperty(m.name + ".x", "" + m.x);
            p.setProperty(m.name + ".y", "" + m.y);
            p.setProperty(m.name + ".size", "" + m.size);
            p.setProperty(m.name + ".color", "" + m.color);
            p.setProperty(m.name + ".style", "" + m.style);
            p.setProperty(m.name + ".view", "" + m.view);
        }
        for (int i = 0; i < 3; i++) {
            p.setProperty("macro" + i, macroText[i]);
            p.setProperty("macro" + i + ".key", "" + macroKey[i]);
        }
        try (Writer w = Files.newBufferedWriter(file(slot))) {
            p.store(w, "RWCore");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static int num(Properties p, String k, int def) {
        return Integer.parseInt(p.getProperty(k, "" + def));
    }

    public static void load(int n) {
        slot = n;
        if (!Files.exists(file(n))) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file(n))) {
            p.load(r);
            accent = num(p, "accent", DEFAULT_ACCENT);
            for (Module m : Client.MODULES) {
                if (Boolean.parseBoolean(p.getProperty(m.name + ".on")) != m.enabled) m.toggle();
                m.key = num(p, m.name + ".key", -1);
                m.x = num(p, m.name + ".x", m.x);
                m.y = num(p, m.name + ".y", m.y);
                m.size = Float.parseFloat(p.getProperty(m.name + ".size", "1"));
                m.color = num(p, m.name + ".color", 0);
                m.style = num(p, m.name + ".style", 0);
                m.view = num(p, m.name + ".view", 0);
            }
            for (int i = 0; i < 3; i++) {
                macroText[i] = p.getProperty("macro" + i, "");
                macroKey[i] = num(p, "macro" + i + ".key", -1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void reset() {
        accent = DEFAULT_ACCENT;
        for (int i = 0; i < Client.MODULES.size(); i++) {
            Module m = Client.MODULES.get(i);
            if (m.enabled) m.toggle();
            m.key = -1;
            m.x = 5;
            m.y = 5 + i * 12;
            m.size = 1;
            m.color = 0;
            m.style = 0;
            m.view = 0;
        }
        for (int i = 0; i < 3; i++) {
            macroText[i] = "";
            macroKey[i] = -1;
        }
    }
}
