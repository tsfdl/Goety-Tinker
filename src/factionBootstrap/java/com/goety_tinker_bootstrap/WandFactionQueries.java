package com.goety_tinker_bootstrap;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

import java.util.*;

import static org.objectweb.asm.Opcodes.*;

/** Finds a query's original stack without loading any game or optional mod class. */
final class WandFactionQueries {
    private static final String WAND = "com/Polarice3/Goety/api/items/magic/IWand";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String BRIDGE = "com/goety_tinker/item/StaffItem";
    private static final String BIND_DESC = "(L" + WAND + ";L" + STACK + ";)L" + WAND + ";";

    private WandFactionQueries() {}

    static boolean hasQuery(ClassReader reader) {
        // Skip parsing method bodies for classes without either interface method in their constant pool.
        char[] chars = new char[reader.getMaxStringLength()];
        boolean referenced = false;
        for (int i = 1; i < reader.getItemCount(); i++) {
            int item = reader.getItem(i);
            if (item == 0 || reader.readByte(item - 1) != 11 || !WAND.equals(reader.readClass(item, chars))) continue;
            int signature = reader.getItem(reader.readUnsignedShort(item + 2));
            if (isQuery(INVOKEINTERFACE, WAND, reader.readUTF8(signature, chars), reader.readUTF8(signature + 2, chars))) {
                referenced = true;
                break;
            }
        }
        if (!referenced) return false;
        boolean[] found = {false};
        reader.accept(new ClassVisitor(ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if (found[0]) return null;
                return new MethodVisitor(ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean itf) {
                        found[0] |= isQuery(opcode, owner, name, desc);
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }

    private static boolean isQuery(int opcode, String owner, String name, String desc) {
        return opcode == INVOKEINTERFACE && WAND.equals(owner)
                && (name.equals("getSpellType") && desc.equals("()Lcom/Polarice3/Goety/api/magic/SpellType;")
                    || name.equals("getSpellTypes") && desc.equals("()Ljava/util/List;"));
    }

    private static boolean isGetItem(AbstractInsnNode instruction) {
        return instruction instanceof MethodInsnNode call && call.getOpcode() == INVOKEVIRTUAL
                && STACK.equals(call.owner) && (call.name.equals("getItem") || call.name.equals("m_41720_"))
                && call.desc.equals("()Lnet/minecraft/world/item/Item;");
    }

    static Result bind(String owner, MethodNode method) throws AnalyzerException {
        List<MethodInsnNode> queries = new ArrayList<>();
        for (AbstractInsnNode node : method.instructions) {
            if (node instanceof MethodInsnNode call && isQuery(call.getOpcode(), call.owner, call.name, call.desc)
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
            SourceValue receiver = frame.getStack(frame.getStackSize() - 1);
            if (receiver.insns.size() != 1) continue;
            AbstractInsnNode origin = receiver.insns.iterator().next();
            if (!isGetItem(origin)) continue;
            int slot = slots.computeIfAbsent(origin, unused -> method.maxLocals + slots.size());
            bindings.put(query, slot);
        }

        for (var entry : slots.entrySet()) {
            InsnList capture = new InsnList();
            method.instructions.insertBefore(entry.getKey(), new InsnNode(DUP));
            // Only commit the new capture if getItem returned. An exception handler can still
            // see an item from a previous iteration, and must retain its corresponding stack.
            capture.add(new InsnNode(SWAP));
            capture.add(new VarInsnNode(ASTORE, entry.getValue()));
            method.instructions.insert(entry.getKey(), capture);
        }
        for (var entry : bindings.entrySet()) {
            InsnList bind = new InsnList();
            bind.add(new VarInsnNode(ALOAD, entry.getValue()));
            bind.add(new MethodInsnNode(INVOKESTATIC, BRIDGE, "forFactionQuery", BIND_DESC, false));
            method.instructions.insertBefore(entry.getKey(), bind);
        }
        if (!bindings.isEmpty()) {
            method.maxLocals += slots.size();
            method.maxStack++;
        }
        // ModLauncher computes stack map frames for a registered class transformer.
        return new Result(bindings.size(), queries.size() - bindings.size());
    }

    private static boolean alreadyBound(MethodInsnNode query) {
        AbstractInsnNode previous = query.getPrevious();
        while (previous != null && previous.getOpcode() < 0) previous = previous.getPrevious();
        return previous instanceof MethodInsnNode bind && bind.getOpcode() == INVOKESTATIC
                && bind.owner.equals(BRIDGE) && bind.name.equals("forFactionQuery") && bind.desc.equals(BIND_DESC);
    }

    record Result(int bound, int skipped) {}

    private static final class OriginInterpreter extends SourceInterpreter {
        // An empty source set would disappear when merging a parameter with a getItem result.
        private final AbstractInsnNode unknown = new InsnNode(NOP);

        OriginInterpreter() { super(ASM9); }

        @Override
        public SourceValue newValue(Type type) {
            SourceValue value = super.newValue(type);
            return value == null ? null : new SourceValue(value.size, unknown);
        }

        @Override
        public SourceValue copyOperation(AbstractInsnNode instruction, SourceValue value) {
            return value;
        }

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
                // Re-executing a producer overwrites its capture slot. A reference left over from
                // an earlier iteration must no longer be associated with that slot.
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
