package com.goety_tinker_bootstrap;

import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

/** The outer JAR belongs to the service layer; only its inner mod JAR goes to the game layer. */
public final class FactionModLocator extends AbstractJarFileModLocator {
    private static final String INNER_MOD = "META-INF/goety-tinker/game-mod.jar";

    @Override public String name() { return "goety_tinker_inner_mod"; }
    @Override public void initArguments(Map<String, ?> arguments) {}

    @Override
    public Stream<Path> scanCandidates() {
        Module module = FactionModLocator.class.getModule();
        var reference = module.getLayer().configuration().findModule(module.getName()).orElseThrow().reference();
        try (var reader = reference.open()) {
            var resource = reader.find(INNER_MOD);
            if (resource.isEmpty()) return Stream.empty(); // Service-only JAR for ForgeGradle runs.
            Path inner = Path.of(resource.get());
            URI nested = URI.create("jij:" + inner.toAbsolutePath().toUri().getRawSchemeSpecificPart()).normalize();
            // Same read-only mount as Forge's JarInJarDependencyLocator. The mod keeps it for this launch.
            return Stream.of(FileSystems.newFileSystem(nested, Map.of("packagePath", inner)).getPath("/"));
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot open the Goety Tinker game mod", ex);
        }
    }
}
