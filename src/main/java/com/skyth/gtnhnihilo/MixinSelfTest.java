package com.skyth.gtnhnihilo;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;

/**
 * Checks every mixin into another mod against the class it changes: each shadowed member and injected method must be
 * declared by the target itself. Reads class files only, so it also covers client classes a server never loads, whose
 * mixins would otherwise first fail when a player opens the screen. Minecraft's and Forge's classes are skipped: their
 * jars hold them under obfuscated names.
 */
public final class MixinSelfTest {

    private MixinSelfTest() {}

    /** @param pkg the mixins' package, with slashes */
    public static void run(String modid, String pkg, String refmap, Check c) {
        ModContainer mod = Loader.instance()
            .getIndexedModList()
            .get(modid);
        List<String> bad = new ArrayList<>(), absent = new ArrayList<>();
        int checked = 0;
        try (ZipFile jar = new ZipFile(mod.getSource())) {
            JsonObject refs = new JsonParser()
                .parse(new InputStreamReader(jar.getInputStream(jar.getEntry(refmap)), StandardCharsets.UTF_8))
                .getAsJsonObject()
                .getAsJsonObject("mappings");
            for (ZipEntry e : Collections.list(jar.entries())) {
                String n = e.getName();
                if (!n.startsWith(pkg + "/") || !n.endsWith(".class") || n.contains("$")) continue;
                ClassNode mixin = read(jar.getInputStream(e));
                for (String target : targets(mixin)) {
                    if (target.startsWith("net/minecraft")) continue; // Forge too
                    InputStream in = MixinSelfTest.class.getClassLoader()
                        .getResourceAsStream(target + ".class");
                    if (in == null) {
                        absent.add(target);
                        continue;
                    }
                    checked++;
                    JsonObject names = refs.has(mixin.name) ? refs.getAsJsonObject(mixin.name) : new JsonObject();
                    compare(mixin, read(in), names, bad);
                }
            }
        } catch (IOException | RuntimeException e) {
            bad.add(e.toString());
        }
        c.check(
            modid + ": every mixin into a mod finds its target's members",
            bad.isEmpty() && checked > 0,
            checked + " checked, not installed " + absent + (bad.isEmpty() ? "" : ", missing " + bad));
    }

    private static void compare(ClassNode mixin, ClassNode target, JsonObject names, List<String> bad) {
        Set<String> fields = new HashSet<>(), methods = new HashSet<>();
        for (FieldNode f : target.fields) fields.add(f.name);
        for (MethodNode m : target.methods) methods.add(m.name);
        String at = mixin.name.substring(mixin.name.lastIndexOf('/') + 1) + ".";
        for (FieldNode f : mixin.fields) {
            if (find(f.visibleAnnotations, f.invisibleAnnotations, "Shadow") != null
                && !fields.contains(name(f.name, names))) bad.add(at + f.name);
        }
        for (MethodNode m : mixin.methods) {
            if (find(m.visibleAnnotations, m.invisibleAnnotations, "Shadow", "Overwrite") != null
                && !methods.contains(name(m.name, names))) bad.add(at + m.name);
            AnnotationNode access = find(m.visibleAnnotations, m.invisibleAnnotations, "Accessor", "Invoker");
            if (access != null && value(access, "value") instanceof String s
                && !(access.desc.endsWith("/Accessor;") ? fields : methods).contains(name(s, names))) bad.add(at + s);
            AnnotationNode inject = find(
                m.visibleAnnotations,
                m.invisibleAnnotations,
                "Inject",
                "Redirect",
                "ModifyArg",
                "ModifyArgs",
                "ModifyConstant",
                "ModifyVariable",
                "ModifyExpressionValue",
                "ModifyReturnValue",
                "WrapOperation",
                "WrapWithCondition",
                "WrapMethod");
            if (inject == null) continue;
            Object into = value(inject, "method");
            for (Object o : into instanceof Collection<?>l ? l : Arrays.asList(into))
                if (o != null && !methods.contains(name(o.toString(), names))) bad.add(at + m.name + " -> " + o);
        }
    }

    /** The member's bare name at run time: a reference is "name", "name(desc)ret" or "Lowner;name...". */
    private static String name(String ref, JsonObject names) {
        String s = names.has(ref) ? names.get(ref)
            .getAsString() : ref;
        int end = s.indexOf('(');
        if (end < 0) end = s.indexOf(':');
        if (end >= 0) s = s.substring(0, end);
        s = s.substring(s.lastIndexOf(';') + 1);
        return s.endsWith("*") ? s.substring(0, s.length() - 1) : s;
    }

    private static List<String> targets(ClassNode mixin) {
        List<String> out = new ArrayList<>();
        AnnotationNode a = find(mixin.visibleAnnotations, mixin.invisibleAnnotations, "Mixin");
        if (a == null) return out;
        if (value(a, "value") instanceof List<?>l) for (Object t : l) out.add(((Type) t).getInternalName());
        if (value(a, "targets") instanceof List<?>l) for (Object t : l) out.add(
            t.toString()
                .replace('.', '/'));
        return out;
    }

    private static AnnotationNode find(List<AnnotationNode> seen, List<AnnotationNode> unseen, String... names) {
        for (List<AnnotationNode> l : Arrays.asList(seen, unseen)) if (l != null)
            for (AnnotationNode a : l) for (String n : names) if (a.desc.endsWith("/" + n + ";")) return a;
        return null;
    }

    private static Object value(AnnotationNode a, String key) {
        if (a.values != null)
            for (int i = 0; i < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static ClassNode read(InputStream in) throws IOException {
        try (InputStream s = in) {
            ClassNode n = new ClassNode();
            new ClassReader(s).accept(n, ClassReader.SKIP_CODE);
            return n;
        }
    }
}
