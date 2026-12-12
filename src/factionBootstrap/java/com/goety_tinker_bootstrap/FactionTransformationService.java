package com.goety_tinker_bootstrap;

import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class FactionTransformationService implements ITransformationService {
    private static final System.Logger LOG = System.getLogger("GoetyTinker/WandFaction");

    @Override public String name() { return "goety_tinker_wand_factions"; }
    @Override public void initialize(IEnvironment environment) {}
    @Override public void onLoad(IEnvironment environment, Set<String> services) {}

    @Override
    @SuppressWarnings("rawtypes") // ModLauncher 10 declares a raw ITransformer element type.
    public List<ITransformer> transformers() {
        var mods = FMLLoader.getLoadingModList();
        if (mods == null || mods.getModFileById("goety_tinker") == null || mods.getModFileById("goety") == null) {
            return List.of();
        }
        Map<String, List<String>> children = new HashMap<>();
        Map<String, Set<String>> candidates = new HashMap<>();
        // Include Goety itself: Spell and ISpell both have real query instructions.
        for (var file : mods.getModFiles()) {
            scan(file.getFile().getSecureJar().getRootPath(), children, candidates);
        }
        Set<String> wandOwners = new HashSet<>();
        ArrayDeque<String> pending = new ArrayDeque<>();
        pending.add(WandFactionQueries.WAND_INTERFACE);
        while (!pending.isEmpty()) {
            String type = pending.removeFirst();
            if (wandOwners.add(type)) pending.addAll(children.getOrDefault(type, List.of()));
        }
        Set<ITransformer.Target> targets = new HashSet<>();
        candidates.forEach((name, owners) -> {
            if (owners.stream().anyMatch(wandOwners::contains)) {
                targets.add(ITransformer.Target.targetClass(name.replace('/', '.')));
            }
        });
        LOG.log(System.Logger.Level.INFO, "Found {0} classes with direct wand faction queries", targets.size());
        return targets.isEmpty() ? List.of() : List.of(new BindQueries(Set.copyOf(targets), Set.copyOf(wandOwners)));
    }

    private static void scan(Path root, Map<String, List<String>> children, Map<String, Set<String>> candidates) {
        try (Stream<Path> entries = Files.walk(root)) {
            for (var paths = entries.iterator(); paths.hasNext();) {
                Path path = paths.next();
                String entry = root.relativize(path).toString().replace('\\', '/');
                if (!entry.endsWith(".class") || entry.startsWith("META-INF/") || entry.equals("module-info.class")) continue;
                try (InputStream bytes = Files.newInputStream(path)) {
                    ClassReader reader = new ClassReader(bytes);
                    String name = reader.getClassName();
                    String parent = reader.getSuperName();
                    if (parent != null && !"java/lang/Object".equals(parent)) {
                        children.computeIfAbsent(parent, unused -> new ArrayList<>()).add(name);
                    }
                    for (String type : reader.getInterfaces()) {
                        children.computeIfAbsent(type, unused -> new ArrayList<>()).add(name);
                    }
                    Set<String> owners = WandFactionQueries.queryOwners(reader);
                    if (!owners.isEmpty()) candidates.computeIfAbsent(name, unused -> new HashSet<>()).addAll(owners);
                } catch (IOException | IllegalArgumentException exception) {
                    LOG.log(System.Logger.Level.WARNING, "Could not inspect class at " + path, exception);
                }
            }
        } catch (IOException | UncheckedIOException exception) {
            LOG.log(System.Logger.Level.WARNING, "Could not inspect mod classes at " + root, exception);
        }
    }

    private record BindQueries(Set<Target> targets, Set<String> wandOwners) implements ITransformer<ClassNode> {
        @Override
        public TransformerVoteResult castVote(ITransformerVotingContext context) {
            return context.doesClassExist() && !"computing_frames".equals(context.getReason())
                    ? TransformerVoteResult.YES : TransformerVoteResult.NO;
        }

        @Override
        public ClassNode transform(ClassNode input, ITransformerVotingContext context) {
            for (MethodNode method : input.methods) {
                try {
                    // IWand's own default method only has an item receiver, never the source stack.
                    var result = WandFactionQueries.bind(input.name, method, wandOwners);
                    if (result.skipped() > 0) {
                        LOG.log(System.Logger.Level.WARNING, "Left {0} faction queries unchanged in {1}.{2}{3}: no unique ItemStack source",
                                result.skipped(), input.name, method.name, method.desc);
                    }
                } catch (AnalyzerException exception) {
                    LOG.log(System.Logger.Level.WARNING, "Could not trace faction queries in " + input.name + "." + method.name + method.desc, exception);
                }
            }
            return input;
        }
    }
}
