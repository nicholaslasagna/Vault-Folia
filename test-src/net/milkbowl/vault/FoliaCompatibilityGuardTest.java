package net.milkbowl.vault;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.milkbowl.vault.chat.Chat;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;
import org.junit.Test;

public class FoliaCompatibilityGuardTest {

    private static final Path PROJECT_ROOT = Paths.get("").toAbsolutePath();

    @Test
    public void runtimeSourcesDoNotUseLegacySchedulersOrLegacyPaperHelper() throws IOException {
        List<String> forbidden = Arrays.asList(
                "Bukkit.get" + "Scheduler()",
                "run" + "Task(",
                "run" + "TaskLater(",
                "run" + "TaskTimer(",
                "schedule" + "Sync",
                "schedule" + "Async",
                "Paper" + "Lib"
        );

        List<String> violations;
        try (Stream<Path> paths = Files.walk(PROJECT_ROOT.resolve("src"))) {
            violations = paths
                    .filter(path -> path.toString().endsWith(".java"))
                    .flatMap(path -> findForbiddenTokens(path, forbidden).stream())
                    .collect(Collectors.toList());
        }

        assertTrue("Forbidden Folia-unsafe runtime tokens found: " + violations, violations.isEmpty());
    }

    @Test
    public void pluginMetadataKeepsVaultIdentityAndDeclaresFoliaSupport() throws IOException {
        String pluginYml = read(PROJECT_ROOT.resolve("plugin.yml"));

        assertTrue(pluginYml.contains("name: ${project.name}"));
        assertTrue(pluginYml.contains("version: ${project.version}"));
        assertTrue(pluginYml.contains("main: ${mainClass}"));
        assertTrue(pluginYml.contains("api-version: 26.1.2"));
        assertTrue(pluginYml.contains("folia-supported: true"));
        assertTrue(pluginYml.contains("vault-info:"));
        assertTrue(pluginYml.contains("vault-convert:"));
        assertTrue(pluginYml.contains("vault.admin:"));
    }

    @Test
    public void publicVaultApiTypesRemainAvailable() {
        assertEquals("net.milkbowl.vault.Vault", Vault.class.getName());
        assertEquals("net.milkbowl.vault.economy.Economy", Economy.class.getName());
        assertEquals("net.milkbowl.vault.chat.Chat", Chat.class.getName());
        assertEquals("net.milkbowl.vault.permission.Permission", Permission.class.getName());
    }

    private static List<String> findForbiddenTokens(Path path, List<String> forbidden) {
        String content;
        try {
            content = read(path);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read " + path, e);
        }

        return forbidden.stream()
                .filter(content::contains)
                .map(token -> PROJECT_ROOT.relativize(path) + " contains " + token)
                .collect(Collectors.toList());
    }

    private static String read(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }
}
