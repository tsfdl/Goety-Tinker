package com.goety_tinker_bootstrap;

import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Registers actual caller classes, including mixin input classes, before the game layer is built. */
public final class FactionTransformationService implements ITransformationService {
    private static final System.Logger LOG = System.getLogger("GoetyTinker/WandFaction");
    private static final Set<String> NATIVE_MODS = Set.of("minecraft", "forge", "goety", "goety_tinker");

    @Override public String name() { return "goety_tinker_wand_factions"; }
    @Override public void onLoad(IEnvironment environment, Set<String> services) {}
    @Override public void initialize(IEnvironment environment) {}

    @Override
    @SuppressWarnings("rawtypes") // ModLauncher 10 exposes a raw ITransformer list.
    public List<ITransformer> transformers() {
        LoadingModList mods = FMLLoader.getLoadingModList();
        if (mods == null || mods.getModFileById("goety_tinker") == null || mods.getModFileById("goety") == null) {
            return List.of();
        }

        Set<ITransformer.Target> targets = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (var info : mods.getModFiles()) {
            if (!info.getMods().isEmpty() && info.getMods().stream().allMatch(mod -> NATIVE_MODS.contains(mod.getModId()))) {
                continue; // Goety's two public queries already have their own hook.
            }
            Path root = info.getFile().getSecureJar().getRootPath();
            try (Stream<Path> entries = Files.walk(root)) {
                for (var files = entries.iterator(); files.hasNext();) {
                    Path path = files.next();
                    String entry = root.relativize(path).toString().replace('\\', '/');
                    if (!entry.endsWith(".class") || entry.startsWith("META-INF/") || entry.equals("module-info.class")) continue;
                    try (InputStream in = Files.newInputStream(path)) {
                        ClassReader reader = new ClassReader(in);
                        if (WandFactionQueries.hasQuery(reader) && names.add(reader.getClassName())) {
                            targets.add(ITransformer.Target.targetClass(reader.getClassName().replace('/', '.')));
                        }
                    } catch (IOException | IllegalArgumentException ex) {
                        LOG.log(System.Logger.Level.WARNING, "Could not inspect " + path, ex);
                    }
                }
            } catch (IOException | UncheckedIOException ex) {
                LOG.log(System.Logger.Level.WARNING, "Could not inspect mod at " + root, ex);
            }
        }
        LOG.log(System.Logger.Level.INFO, "Found {0} classes that directly query Goety wand factions", targets.size());
        return targets.isEmpty() ? List.of() : List.of(new BindFactionQueries(Set.copyOf(targets)));
    }

    // ITransformer<T> must be implemented directly: ModLauncher inspects the generic signature.
    private record BindFactionQueries(Set<Target> targets) implements ITransformer<ClassNode> {
        @Override
        public TransformerVoteResult castVote(ITransformerVotingContext context) {
            // "mixin" is intentional. Mixin fetches its input classes through this same pipe.
            return context.doesClassExist() && !"computing_frames".equals(context.getReason())
                    ? TransformerVoteResult.YES : TransformerVoteResult.NO;
        }

        @Override
        public ClassNode transform(ClassNode input, ITransformerVotingContext context) {
            for (MethodNode method : input.methods) {
                try {
                    WandFactionQueries.Result result = WandFactionQueries.bind(input.name, method);
                    if (result.skipped() > 0) {
                        LOG.log(System.Logger.Level.WARNING, "Left {0} wand faction queries unchanged in {1}.{2}{3}: no unique original stack",
                                result.skipped(), input.name, method.name, method.desc);
                    }
                } catch (AnalyzerException ex) {
                    LOG.log(System.Logger.Level.WARNING, "Could not trace wand faction queries in " + input.name + "." + method.name + method.desc, ex);
                }
            }
            return input;
        }
    }
}
