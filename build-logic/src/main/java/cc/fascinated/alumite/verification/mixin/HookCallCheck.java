package cc.fascinated.alumite.verification.mixin;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Checks that the compiled classes of one version call every public method of the shared hook classes. A hook that no
 * compiled class calls is dead code in that version, which happens when a mixin that called it is dropped. Calls made
 * through a subclass count for the superclass method they reach.
 */
public class HookCallCheck {
	private static final String CLASS_FILE_SUFFIX = ".class";

	private HookCallCheck() {
	}

	/**
	 * Lists every public method of the hook classes that no class in the directories calls.
	 *
	 * @param classDirectories the compiled class directories of the version
	 * @param hookClassNames   the dotted names of the shared hook classes
	 * @return one failure message per uncalled hook method, empty when every hook method is called
	 * @throws IOException if a class file cannot be read
	 */
	public static List<String> findUncalledHookMethods(List<Path> classDirectories, List<String> hookClassNames) throws IOException {
		Map<String, ClassNode> classesByName = readClasses(classDirectories);
		Set<String> calledMethodKeys = collectCalledMethodKeys(classesByName);
		List<String> failures = new ArrayList<>();
		for (String hookClassName : hookClassNames) {
			String internalName = hookClassName.replace('.', '/');
			ClassNode hookClass = classesByName.get(internalName);
			if (hookClass == null) {
				failures.add("shared hook class " + hookClassName + " is not compiled into this version");
				continue;
			}
			for (MethodNode method : hookClass.methods) {
				boolean isPublicMethod = (method.access & Opcodes.ACC_PUBLIC) != 0 && !method.name.startsWith("<");
				if (isPublicMethod && !calledMethodKeys.contains(internalName + "#" + method.name)) {
					failures.add("shared hook " + hookClassName.substring(hookClassName.lastIndexOf('.') + 1) + "." + method.name
							+ "() is never called by this version");
				}
			}
		}
		return failures;
	}

	/**
	 * Reads every class file under the directories into a tree, keyed by internal name.
	 *
	 * @param classDirectories the compiled class directories
	 * @return the parsed classes keyed by internal name
	 * @throws IOException if a class file cannot be read
	 */
	private static Map<String, ClassNode> readClasses(List<Path> classDirectories) throws IOException {
		Map<String, ClassNode> classesByName = new HashMap<>();
		for (Path classDirectory : classDirectories) {
			if (!Files.isDirectory(classDirectory)) {
				continue;
			}
			try (Stream<Path> files = Files.walk(classDirectory)) {
				for (Path classFile : files.filter(file -> file.toString().endsWith(CLASS_FILE_SUFFIX)).toList()) {
					ClassNode classNode = new ClassNode();
					new ClassReader(Files.readAllBytes(classFile)).accept(classNode, ClassReader.SKIP_FRAMES);
					classesByName.put(classNode.name, classNode);
				}
			}
		}
		return classesByName;
	}

	/**
	 * Collects every {@code owner#name} that a method instruction or a method handle in the classes references. A call
	 * through a subclass also counts for each superclass that declares the method, so the hook classes see their
	 * inherited calls.
	 *
	 * @param classesByName the parsed classes keyed by internal name
	 * @return the referenced method keys in {@code owner#name} form
	 */
	private static Set<String> collectCalledMethodKeys(Map<String, ClassNode> classesByName) {
		Set<String> referencedMethodKeys = new HashSet<>();
		for (ClassNode classNode : classesByName.values()) {
			for (MethodNode method : classNode.methods) {
				for (AbstractInsnNode instruction : method.instructions.toArray()) {
					if (instruction instanceof MethodInsnNode methodInstruction) {
						referencedMethodKeys.add(methodInstruction.owner + "#" + methodInstruction.name);
					} else if (instruction instanceof InvokeDynamicInsnNode dynamicInstruction) {
						for (Object bootstrapArgument : dynamicInstruction.bsmArgs) {
							if (bootstrapArgument instanceof Handle handle) {
								referencedMethodKeys.add(handle.getOwner() + "#" + handle.getName());
							}
						}
					}
				}
			}
		}
		Set<String> calledMethodKeys = new HashSet<>();
		for (String referencedMethodKey : referencedMethodKeys) {
			int separator = referencedMethodKey.indexOf('#');
			String methodName = referencedMethodKey.substring(separator + 1);
			String ownerName = referencedMethodKey.substring(0, separator);
			for (String ancestorName = ownerName; ancestorName != null; ) {
				calledMethodKeys.add(ancestorName + "#" + methodName);
				ClassNode ancestor = classesByName.get(ancestorName);
				ancestorName = ancestor == null ? null : ancestor.superName;
			}
		}
		return calledMethodKeys;
	}
}
