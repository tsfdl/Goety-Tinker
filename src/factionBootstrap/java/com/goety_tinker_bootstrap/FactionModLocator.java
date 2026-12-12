package com.goety_tinker_bootstrap;

import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

public final class FactionModLocator extends AbstractJarFileModLocator {
    private static final String GAME_MOD = "META-INF/goety-tinker/game-mod.jar";

    @Override public String name() { return "goety_tinker_game_mod"; }
    @Override public void initArguments(Map<String, ?> arguments) {}

    @Override
    public Stream<Path> scanCandidates() {
        Module module = FactionModLocator.class.getModule();
        var reference = module.getLayer().configuration().findModule(module.getName()).orElseThrow().reference();
        try (var reader = reference.open()) {
            var resource = reader.find(GAME_MOD);
            if (resource.isEmpty()) return Stream.empty(); // ForgeGradle supplies the game sources separately.
            Path inner = Path.of(resource.get());
            URI nested = URI.create("jij:" + inner.toAbsolutePath().toUri().getRawSchemeSpecificPart()).normalize();
            // Use Forge's read-only nested JAR filesystem. It stays mounted for the launch.
            return Stream.of(FileSystems.newFileSystem(nested, Map.of("packagePath", inner)).getPath("/"));
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot mount the Goety Tinker game mod", exception);
        }
    }
}
