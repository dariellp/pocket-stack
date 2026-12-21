import java.io.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Static linking check against the runtime SRG class hierarchy, without starting a game. */
public class Verify {
    static final Map<String,ClassNode> loaded = new HashMap<>();
    static final List<JarFile> jars = new ArrayList<>();
    static final Set<String> errors = new TreeSet<>();
    static int members, injections;
    static ClassNode load(String name) throws IOException {
        if (name == null) return null;
        ClassNode have = loaded.get(name);
        if (have != null) return have;
        if (name.startsWith("java/")) {
            try (var input = ClassLoader.getPlatformClassLoader().getResourceAsStream(name + ".class")) {
                if (input == null) return null;
                var node = new ClassNode();
                new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                loaded.put(name, node);
                return node;
            }
        }
        for (JarFile jar : jars) {
            var entry = jar.getJarEntry(name + ".class");
            if (entry == null) continue;
            try (var input = jar.getInputStream(entry)) {
                var node = new ClassNode();
                new ClassReader(input).accept(node, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
                loaded.put(name, node);
                return node;
            }
        }
        return null;
    }
    static boolean exists(String owner,String name,String desc,boolean method) throws IOException {
        ClassNode c = load(owner);
        if (c == null) return false;
        if (method && c.methods.stream().anyMatch(m->m.name.equals(name) && (desc==null || m.desc.equals(desc)))) return true;
        if (!method && c.fields.stream().anyMatch(f->f.name.equals(name) && (desc==null || f.desc.equals(desc)))) return true;
        if (name.equals("<init>")) return false;
        if (exists(c.superName,name,desc,method)) return true;
        for (String parent:c.interfaces) if (exists(parent,name,desc,method)) return true;
        return false;
    }
    static void check(String owner,String name,String desc,boolean method) throws IOException {
        if (!(owner.startsWith("net/minecraft/")||owner.startsWith("com/mojang/blaze3d/")||owner.startsWith("net/minecraftforge/"))) return;
        members++;
        if (!exists(owner,name,desc,method)) errors.add(owner + "." + name + " " + desc);
    }
    static Object value(AnnotationNode a, String key) {
        if (a.values==null) return null;
        for (int i=0;i<a.values.size();i+=2) if(key.equals(a.values.get(i))) return a.values.get(i+1);
        return null;
    }
    static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
        var result=new ArrayList<AnnotationNode>();
        if(a!=null) result.addAll(a);
        if(b!=null) result.addAll(b);
        return result;
    }
    static void inspect(ClassNode c) throws IOException {
        String target=null;
        for (var a:annotations(c.visibleAnnotations,c.invisibleAnnotations)) if(a.desc.endsWith("/Mixin;")) {
            if (value(a,"value") instanceof List<?> list) target=((Type)list.get(0)).getInternalName();
            else target=((List<?>)value(a,"targets")).get(0).toString().replace('.','/');
        }
        if (target!=null) for (var f:c.fields) for (var a:annotations(f.visibleAnnotations,f.invisibleAnnotations)) {
            if(a.desc.endsWith("/Shadow;")) {check(target,f.name,f.desc,false);injections++;}
        }
        for (var m:c.methods) {
            if (target!=null) for(var a:annotations(m.visibleAnnotations,m.invisibleAnnotations)) {
                if(a.desc.endsWith("/Inject;")) {
                    for (Object name:(List<?>)value(a,"method")) {
                        var t=load(target);
                        if (t==null||t.methods.stream().noneMatch(x->x.name.equals(name))) errors.add("Injection target "+target+"."+name);
                        injections++;
                    }
                } else if(a.desc.endsWith("/Invoker;")) {
                    check(target,(String)value(a,"value"),m.desc,true);
                    injections++;
                } else if(a.desc.endsWith("/Accessor;")) {
                    check(target,(String)value(a,"value"),Type.getReturnType(m.desc).getDescriptor(),false);
                    injections++;
                }
            }
            for(var insn:m.instructions) {
                if(insn instanceof MethodInsnNode i) check(i.owner,i.name,i.desc,true);
                if(insn instanceof FieldInsnNode i) check(i.owner,i.name,i.desc,false);
                if(insn instanceof InvokeDynamicInsnNode i) for (var arg:i.bsmArgs) if(arg instanceof Handle h) check(h.getOwner(),h.getName(),h.getDesc(),true);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        for (var path:args) jars.add(new JarFile(path));
        try {
            for (var file:jars.get(0).stream().filter(x->x.getName().endsWith(".class")).toList()) {
                String key=file.getName().replaceFirst("\\.class$","");
                inspect(load(key));
            }
            System.out.println("Checked "+members+" member references and "+injections+" Mixin targets.");
            for (String error:errors) System.err.println("Unresolved: "+error);
            if (!errors.isEmpty()) throw new IOException("Unresolved references");
        } finally { for (var file:jars) file.close(); }
    }
}
