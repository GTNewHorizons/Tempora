package com.colen.tempora.mixins;

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.JarURLConnection;
import java.net.URL;
import java.util.Enumeration;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;

import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// TEMPORARY, delete this file and its call in TemporaLoadingPlugin once we drop Thermos.
// Thermos puts its own sqlite-jdbc 3.7.2 on the classpath ahead of the one shaded into our jar, so org.sqlite classes
// load from that and Tempora breaks (no Function.create with flags, no RETURNING). LaunchClassLoader reads class bytes
// from its resourceCache before it looks in any jar, so filling that with our org.sqlite classes before anything loads
// them makes everyone get ours. Natives come from our jar too, 3.7.2 keeps them under native/ and ours are under
// org/sqlite/native/. Does nothing unless another jar's org.sqlite would win
final class ThermosSqliteHack {

    private static final Logger LOG = LogManager.getLogger("tempora");
    private static final String JDBC_CLASS = "org/sqlite/JDBC.class";

    private ThermosSqliteHack() {}

    @SuppressWarnings("unchecked")
    static void apply() {
        try {
            LaunchClassLoader loader = Launch.classLoader;
            URL first = loader.findResource(JDBC_CLASS);
            URL self = loader.findResource(
                ThermosSqliteHack.class.getName()
                    .replace('.', '/') + ".class");
            // Dev runs have our classes in folders and sqlite in its own jar, nothing to fight there
            if (first == null || self == null || !"jar".equals(self.getProtocol())) return;
            if (jarOf(first).equals(jarOf(self))) return;

            File ourJar = new File(
                ((JarURLConnection) self.openConnection()).getJarFileURL()
                    .toURI());
            Field field = LaunchClassLoader.class.getDeclaredField("resourceCache");
            field.setAccessible(true);
            Map<String, byte[]> cache = (Map<String, byte[]>) field.get(loader);

            int count = 0;
            try (JarFile jar = new JarFile(ourJar)) {
                for (Enumeration<JarEntry> entries = jar.entries(); entries.hasMoreElements();) {
                    String name = entries.nextElement()
                        .getName();
                    if (!name.startsWith("org/sqlite/") || !name.endsWith(".class")) continue;
                    try (InputStream in = jar.getInputStream(jar.getEntry(name))) {
                        cache.put(
                            name.substring(0, name.length() - ".class".length())
                                .replace('/', '.'),
                            IOUtils.toByteArray(in));
                    }
                    count++;
                }
            }
            LOG.warn(
                "Another sqlite-jdbc is ahead of Tempora's ({}), using Tempora's {} org.sqlite classes instead",
                jarOf(first),
                count);
        } catch (Throwable t) {
            LOG.error("Couldn't put Tempora's sqlite-jdbc ahead of another one on the classpath", t);
        }
    }

    // jar:file:/a/b.jar!/org/sqlite/JDBC.class -> jar:file:/a/b.jar
    private static String jarOf(URL url) {
        String s = url.toString();
        int end = s.indexOf("!/");
        return end < 0 ? s : s.substring(0, end);
    }
}
