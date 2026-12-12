package com.goety_tinker_bootstrap;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.objectweb.asm.Opcodes.*;

final class WandFactionQueries {
    private static final String WAND = "com/Polarice3/Goety/api/items/magic/IWand";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String BRIDGE = "com/goety_tinker/StaffItem";
    private static final String SINGLE = "Lcom/Polarice3/Goety/api/magic/SpellType;";
    private static final String MULTIPLE = "Ljava/util/List;";

    static final String WAND_INTERFACE = WAND;

    private static boolean querySignature(String name, String descriptor) {
        return name.equals("getSpellType") && descriptor.equals("()" + SINGLE)
                || name.equals("getSpellTypes") && descriptor.equals("()" + MULTIPLE);
    }

    private static boolean isQuery(int opcode, String owner, String name, String descriptor, Set<String> wandOwners) {
        return (opcode == INVOKEINTERFACE || opcode == INVOKEVIRTUAL)
                && querySignature(name, descriptor) && wandOwners.contains(owner);
    }

    static Set<String> queryOwners(ClassReader reader) {
        char[] buffer = new char[reader.getMaxStringLength()];
        for (int i = 1; i < reader.getItemCount(); i++) {
            int position = reader.getItem(i);
            if (position == 0) continue;
            int tag = reader.readByte(position - 1);
            if (tag != 10 && tag != 11) continue;
            int signature = reader.getItem(reader.readUnsignedShort(position + 2));
            if (querySignature(reader.readUTF8(signature, buffer), reader.readUTF8(signature + 2, buffer))) {
                return readQueryOwners(reader);
            }
        }
        return Set.of();
    }

    private static Set<String> readQueryOwners(ClassReader reader) {
        Set<String> owners = new HashSet<>();
        reader.accept(new ClassVisitor(ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                return new MethodVisitor(ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if ((opcode == INVOKEINTERFACE || opcode == INVOKEVIRTUAL) && querySignature(name, descriptor)) {
                            owners.add(owner);
                        }
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return owners;
    }

    private static boolean isGetItem(AbstractInsnNode node) {
        return node instanceof MethodInsnNode call && call.getOpcode() == INVOKEVIRTUAL && STACK.equals(call.owner)
                && ("getItem".equals(call.name) || "m_41720_".equals(call.name))
                && "()Lnet/minecraft/world/item/Item;".equals(call.desc);
    }

    static Result bind(String owner, MethodNode method, Set<String> wandOwners) throws AnalyzerException {
        List<MethodInsnNode> queries = new ArrayList<>();
        for (AbstractInsnNode node : method.instructions) {
            if (node instanceof MethodInsnNode call && isQuery(call.getOpcode(), call.owner, call.name, call.desc, wandOwners)
                    && !alreadyBound(call)) {
                queries.add(call);
            }
        }
        if (queries.isEmpty()) return new Result(0, 0);

        Frame<SourceValue>[] frames = new OriginAnalysis().analyze(owner, method);
        Map<AbstractInsnNode, Integer> slots = new LinkedHashMap<>();
        Map<MethodInsnNode, Integer> bindings = new LinkedHashMap<>();
        for (MethodInsnNode query : queries) {
            Frame<SourceValue> frame = frames[method.instructions.indexOf(query)];
            if (frame == null || frame.getStackSize() == 0) continue;
            Set<AbstractInsnNode> sources = frame.getStack(frame.getStackSize() - 1).insns;
            if (sources.size() != 1) continue;
            AbstractInsnNode origin = sources.iterator().next();
            if (!isGetItem(origin)) continue;
            bindings.put(query, slots.computeIfAbsent(origin, unused -> method.maxLocals + slots.size()));
        }

        for (var entry : slots.entrySet()) {
            AbstractInsnNode origin = entry.getKey();
            method.instructions.insertBefore(origin, new InsnNode(DUP));
            // Commit the captured stack only after getItem returns successfully.
            InsnList capture = new InsnList();
            capture.add(new InsnNode(SWAP));
            capture.add(new VarInsnNode(ASTORE, entry.getValue()));
            method.instructions.insert(origin, capture);
        }
        for (var entry : bindings.entrySet()) {
            MethodInsnNode query = entry.getKey();
            // Bind the actual stack before the query while preserving the original receiver and dispatch.
            InsnList bind = new InsnList();
            bind.add(new InsnNode(DUP));
            bind.add(new VarInsnNode(ALOAD, entry.getValue()));
            bind.add(new MethodInsnNode(INVOKESTATIC, BRIDGE, "forFactionQuery", "(L" + WAND + ";L" + STACK + ";)" + MULTIPLE, false));
            bind.add(new InsnNode(SWAP));
            method.instructions.insertBefore(query, bind);
            method.instructions.insert(query, new MethodInsnNode(INVOKESTATIC, BRIDGE, "resolveFactionQuery", bridgeDescriptor(query), false));
        }
        if (!bindings.isEmpty()) {
            method.maxLocals += slots.size();
            method.maxStack += 2;
        }
        return new Result(bindings.size(), queries.size() - bindings.size());
    }

    private static String bridgeDescriptor(MethodInsnNode query) {
        String result = query.desc.substring(2);
        return "(" + MULTIPLE + result + ")" + result;
    }

    private static boolean alreadyBound(MethodInsnNode query) {
        return query.getNext() instanceof MethodInsnNode bridge && bridge.getOpcode() == INVOKESTATIC
                && BRIDGE.equals(bridge.owner) && "resolveFactionQuery".equals(bridge.name)
                && bridgeDescriptor(query).equals(bridge.desc);
    }

    record Result(int bound, int skipped) {}

    private static final class OriginInterpreter extends SourceInterpreter {
        // Preserve unknown paths when ASM merges a parameter with a getItem result.
        private final AbstractInsnNode unknown = new InsnNode(NOP);

        OriginInterpreter() { super(ASM9); }

        @Override
        public SourceValue newValue(Type type) {
            SourceValue value = super.newValue(type);
            return value == null ? null : new SourceValue(value.size, unknown);
        }

        @Override
        public SourceValue copyOperation(AbstractInsnNode instruction, SourceValue value) { return value; }

        @Override
        public SourceValue unaryOperation(AbstractInsnNode instruction, SourceValue value) {
            return instruction.getOpcode() == CHECKCAST ? value : super.unaryOperation(instruction, value);
        }
    }

    private static final class OriginAnalysis extends Analyzer<SourceValue> {
        OriginAnalysis() { super(new OriginInterpreter()); }
        @Override protected Frame<SourceValue> newFrame(int locals, int stack) { return new OriginFrame(locals, stack); }
        @Override protected Frame<SourceValue> newFrame(Frame<? extends SourceValue> frame) { return new OriginFrame(frame); }
    }

    private static final class OriginFrame extends Frame<SourceValue> {
        OriginFrame(int locals, int stack) { super(locals, stack); }
        OriginFrame(Frame<? extends SourceValue> frame) { super(frame); }

        @Override
        public void execute(AbstractInsnNode instruction, Interpreter<SourceValue> interpreter) throws AnalyzerException {
            if (isGetItem(instruction)) {
                // A stale reference from an earlier iteration cannot reuse an overwritten capture slot.
                AbstractInsnNode unknown = ((OriginInterpreter) interpreter).unknown;
                for (int i = 0; i < getLocals(); i++) setLocal(i, invalidate(getLocal(i), instruction, unknown));
                for (int i = 0; i < getStackSize(); i++) setStack(i, invalidate(getStack(i), instruction, unknown));
            }
            super.execute(instruction, interpreter);
        }

        private static SourceValue invalidate(SourceValue value, AbstractInsnNode origin, AbstractInsnNode unknown) {
            if (!value.insns.contains(origin)) return value;
            Set<AbstractInsnNode> sources = new HashSet<>(value.insns);
            sources.remove(origin);
            sources.add(unknown);
            return new SourceValue(value.size, sources);
        }
    }
}
