/*
 * MIT License
 *
 * Copyright (c) 2022-2025 Silvere Martin-Michiellot, Google Gemini (Antigravity)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package org.jgame.plugin;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Loads game plugins from ZIP files or directories.
 *
 * <p>
 * Plugin structure:
 * </p>
 * 
 * <pre>
 * plugin.zip/
 * ├── plugin.json      # Metadata (required)
 * ├── rules.jar        # Game rules implementation (required)
 * ├── ai.jar           # AI implementation (optional)
 * └── assets/          # Images, sounds, etc.
 *     ├── images/
 *     └── sounds/
 * </pre>
 *
 * @author Silvere Martin-Michiellot
 * @version 1.0
 */
public class PluginLoader {

    private static final Logger logger = LogManager.getLogger(PluginLoader.class);
    private static final Gson gson = new Gson();
    private static final int MAX_ZIP_ENTRIES = 1_000;
    private static final long MAX_EXTRACTED_BYTES = 50L * 1024 * 1024; // 50 MB

    private final Path cacheDir;
    private final Map<String, LoadedPlugin> loadedPlugins = new ConcurrentHashMap<>();

    /**
     * Creates a plugin loader with the specified cache directory.
     *
     * @param cacheDir directory for extracted plugins
     */
    public PluginLoader(Path cacheDir) {
        this.cacheDir = cacheDir;
        try {
            Files.createDirectories(cacheDir);
        } catch (IOException e) {
            logger.error("Failed to create cache directory: {}", cacheDir, e);
        }
    }

    /**
     * Loads a plugin from a ZIP file.
     *
     * @param zipPath path to the ZIP file
     * @return loaded plugin
     * @throws PluginLoadException if loading fails
     */
    public LoadedPlugin loadFromZip(Path zipPath) throws PluginLoadException {
        String checksum = calculateChecksum(zipPath);

        // Check if already loaded with same checksum
        for (LoadedPlugin existing : loadedPlugins.values()) {
            if (checksum.equals(existing.checksum())) {
                logger.info("Plugin already loaded: {}", existing.descriptor().id());
                return existing;
            }
        }

        // Extract to cache
        Path extractDir = cacheDir.resolve(zipPath.getFileName().toString().replace(".zip", ""));
        try {
            extractZip(zipPath, extractDir);
        } catch (IOException e) {
            throw new PluginLoadException("Failed to extract plugin: " + zipPath, e);
        }

        return loadFromDirectory(extractDir, checksum);
    }

    /**
     * Loads a plugin from a directory.
     *
     * @param pluginDir plugin directory
     * @return loaded plugin
     * @throws PluginLoadException if loading fails
     */
    public LoadedPlugin loadFromDirectory(Path pluginDir) throws PluginLoadException {
        return loadFromDirectory(pluginDir, null);
    }

    private LoadedPlugin loadFromDirectory(Path pluginDir, String checksum) throws PluginLoadException {
        // Read plugin.json
        Path metadataFile = pluginDir.resolve("plugin.json");
        if (!Files.exists(metadataFile)) {
            throw new PluginLoadException("Missing plugin.json in: " + pluginDir);
        }

        JsonObject metadata;
        try (Reader reader = Files.newBufferedReader(metadataFile)) {
            metadata = gson.fromJson(reader, JsonObject.class);
        } catch (Exception e) {
            throw new PluginLoadException("Failed to read plugin.json", e);
        }
        if (metadata == null) {
            throw new PluginLoadException("Empty or invalid plugin.json in: " + pluginDir);
        }

        // Parse descriptor
        GameDescriptor descriptor = parseDescriptor(metadata);

        // Load JAR files
        Path rulesJar = pluginDir.resolve("rules.jar");
        if (!Files.exists(rulesJar)) {
            throw new PluginLoadException("Missing rules.jar in: " + pluginDir);
        }

        // Create classloader
        List<URL> urls = new ArrayList<>();
        try {
            urls.add(rulesJar.toUri().toURL());

            Path aiJar = pluginDir.resolve("ai.jar");
            if (Files.exists(aiJar)) {
                urls.add(aiJar.toUri().toURL());
            }
        } catch (IOException e) {
            throw new PluginLoadException("Failed to create classloader URLs", e);
        }

        URLClassLoader classLoader = new URLClassLoader(
                urls.toArray(new URL[0]),
                getClass().getClassLoader());

        // Load plugin class
        String pluginClassName = metadata.has("pluginClass")
                ? metadata.get("pluginClass").getAsString()
                : "org.jgame.plugin." + descriptor.id() + ".Plugin";

        GamePlugin plugin;
        try {
            Class<?> pluginClass = classLoader.loadClass(pluginClassName);
            if (!GamePlugin.class.isAssignableFrom(pluginClass)) {
                throw new PluginLoadException("Class does not implement GamePlugin: " + pluginClassName);
            }
            plugin = (GamePlugin) pluginClass.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            try {
                classLoader.close();
            } catch (IOException closeEx) {
                logger.warn("Failed to close classloader after load failure", closeEx);
            }
            if (e instanceof PluginLoadException ple) {
                throw ple;
            }
            throw new PluginLoadException("Failed to instantiate plugin: " + pluginClassName, e);
        }

        // Get assets path
        Path assetsDir = pluginDir.resolve("assets");

        LoadedPlugin loaded = new LoadedPlugin(
                descriptor,
                plugin,
                classLoader,
                assetsDir,
                checksum != null ? checksum : calculateDirectoryChecksum(pluginDir));

        LoadedPlugin previous = loadedPlugins.put(descriptor.id(), loaded);
        if (previous != null) {
            logger.warn("Replaced existing plugin: {}", descriptor.id());
            try {
                previous.classLoader().close();
            } catch (IOException e) {
                logger.warn("Failed to close previous classloader for: {}", descriptor.id(), e);
            }
        }
        logger.info("Loaded plugin: {} v{}", descriptor.name(), descriptor.version());

        return loaded;
    }

    /**
     * Gets a loaded plugin by ID.
     *
     * @param pluginId plugin identifier
     * @return loaded plugin or empty
     */
    public Optional<LoadedPlugin> getPlugin(String pluginId) {
        return Optional.ofNullable(loadedPlugins.get(pluginId));
    }

    /**
     * Gets all loaded plugins.
     *
     * @return collection of loaded plugins
     */
    public Collection<LoadedPlugin> getAllPlugins() {
        return Collections.unmodifiableCollection(loadedPlugins.values());
    }

    /**
     * Unloads a plugin.
     *
     * @param pluginId plugin identifier
     */
    public void unloadPlugin(String pluginId) {
        LoadedPlugin plugin = loadedPlugins.remove(pluginId);
        if (plugin != null) {
            try {
                plugin.classLoader().close();
            } catch (IOException e) {
                logger.warn("Failed to close classloader for: {}", pluginId, e);
            }
            logger.info("Unloaded plugin: {}", pluginId);
        }
    }

    private GameDescriptor parseDescriptor(JsonObject json) throws PluginLoadException {
        if (!json.has("id") || json.get("id").isJsonNull() || !json.has("name") || json.get("name").isJsonNull()) {
            throw new PluginLoadException("plugin.json must contain 'id' and 'name' fields");
        }
        Map<String, Object> metadata = new HashMap<>();
        if (json.has("metadata")) {
            json.getAsJsonObject("metadata").entrySet()
                    .forEach(e -> metadata.put(e.getKey(), gson.fromJson(e.getValue(), Object.class)));
        }

        return new GameDescriptor(
                json.get("id").getAsString(),
                json.get("name").getAsString(),
                json.has("version") ? json.get("version").getAsString() : "1.0",
                json.has("author") ? json.get("author").getAsString() : "Unknown",
                json.has("description") ? json.get("description").getAsString() : "",
                json.has("instructions") ? json.get("instructions").getAsString() : "",
                json.has("minPlayers") ? json.get("minPlayers").getAsInt() : 1,
                json.has("maxPlayers") ? json.get("maxPlayers").getAsInt() : 4,
                metadata);
    }

    private void extractZip(Path zipPath, Path destDir) throws IOException {
        Path normalizedDest = destDir.toAbsolutePath().normalize();
        Files.createDirectories(normalizedDest);

        int entryCount = 0;
        long totalBytes = 0;
        byte[] buffer = new byte[8192];

        try (ZipFile zipFile = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                if (++entryCount > MAX_ZIP_ENTRIES) {
                    throw new IOException("Zip archive exceeds maximum entry limit (" + MAX_ZIP_ENTRIES + ")");
                }
                ZipEntry entry = entries.nextElement();
                Path entryPath = normalizedDest.resolve(entry.getName()).normalize();

                // Security check for zip slip
                if (!entryPath.startsWith(normalizedDest)) {
                    throw new IOException("Zip entry outside target directory: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(entryPath);
                } else {
                    Files.createDirectories(entryPath.getParent());
                    try (InputStream in = zipFile.getInputStream(entry);
                            OutputStream out = Files.newOutputStream(entryPath)) {
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            totalBytes += read;
                            if (totalBytes > MAX_EXTRACTED_BYTES) {
                                throw new IOException("Zip archive exceeds maximum uncompressed size ("
                                        + MAX_EXTRACTED_BYTES + " bytes)");
                            }
                            out.write(buffer, 0, read);
                        }
                    }
                }
            }
        }
    }

    private String calculateChecksum(Path file) throws PluginLoadException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            try (InputStream is = Files.newInputStream(file);
                    DigestInputStream dis = new DigestInputStream(is, md)) {
                while (dis.read(buffer) != -1) {
                    // stream through digest
                }
            }
            return bytesToHex(md.digest());
        } catch (Exception e) {
            throw new PluginLoadException("Failed to calculate checksum for: " + file, e);
        }
    }

    private String calculateDirectoryChecksum(Path dir) {
        // Simple implementation - in production, would hash all files
        return dir.getFileName().toString() + "-" + System.currentTimeMillis();
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Represents a loaded plugin with its resources.
     */
    public record LoadedPlugin(
            GameDescriptor descriptor,
            GamePlugin plugin,
            URLClassLoader classLoader,
            Path assetsDir,
            String checksum) {

        /**
         * Gets an asset file from this plugin.
         *
         * @param relativePath relative path within assets directory
         * @return path to the asset file
         */
        public Path getAsset(String relativePath) {
            if (relativePath == null || relativePath.isBlank()) {
                throw new IllegalArgumentException("Asset path cannot be null or blank");
            }
            Path base = assetsDir.toAbsolutePath().normalize();
            Path target = base.resolve(relativePath).normalize();
            if (!target.startsWith(base)) {
                throw new SecurityException("Asset path escapes plugin assets directory: " + relativePath);
            }
            return target;
        }

        /**
         * Checks if an asset exists.
         *
         * @param relativePath relative path within assets directory
         * @return true if asset exists
         */
        public boolean hasAsset(String relativePath) {
            return Files.exists(getAsset(relativePath));
        }
    }

    /**
     * Exception thrown when plugin loading fails.
     */
    public static class PluginLoadException extends Exception {
        public PluginLoadException(String message) {
            super(message);
        }

        public PluginLoadException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
