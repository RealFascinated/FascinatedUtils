package cc.fascinated.alumite.verification.mixin;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Checks each compiled mixin against the named Minecraft classes of one version target, and fingerprints the target methods
 * that replacement hooks inject into. Every check either passes, adds a failure, or throws when a class cannot be read, so a
 * clean report means each listed check was made. The checks are structural: they do not model Mixin's visibility or
 * {@code @Final} rules, and they do not run the game.
 */
public class MixinVerifier implements AutoCloseable {
	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String SHADOW_ANNOTATION = "Lorg/spongepowered/asm/mixin/Shadow;";
	private static final String ACCESSOR_ANNOTATION = "Lorg/spongepowered/asm/mixin/gen/Accessor;";
	private static final String INVOKER_ANNOTATION = "Lorg/spongepowered/asm/mixin/gen/Invoker;";
	private static final String OVERWRITE_ANNOTATION = "Lorg/spongepowered/asm/mixin/Overwrite;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";
	private static final String CALLBACK_INFO_DESCRIPTOR_PREFIX = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo";
	private static final String MIXIN_PACKAGE_DESCRIPTOR = "Lorg/spongepowered/asm/mixin/";
	private static final String MIXIN_EXTRAS_PACKAGE_DESCRIPTOR = "Lcom/llamalad7/mixinextras/";
	private static final String LOCAL_ANNOTATION_SUFFIX = "/sugar/Local;";
	private static final String DEFAULT_SHADOW_PREFIX = "shadow$";
	private static final String[] GAME_PACKAGES = {"net/minecraft/", "com/mojang/"};
	private static final String FIELDS_FINGERPRINT_SUFFIX = "#<fields>";
	private static final String[] CONSTANT_VALUE_KEYS = {"intValue", "floatValue", "longValue", "doubleValue", "stringValue"};

	private final List<Path> classpathEntries;
	private final List<Path> mixinClassDirectories;
	private final Map<Path, ZipFile> openedJars = new HashMap<>();
	private final Map<String, ClassNode> classCache = new HashMap<>();
	private final Map<String, Map<String, String>> computedFingerprints = new LinkedHashMap<>();
	private final List<String> failures = new ArrayList<>();
	private final Set<String> failingMixins = new LinkedHashSet<>();
	private int memberCount;

	/**
	 * Opens the classpath and the directories holding the compiled mixins.
	 *
	 * @param classpathEntries the named Minecraft jar, its libraries and any other jars or class directories a target resolves against
	 * @param mixinClassDirectories the compiled output directories that contain the mixin classes
	 * @throws IOException if a classpath jar cannot be opened
	 */
	public MixinVerifier(List<Path> classpathEntries, List<Path> mixinClassDirectories) throws IOException {
		this.classpathEntries = List.copyOf(classpathEntries);
		this.mixinClassDirectories = List.copyOf(mixinClassDirectories);
		for (Path classpathEntry : this.classpathEntries) {
			if (!Files.isDirectory(classpathEntry)) {
				openedJars.put(classpathEntry, new ZipFile(classpathEntry.toFile()));
			}
		}
	}

	/**
	 * Runs every mixin check and the fingerprint gate.
	 *
	 * @param mixinClassNames the dotted names of the mixins listed in the mixin config
	 * @param fingerprintedMixinClassNames the dotted names of the replacement hooks whose target methods are fingerprinted
	 * @param fingerprintFile the file holding the stored target-method fingerprints of those hooks
	 * @return the counts and the failures of the run
	 * @throws IOException if the fingerprint file cannot be read
	 */
	public MixinVerificationReport verify(List<String> mixinClassNames, List<String> fingerprintedMixinClassNames, Path fingerprintFile) throws IOException {
		for (String mixinClassName : mixinClassNames) {
			checkMixin(mixinClassName.replace('.', '/'));
		}
		Set<String> configuredMixins = new LinkedHashSet<>();
		mixinClassNames.forEach(mixinClassName -> configuredMixins.add(mixinClassName.replace('.', '/')));
		List<String> fingerprintedMixins = fingerprintedMixinClassNames.stream().map(mixinClassName -> mixinClassName.replace('.', '/')).toList();
		int fingerprintCount = checkFingerprints(fingerprintFile, configuredMixins, fingerprintedMixins);
		int passedMixinCount = mixinClassNames.size() - failingMixins.size();
		return new MixinVerificationReport(mixinClassNames.size(), passedMixinCount, memberCount, fingerprintCount, List.copyOf(failures));
	}

	/**
	 * Closes the jars opened for the classpath.
	 *
	 * @throws IOException if a jar cannot be closed
	 */
	@Override
	public void close() throws IOException {
		for (ZipFile openedJar : openedJars.values()) {
			openedJar.close();
		}
	}

	/**
	 * Checks one mixin against each of its targets and checks every game member its body references.
	 *
	 * @param mixinInternalName the internal name of the mixin class
	 */
	private void checkMixin(String mixinInternalName) {
		String simpleName = simpleName(mixinInternalName);
		ClassNode mixin = readMixinClass(mixinInternalName);
		if (mixin == null) {
			fail(simpleName, "compiled class not found in the mixin output directories");
			return;
		}
		List<String> targetNames = mixinTargets(mixin);
		if (targetNames.isEmpty()) {
			fail(simpleName, "@Mixin lists no target");
		}
		for (String targetName : targetNames) {
			ClassNode target = findClass(targetName);
			if (target == null) {
				fail(simpleName, "target " + targetName + " is not in the named Minecraft classpath");
				continue;
			}
			memberCount++;
			boolean shadowsFields = false;
			for (FieldNode field : mixin.fields) {
				if (hasAnnotation(field.visibleAnnotations, field.invisibleAnnotations, SHADOW_ANNOTATION)) {
					checkShadowField(simpleName, field, target);
					shadowsFields = true;
				}
			}
			if (shadowsFields) {
				// A copy hook depends on every declared field of its target, so the field list is fingerprinted too.
				computedFingerprints.computeIfAbsent(mixinInternalName, key -> new LinkedHashMap<>())
						.put(target.name + FIELDS_FINGERPRINT_SUFFIX, fieldsFingerprint(target));
			}
			for (MethodNode method : mixin.methods) {
				checkMethodAnnotations(simpleName, mixinInternalName, method, target);
			}
		}
		checkMemberReferences(simpleName, mixin);
	}

	/**
	 * Checks the member annotations of one mixin method against a target: shadow, accessor, invoker, overwrite and injectors.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param mixinInternalName the mixin's internal class name, for the fingerprint table
	 * @param method the mixin method
	 * @param target the target class
	 */
	private void checkMethodAnnotations(String simpleName, String mixinInternalName, MethodNode method, ClassNode target) {
		List<AnnotationNode> annotations = allAnnotations(method.visibleAnnotations, method.invisibleAnnotations);
		for (AnnotationNode annotation : annotations) {
			if (SHADOW_ANNOTATION.equals(annotation.desc)) {
				checkShadowMethod(simpleName, method, target, shadowName(annotation, method.name));
			} else if (ACCESSOR_ANNOTATION.equals(annotation.desc)) {
				checkAccessor(simpleName, method, target, valueOr(annotation, "value", null));
			} else if (INVOKER_ANNOTATION.equals(annotation.desc)) {
				checkInvoker(simpleName, method, target, valueOr(annotation, "value", null));
			} else if (OVERWRITE_ANNOTATION.equals(annotation.desc)) {
				checkSelectedMethods(simpleName, mixinInternalName, target, List.of(method.name + method.desc), method);
			} else if (annotation.desc.startsWith(MIXIN_PACKAGE_DESCRIPTOR) || annotation.desc.startsWith(MIXIN_EXTRAS_PACKAGE_DESCRIPTOR)) {
				if (annotationValue(annotation, "method") != null) {
					checkInjector(simpleName, mixinInternalName, method, annotation, target);
				}
			}
		}
	}

	/**
	 * Checks an injector's method selectors, its {@code @At} points and its {@code @Constant} values against the target.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param mixinInternalName the mixin's internal class name, for the fingerprint table
	 * @param handler the handler method the injector annotates
	 * @param injector the injector annotation
	 * @param target the target class
	 */
	private void checkInjector(String simpleName, String mixinInternalName, MethodNode handler, AnnotationNode injector, ClassNode target) {
		List<String> selectors = stringList(annotationValue(injector, "method"));
		List<AnnotationNode> points = annotationList(annotationValue(injector, "at"));
		List<AnnotationNode> constants = annotationList(annotationValue(injector, "constant"));
		List<MethodNode> matchedMethods = checkSelectedMethods(simpleName, mixinInternalName, target, selectors, handler);
		if (matchedMethods.isEmpty()) {
			return;
		}
		if (INJECT_ANNOTATION.equals(injector.desc)) {
			checkInjectParameters(simpleName, handler, matchedMethods);
		}
		for (AnnotationNode point : points) {
			checkPoint(simpleName, point, matchedMethods);
		}
		for (AnnotationNode constant : constants) {
			checkConstant(simpleName, constant, matchedMethods);
		}
		checkLocalCaptures(simpleName, handler, matchedMethods);
	}

	/**
	 * Resolves method selectors against the declared methods of a target and records each match for the fingerprint gate.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param mixinInternalName the mixin's internal class name, for the fingerprint table
	 * @param target the target class
	 * @param selectors the selectors in {@code name} or {@code name(desc)} form; {@code *} matches any run of characters in the name
	 * @param handler the mixin handler, used only for the failure text
	 * @return the target methods that matched at least one selector
	 */
	private List<MethodNode> checkSelectedMethods(String simpleName, String mixinInternalName, ClassNode target, List<String> selectors, MethodNode handler) {
		List<MethodNode> matchedMethods = new ArrayList<>();
		for (String selector : selectors) {
			if (selector.startsWith("L")) {
				fail(simpleName, "selector " + selector + " on " + handler.name + " uses an owner, which is not supported");
				continue;
			}
			int parenthesisIndex = selector.indexOf('(');
			String namePattern = parenthesisIndex < 0 ? selector : selector.substring(0, parenthesisIndex);
			String desc = parenthesisIndex < 0 ? null : selector.substring(parenthesisIndex);
			int matchCount = 0;
			for (MethodNode candidate : target.methods) {
				if (matchesName(namePattern, candidate.name) && (desc == null || desc.equals(candidate.desc))) {
					matchedMethods.add(candidate);
					matchCount++;
				}
			}
			if (matchCount == 0) {
				fail(simpleName, "selector '" + selector + "' on " + handler.name + " matches no method in " + target.name);
			} else {
				memberCount++;
				for (MethodNode matched : matchedMethods) {
					computedFingerprints.computeIfAbsent(mixinInternalName, key -> new LinkedHashMap<>())
							.put(target.name + "#" + matched.name + matched.desc, fingerprint(matched));
				}
			}
		}
		return matchedMethods;
	}

	/**
	 * Checks one {@code @At} point. Only {@code INVOKE*}, {@code FIELD} and {@code NEW} points name a member that can be resolved;
	 * the other kinds (HEAD, RETURN, TAIL and so on) are structural and need no member check.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param point the {@code @At} annotation
	 * @param matchedMethods the target methods the injector matched
	 */
	private void checkPoint(String simpleName, AnnotationNode point, List<MethodNode> matchedMethods) {
		String kind = String.valueOf(annotationValue(point, "value"));
		boolean invoke = kind.startsWith("INVOKE");
		boolean field = kind.startsWith("FIELD");
		boolean newObject = kind.equals("NEW");
		if (!invoke && !field && !newObject) {
			return;
		}
		String reference = (String) annotationValue(point, "target");
		String[] parts = reference == null ? null : parseMemberReference(reference);
		if (parts == null) {
			fail(simpleName, "@At(" + kind + ") has no parsable target " + reference);
			return;
		}
		String owner = parts[0];
		String name = parts[1];
		String desc = parts[2];
		if (!hasClass(owner)) {
			fail(simpleName, "@At(" + kind + ") target owner " + owner + " is not in the classpath");
			return;
		}
		if (!newObject && !(field ? hasField(owner, name, desc) : hasMethod(owner, name, desc))) {
			fail(simpleName, "@At(" + kind + ") target " + reference + " does not exist");
			return;
		}
		int maxMatchCount = 0;
		for (MethodNode matched : matchedMethods) {
			int matchCount = 0;
			for (AbstractInsnNode insn : matched.instructions.toArray()) {
				if (newObject && insn instanceof TypeInsnNode typeInsn) {
					matchCount += typeInsn.getOpcode() == Opcodes.NEW && owner.equals(typeInsn.desc) ? 1 : 0;
				} else if (invoke && insn instanceof MethodInsnNode methodInsn) {
					matchCount += owner.equals(methodInsn.owner) && name.equals(methodInsn.name) && (desc == null || desc.equals(methodInsn.desc)) ? 1 : 0;
				} else if (field && insn instanceof FieldInsnNode fieldInsn) {
					matchCount += owner.equals(fieldInsn.owner) && name.equals(fieldInsn.name) && (desc == null || desc.equals(fieldInsn.desc)) ? 1 : 0;
				}
			}
			maxMatchCount = Math.max(maxMatchCount, matchCount);
		}
		checkOrdinal(simpleName, "@At(" + kind + ") " + reference, point, maxMatchCount);
		memberCount++;
	}

	/**
	 * Checks one {@code @Constant} value appears in the matched methods.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param constant the {@code @Constant} annotation
	 * @param matchedMethods the target methods the injector matched
	 */
	private void checkConstant(String simpleName, AnnotationNode constant, List<MethodNode> matchedMethods) {
		String key = null;
		for (String candidateKey : CONSTANT_VALUE_KEYS) {
			if (annotationValue(constant, candidateKey) != null) {
				key = candidateKey;
			}
		}
		if (key == null) {
			fail(simpleName, "@Constant has no value");
			return;
		}
		Object expected = annotationValue(constant, key);
		int maxMatchCount = 0;
		for (MethodNode matched : matchedMethods) {
			int matchCount = 0;
			for (AbstractInsnNode insn : matched.instructions.toArray()) {
				matchCount += constantMatches(insn, expected) ? 1 : 0;
			}
			maxMatchCount = Math.max(maxMatchCount, matchCount);
		}
		checkOrdinal(simpleName, "@Constant(" + key + "=" + expected + ")", constant, maxMatchCount);
		memberCount++;
	}

	/**
	 * Checks each {@code @Local} capture of a handler has a local of its type in the matched methods. The named classes carry no
	 * LocalVariableTable, so locals are counted as the parameters of that type plus the stores of its JVM family. That is an
	 * approximation of Mixin's frame analysis: it can over-count, so a passing ordinal is a structural check only.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param handler the handler method
	 * @param matchedMethods the target methods the injector matched
	 */
	private void checkLocalCaptures(String simpleName, MethodNode handler, List<MethodNode> matchedMethods) {
		Type[] argumentTypes = Type.getArgumentTypes(handler.desc);
		List<List<AnnotationNode>> parameterAnnotations = parameterAnnotations(handler, argumentTypes.length);
		for (int parameterIndex = 0; parameterIndex < argumentTypes.length; parameterIndex++) {
			for (AnnotationNode annotation : parameterAnnotations.get(parameterIndex)) {
				if (!annotation.desc.endsWith(LOCAL_ANNOTATION_SUFFIX) || Boolean.TRUE.equals(annotationValue(annotation, "argsOnly"))) {
					continue;
				}
				Type localType = argumentTypes[parameterIndex];
				int storeOpcode = storeOpcode(localType);
				int maxMatchCount = 0;
				for (MethodNode matched : matchedMethods) {
					int matchCount = 0;
					for (Type targetParameter : Type.getArgumentTypes(matched.desc)) {
						matchCount += targetParameter.equals(localType) ? 1 : 0;
					}
					for (AbstractInsnNode insn : matched.instructions.toArray()) {
						matchCount += insn instanceof VarInsnNode varInsn && varInsn.getOpcode() == storeOpcode ? 1 : 0;
					}
					maxMatchCount = Math.max(maxMatchCount, matchCount);
				}
				checkOrdinal(simpleName, "@Local " + localType + " on " + handler.name, annotation, maxMatchCount);
				memberCount++;
			}
		}
	}

	/**
	 * Checks an {@code @Inject} handler captures the target's parameters exactly, or none of them. A handler may declare only its
	 * callback, which Mixin allows for any target. Parameters of type {@code CallbackInfo} or {@code CallbackInfoReturnable} and
	 * parameters annotated {@code @Local} are not captured arguments, so they are left out of the comparison.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param handler the {@code @Inject} handler method
	 * @param matchedMethods the target methods the injector matched
	 */
	private void checkInjectParameters(String simpleName, MethodNode handler, List<MethodNode> matchedMethods) {
		Type[] handlerArgumentTypes = Type.getArgumentTypes(handler.desc);
		List<List<AnnotationNode>> handlerParameterAnnotations = parameterAnnotations(handler, handlerArgumentTypes.length);
		List<Type> capturedTypes = new ArrayList<>();
		for (int parameterIndex = 0; parameterIndex < handlerArgumentTypes.length; parameterIndex++) {
			Type parameterType = handlerArgumentTypes[parameterIndex];
			boolean callbackInfo = parameterType.getDescriptor().startsWith(CALLBACK_INFO_DESCRIPTOR_PREFIX);
			boolean localCapture = handlerParameterAnnotations.get(parameterIndex).stream().anyMatch(annotation -> annotation.desc.endsWith(LOCAL_ANNOTATION_SUFFIX));
			if (!callbackInfo && !localCapture) {
				capturedTypes.add(parameterType);
			}
		}
		if (capturedTypes.isEmpty()) {
			return;
		}
		for (MethodNode matched : matchedMethods) {
			List<Type> targetTypes = List.of(Type.getArgumentTypes(matched.desc));
			if (!capturedTypes.equals(targetTypes)) {
				fail(simpleName, "@Inject handler " + handler.name + handler.desc + " captures " + capturedTypes + " but " + matched.name + matched.desc + " takes " + targetTypes);
			}
		}
		memberCount++;
	}

	/**
	 * Fails when a point's ordinal asks for a match that does not exist, or when nothing matched at all.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param description what is being checked, for failure messages
	 * @param annotation the annotation that may carry an {@code ordinal}
	 * @param maxMatchCount the largest number of matches in one target method
	 */
	private void checkOrdinal(String simpleName, String description, AnnotationNode annotation, int maxMatchCount) {
		int ordinal = intValue(annotation, "ordinal", -1);
		if (maxMatchCount == 0) {
			fail(simpleName, description + " matches no instruction in the injection target");
		} else if (ordinal >= maxMatchCount) {
			fail(simpleName, description + " asks for ordinal " + ordinal + " but the target has " + maxMatchCount + " match(es)");
		}
	}

	/**
	 * Checks a {@code @Shadow} field is declared by the target class itself with the same descriptor and staticness. Mixin does
	 * not shadow fields a supertype declares, so an inherited field needs an accessor on the declaring class instead.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param field the shadow field
	 * @param target the target class
	 */
	private void checkShadowField(String simpleName, FieldNode field, ClassNode target) {
		String name = shadowName(findAnnotation(field.visibleAnnotations, field.invisibleAnnotations, SHADOW_ANNOTATION), field.name);
		FieldNode found = findFieldNode(target.name, name, field.desc);
		if (found == null) {
			fail(simpleName, "@Shadow field " + name + " " + field.desc + " is not in " + target.name);
		} else if (!declaresField(target, name, field.desc)) {
			fail(simpleName, "@Shadow field " + name + " " + field.desc + " is inherited, not declared by " + target.name + "; use an accessor on the declaring class");
		} else if ((found.access & Opcodes.ACC_STATIC) != (field.access & Opcodes.ACC_STATIC)) {
			fail(simpleName, "@Shadow field " + name + " staticness differs from " + target.name);
		}
		memberCount++;
	}

	/**
	 * Checks whether a class declares a field itself, without looking at its supertypes.
	 *
	 * @param node the class to search
	 * @param name the field name
	 * @param desc the field descriptor
	 * @return whether the class declares the field
	 */
	private static boolean declaresField(ClassNode node, String name, String desc) {
		return node.fields.stream().anyMatch(field -> field.name.equals(name) && field.desc.equals(desc));
	}

	/**
	 * Checks a {@code @Shadow} method is declared by the target class itself with the same descriptor and staticness. Mixin does
	 * not shadow methods a supertype declares, so an inherited method needs an accessor on the declaring class instead.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param method the shadow method
	 * @param target the target class
	 * @param name the target member name after the shadow prefix is removed
	 */
	private void checkShadowMethod(String simpleName, MethodNode method, ClassNode target, String name) {
		MethodNode found = findMethodNode(target.name, name, method.desc);
		if (found == null) {
			fail(simpleName, "@Shadow method " + name + method.desc + " is not in " + target.name);
		} else if (!declaresMethod(target, name, method.desc)) {
			fail(simpleName, "@Shadow method " + name + method.desc + " is inherited, not declared by " + target.name + "; use an accessor on the declaring class");
		} else if ((found.access & Opcodes.ACC_STATIC) != (method.access & Opcodes.ACC_STATIC)) {
			fail(simpleName, "@Shadow method " + name + " staticness differs from " + target.name);
		}
		memberCount++;
	}

	/**
	 * Checks whether a class declares a method itself, without looking at its supertypes.
	 *
	 * @param node the class to search
	 * @param name the method name
	 * @param desc the method descriptor
	 * @return whether the class declares the method
	 */
	private static boolean declaresMethod(ClassNode node, String name, String desc) {
		return node.methods.stream().anyMatch(method -> method.name.equals(name) && method.desc.equals(desc));
	}

	/**
	 * Checks an {@code @Accessor} names a target field of the type the accessor's getter returns or setter takes.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param method the accessor method
	 * @param target the target class
	 * @param explicitName the field name from the annotation, or {@code null} to derive it from the method name
	 */
	private void checkAccessor(String simpleName, MethodNode method, ClassNode target, String explicitName) {
		String fieldName = explicitName != null ? explicitName : derivedAccessorName(method.name);
		Type[] argumentTypes = Type.getArgumentTypes(method.desc);
		Type fieldType = argumentTypes.length == 0 ? Type.getReturnType(method.desc) : argumentTypes[0];
		FieldNode found = findFieldNode(target.name, fieldName, fieldType.getDescriptor());
		if (found == null) {
			fail(simpleName, "@Accessor " + method.name + " expects field " + fieldName + " " + fieldType.getDescriptor() + " in " + target.name);
		}
		memberCount++;
	}

	/**
	 * Checks an {@code @Invoker} names a target method with the invoker's exact descriptor.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param method the invoker method
	 * @param target the target class
	 * @param explicitName the method name from the annotation, or {@code null} to use the invoker's own name
	 */
	private void checkInvoker(String simpleName, MethodNode method, ClassNode target, String explicitName) {
		String methodName = explicitName != null ? explicitName : method.name;
		if (!hasMethod(target.name, methodName, method.desc)) {
			fail(simpleName, "@Invoker " + methodName + method.desc + " is not in " + target.name);
		}
		memberCount++;
	}

	/**
	 * Checks every game member and game class a mixin body references, once per distinct reference.
	 *
	 * @param simpleName the mixin's simple class name, for failure messages
	 * @param mixin the mixin class
	 */
	private void checkMemberReferences(String simpleName, ClassNode mixin) {
		Set<MemberReference> references = new LinkedHashSet<>();
		for (MethodNode method : mixin.methods) {
			for (AbstractInsnNode insn : method.instructions.toArray()) {
				if (insn instanceof MethodInsnNode methodInsn && isGameOwner(methodInsn.owner)) {
					references.add(new MemberReference(MemberKind.METHOD, methodInsn.owner, methodInsn.name, methodInsn.desc));
				} else if (insn instanceof FieldInsnNode fieldInsn && isGameOwner(fieldInsn.owner)) {
					references.add(new MemberReference(MemberKind.FIELD, fieldInsn.owner, fieldInsn.name, fieldInsn.desc));
				} else if (insn instanceof TypeInsnNode typeInsn && isGameOwner(typeInsn.desc)) {
					references.add(new MemberReference(MemberKind.CLASS, typeInsn.desc, null, null));
				}
			}
		}
		for (MemberReference reference : references) {
			boolean resolved = switch (reference.kind()) {
				case CLASS -> hasClass(reference.owner());
				case METHOD -> hasMethod(reference.owner(), reference.name(), reference.desc());
				case FIELD -> hasField(reference.owner(), reference.name(), reference.desc());
			};
			if (!resolved) {
				fail(simpleName, "references " + reference + " which is not in the named Minecraft classpath");
			}
			memberCount++;
		}
	}

	/**
	 * Compares the stored fingerprints of replacement hooks with the fingerprints computed from the named classes.
	 * A hook fails until its stored entry is reviewed and updated, and a stored entry fails when the hook no longer targets it.
	 *
	 * @param fingerprintFile the file with lines of {@code <mixin> <target>#<method><desc> <sha256>}
	 * @param configuredMixins the internal names of the mixins in the config
	 * @param fingerprintedMixins the internal names of the replacement hooks that must be fingerprinted
	 * @return the number of target methods whose stored fingerprint matched
	 * @throws IOException if the file cannot be read
	 */
	private int checkFingerprints(Path fingerprintFile, Set<String> configuredMixins, List<String> fingerprintedMixins) throws IOException {
		Map<String, Map<String, String>> storedFingerprints = readFingerprintFile(fingerprintFile);
		int matchedCount = 0;
		for (String fingerprintedMixin : fingerprintedMixins) {
			if (!configuredMixins.contains(fingerprintedMixin)) {
				fail(simpleName(fingerprintedMixin), "fingerprinted hook is not in the mixin config");
			}
		}
		for (String storedMixin : storedFingerprints.keySet()) {
			if (!fingerprintedMixins.contains(storedMixin)) {
				fail(simpleName(storedMixin), "stored fingerprints name a mixin that is not a fingerprinted hook");
			}
		}
		for (String fingerprintedMixin : fingerprintedMixins) {
			Map<String, String> stored = storedFingerprints.getOrDefault(fingerprintedMixin, Map.of());
			Map<String, String> computed = computedFingerprints.getOrDefault(fingerprintedMixin, Map.of());
			String simpleName = simpleName(fingerprintedMixin);
			if (computed.isEmpty()) {
				fail(simpleName, "fingerprinted hook matches no target method");
			}
			for (Map.Entry<String, String> computedEntry : computed.entrySet()) {
				String storedSha = stored.get(computedEntry.getKey());
				if (storedSha == null) {
					fail(simpleName, "fingerprint for " + computedEntry.getKey() + " is not stored; add '" + dottedName(fingerprintedMixin) + " " + computedEntry.getKey() + " " + computedEntry.getValue() + "' after review");
				} else if (!storedSha.equals(computedEntry.getValue())) {
					fail(simpleName, "fingerprint for " + computedEntry.getKey() + " changed from " + storedSha + " to " + computedEntry.getValue() + "; review the hook, then update its stored entry");
				} else {
					matchedCount++;
				}
			}
			for (String storedKey : stored.keySet()) {
				if (!computed.containsKey(storedKey)) {
					fail(simpleName, "stored fingerprint for " + storedKey + " is no longer targeted by this hook");
				}
			}
		}
		return matchedCount;
	}

	/**
	 * Reads the fingerprint file. Malformed lines throw, so a broken file cannot pass silently.
	 *
	 * @param fingerprintFile the fingerprint file
	 * @return the stored fingerprints keyed by internal mixin name, then by {@code <target>#<method><desc>}
	 * @throws IOException if the file cannot be read
	 */
	private static Map<String, Map<String, String>> readFingerprintFile(Path fingerprintFile) throws IOException {
		Map<String, Map<String, String>> storedFingerprints = new LinkedHashMap<>();
		if (!Files.exists(fingerprintFile)) {
			return storedFingerprints;
		}
		List<String> lines = Files.readAllLines(fingerprintFile, StandardCharsets.UTF_8);
		for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
			String line = lines.get(lineIndex).strip();
			if (line.isEmpty() || line.startsWith("#")) {
				continue;
			}
			String[] parts = line.split("\\s+");
			if (parts.length != 3 || !parts[1].contains("#")) {
				throw new IllegalStateException(fingerprintFile + ":" + (lineIndex + 1) + " is not '<mixin> <target>#<method><desc> <sha256>'");
			}
			storedFingerprints.computeIfAbsent(parts[0].replace('.', '/'), key -> new LinkedHashMap<>()).put(parts[1], parts[2]);
		}
		return storedFingerprints;
	}

	/**
	 * Hashes a method's instructions, ignoring labels, line numbers and frames so only the code itself is compared.
	 *
	 * @param method the target method
	 * @return the lowercase hex SHA-256 of the normalised instructions
	 */
	private static String fingerprint(MethodNode method) {
		StringBuilder text = new StringBuilder(method.desc).append('\n');
		for (AbstractInsnNode insn : method.instructions.toArray()) {
			if (insn.getOpcode() == -1) {
				continue;
			}
			text.append(insn.getOpcode());
			if (insn instanceof MethodInsnNode methodInsn) {
				text.append(' ').append(methodInsn.owner).append(' ').append(methodInsn.name).append(' ').append(methodInsn.desc).append(' ').append(methodInsn.itf);
			} else if (insn instanceof FieldInsnNode fieldInsn) {
				text.append(' ').append(fieldInsn.owner).append(' ').append(fieldInsn.name).append(' ').append(fieldInsn.desc);
			} else if (insn instanceof LdcInsnNode ldcInsn) {
				text.append(' ').append(ldcInsn.cst.getClass().getName()).append(' ').append(ldcInsn.cst);
			} else if (insn instanceof IntInsnNode intInsn) {
				text.append(' ').append(intInsn.operand);
			} else if (insn instanceof VarInsnNode varInsn) {
				text.append(' ').append(varInsn.var);
			} else if (insn instanceof IincInsnNode iincInsn) {
				text.append(' ').append(iincInsn.var).append(' ').append(iincInsn.incr);
			} else if (insn instanceof TypeInsnNode typeInsn) {
				text.append(' ').append(typeInsn.desc);
			} else if (insn instanceof InvokeDynamicInsnNode indyInsn) {
				text.append(' ').append(indyInsn.name).append(' ').append(indyInsn.desc).append(' ').append(indyInsn.bsm).append(' ').append(Arrays.toString(indyInsn.bsmArgs));
			} else if (insn instanceof MultiANewArrayInsnNode arrayInsn) {
				text.append(' ').append(arrayInsn.desc).append(' ').append(arrayInsn.dims);
			} else if (insn instanceof TableSwitchInsnNode tableInsn) {
				text.append(' ').append(tableInsn.min).append(' ').append(tableInsn.max);
			} else if (insn instanceof LookupSwitchInsnNode lookupInsn) {
				text.append(' ').append(lookupInsn.keys);
			}
			text.append('\n');
		}
		return sha256Hex(text.toString());
	}

	/**
	 * Hashes a class's declared fields in declaration order, so a field added or retyped by vanilla changes the fingerprint.
	 *
	 * @param target the target class
	 * @return the lowercase hex SHA-256 of the field list
	 */
	private static String fieldsFingerprint(ClassNode target) {
		StringBuilder text = new StringBuilder();
		for (FieldNode field : target.fields) {
			text.append(field.access).append(' ').append(field.name).append(' ').append(field.desc).append('\n');
		}
		return sha256Hex(text.toString());
	}

	/**
	 * Returns the lowercase hex SHA-256 of a text, encoded as UTF-8.
	 *
	 * @param text the text to hash
	 * @return the hex digest
	 */
	private static String sha256Hex(String text) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is required by the JDK", exception);
		}
	}

	/**
	 * Returns the targets a mixin declares, as internal names, from its {@code @Mixin} value and targets.
	 *
	 * @param mixin the mixin class
	 * @return the internal names of the target classes
	 */
	private static List<String> mixinTargets(ClassNode mixin) {
		List<String> targetNames = new ArrayList<>();
		AnnotationNode mixinAnnotation = findAnnotation(mixin.visibleAnnotations, mixin.invisibleAnnotations, MIXIN_ANNOTATION);
		if (mixinAnnotation == null) {
			return targetNames;
		}
		for (Object value : objectList(annotationValue(mixinAnnotation, "value"))) {
			targetNames.add(((Type) value).getInternalName());
		}
		for (Object target : objectList(annotationValue(mixinAnnotation, "targets"))) {
			targetNames.add(target.toString().replace('.', '/'));
		}
		return targetNames;
	}

	/**
	 * Reads one compiled mixin from the mixin output directories.
	 *
	 * @param mixinInternalName the internal class name
	 * @return the parsed mixin, or {@code null} when no output directory holds it
	 */
	private ClassNode readMixinClass(String mixinInternalName) {
		for (Path mixinClassDirectory : mixinClassDirectories) {
			Path classFile = mixinClassDirectory.resolve(mixinInternalName + ".class");
			if (Files.exists(classFile)) {
				try {
					return parseClass(Files.readAllBytes(classFile), mixinInternalName);
				} catch (IOException exception) {
					throw new IllegalStateException("cannot read " + classFile, exception);
				}
			}
		}
		return null;
	}

	/**
	 * Finds a named class on the classpath, caching the result.
	 *
	 * @param internalName the internal class name
	 * @return the parsed class, or {@code null} when no classpath entry holds it
	 */
	private ClassNode findClass(String internalName) {
		if (classCache.containsKey(internalName)) {
			return classCache.get(internalName);
		}
		ClassNode found = null;
		String classFileName = internalName + ".class";
		for (Path classpathEntry : classpathEntries) {
			byte[] bytes = null;
			if (Files.isDirectory(classpathEntry)) {
				Path classFile = classpathEntry.resolve(classFileName);
				if (Files.exists(classFile)) {
					try {
						bytes = Files.readAllBytes(classFile);
					} catch (IOException exception) {
						throw new IllegalStateException("cannot read " + classFile, exception);
					}
				}
			} else {
				ZipFile jar = openedJars.get(classpathEntry);
				ZipEntry entry = jar.getEntry(classFileName);
				if (entry != null) {
					try (var stream = jar.getInputStream(entry)) {
						bytes = stream.readAllBytes();
					} catch (IOException exception) {
						throw new IllegalStateException("cannot read " + classFileName + " from " + classpathEntry, exception);
					}
				}
			}
			if (bytes != null) {
				found = parseClass(bytes, internalName);
				break;
			}
		}
		classCache.put(internalName, found);
		return found;
	}

	/**
	 * Parses class bytes, throwing when they cannot be read so a broken class cannot be skipped.
	 *
	 * @param bytes the class file bytes
	 * @param internalName the class name, for the error message
	 * @return the parsed class
	 */
	private static ClassNode parseClass(byte[] bytes, String internalName) {
		ClassNode node = new ClassNode();
		try {
			new ClassReader(bytes).accept(node, 0);
		} catch (RuntimeException exception) {
			throw new IllegalStateException("cannot parse class " + internalName, exception);
		}
		return node;
	}

	/**
	 * Returns whether a class exists on the classpath, or is a JDK class.
	 *
	 * @param owner the internal class name
	 * @return {@code true} when the class resolves
	 */
	private boolean hasClass(String owner) {
		return findClass(owner) != null || jdkClass(owner) != null;
	}

	/**
	 * Returns whether a method exists in a class or its supertypes, matching by name and, when given, by descriptor.
	 * ASM classes come from the classpath; JDK classes are read by reflection, so inherited JDK members resolve too.
	 *
	 * @param owner the internal class name
	 * @param name the method name
	 * @param desc the method descriptor, or {@code null} to match any descriptor
	 * @return {@code true} when the method resolves
	 */
	private boolean hasMethod(String owner, String name, String desc) {
		ClassNode node = findClass(owner);
		if (node != null) {
			for (MethodNode method : node.methods) {
				if (method.name.equals(name) && (desc == null || desc.equals(method.desc))) {
					return true;
				}
			}
			return (node.superName != null && hasMethod(node.superName, name, desc)) || node.interfaces.stream().anyMatch(interfaceName -> hasMethod(interfaceName, name, desc));
		}
		Class<?> jdkClass = jdkClass(owner);
		if (jdkClass == null) {
			return false;
		}
		for (java.lang.reflect.Method method : jdkClass.getDeclaredMethods()) {
			if (method.getName().equals(name) && (desc == null || desc.equals(Type.getMethodDescriptor(method)))) {
				return true;
			}
		}
		return (jdkClass.getSuperclass() != null && hasMethod(Type.getInternalName(jdkClass.getSuperclass()), name, desc))
				|| Arrays.stream(jdkClass.getInterfaces()).anyMatch(interfaceClass -> hasMethod(Type.getInternalName(interfaceClass), name, desc));
	}

	/**
	 * Returns whether a field exists in a class or its supertypes, matching by name and, when given, by descriptor.
	 * See {@link #hasMethod} for how ASM and JDK classes are read.
	 *
	 * @param owner the internal class name
	 * @param name the field name
	 * @param desc the field descriptor, or {@code null} to match any descriptor
	 * @return {@code true} when the field resolves
	 */
	private boolean hasField(String owner, String name, String desc) {
		ClassNode node = findClass(owner);
		if (node != null) {
			for (FieldNode field : node.fields) {
				if (field.name.equals(name) && (desc == null || desc.equals(field.desc))) {
					return true;
				}
			}
			return (node.superName != null && hasField(node.superName, name, desc)) || node.interfaces.stream().anyMatch(interfaceName -> hasField(interfaceName, name, desc));
		}
		Class<?> jdkClass = jdkClass(owner);
		if (jdkClass == null) {
			return false;
		}
		for (java.lang.reflect.Field field : jdkClass.getDeclaredFields()) {
			if (field.getName().equals(name) && (desc == null || desc.equals(Type.getDescriptor(field.getType())))) {
				return true;
			}
		}
		return (jdkClass.getSuperclass() != null && hasField(Type.getInternalName(jdkClass.getSuperclass()), name, desc))
				|| Arrays.stream(jdkClass.getInterfaces()).anyMatch(interfaceClass -> hasField(Type.getInternalName(interfaceClass), name, desc));
	}

	/**
	 * Finds a method in a class or its supertypes on the classpath.
	 *
	 * @param owner the internal class name
	 * @param name the method name
	 * @param desc the method descriptor, or {@code null} to match any descriptor
	 * @return the first matching method, or {@code null} when none is on the classpath
	 */
	private MethodNode findMethodNode(String owner, String name, String desc) {
		ClassNode node = findClass(owner);
		if (node == null) {
			return null;
		}
		for (MethodNode method : node.methods) {
			if (method.name.equals(name) && (desc == null || desc.equals(method.desc))) {
				return method;
			}
		}
		if (node.superName != null) {
			MethodNode inherited = findMethodNode(node.superName, name, desc);
			if (inherited != null) {
				return inherited;
			}
		}
		for (String interfaceName : node.interfaces) {
			MethodNode inherited = findMethodNode(interfaceName, name, desc);
			if (inherited != null) {
				return inherited;
			}
		}
		return null;
	}

	/**
	 * Finds a field in a class or its supertypes on the classpath.
	 *
	 * @param owner the internal class name
	 * @param name the field name
	 * @param desc the field descriptor, or {@code null} to match any descriptor
	 * @return the first matching field, or {@code null} when none is on the classpath
	 */
	private FieldNode findFieldNode(String owner, String name, String desc) {
		ClassNode node = findClass(owner);
		if (node == null) {
			return null;
		}
		for (FieldNode field : node.fields) {
			if (field.name.equals(name) && (desc == null || desc.equals(field.desc))) {
				return field;
			}
		}
		if (node.superName != null) {
			FieldNode inherited = findFieldNode(node.superName, name, desc);
			if (inherited != null) {
				return inherited;
			}
		}
		for (String interfaceName : node.interfaces) {
			FieldNode inherited = findFieldNode(interfaceName, name, desc);
			if (inherited != null) {
				return inherited;
			}
		}
		return null;
	}

	/**
	 * Returns the JDK class for an internal name, or {@code null} when it is not a JDK class.
	 *
	 * @param internalName the internal class name
	 * @return the reflective class, or {@code null}
	 */
	private static Class<?> jdkClass(String internalName) {
		if (!internalName.startsWith("java/")) {
			return null;
		}
		try {
			return Class.forName(internalName.replace('/', '.'), false, ClassLoader.getPlatformClassLoader());
		} catch (ClassNotFoundException exception) {
			return null;
		}
	}

	/**
	 * Returns whether an owner belongs to the game packages whose members a mixin body must resolve.
	 *
	 * @param internalName the internal class name or array descriptor
	 * @return {@code true} for net/minecraft and com/mojang names
	 */
	private static boolean isGameOwner(String internalName) {
		for (String gamePackage : GAME_PACKAGES) {
			if (internalName.startsWith(gamePackage)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Returns whether a constant instruction carries the expected value.
	 *
	 * @param insn the instruction
	 * @param expected the expected value: an Integer, Long, Float, Double or String
	 * @return {@code true} when the instruction pushes the value
	 */
	private static boolean constantMatches(AbstractInsnNode insn, Object expected) {
		if (insn instanceof LdcInsnNode ldcInsn) {
			return expected.equals(ldcInsn.cst);
		}
		if (expected instanceof Integer intValue) {
			if (insn instanceof IntInsnNode intInsn && (intInsn.getOpcode() == Opcodes.BIPUSH || intInsn.getOpcode() == Opcodes.SIPUSH)) {
				return intInsn.operand == intValue;
			}
			return insn.getOpcode() >= Opcodes.ICONST_M1 && insn.getOpcode() <= Opcodes.ICONST_5 && insn.getOpcode() - Opcodes.ICONST_0 == intValue;
		}
		if (expected instanceof Long longValue) {
			return insn.getOpcode() >= Opcodes.LCONST_0 && insn.getOpcode() <= Opcodes.LCONST_1 && insn.getOpcode() - Opcodes.LCONST_0 == longValue;
		}
		if (expected instanceof Float floatValue) {
			return insn.getOpcode() >= Opcodes.FCONST_0 && insn.getOpcode() <= Opcodes.FCONST_2 && insn.getOpcode() - Opcodes.FCONST_0 == floatValue;
		}
		if (expected instanceof Double doubleValue) {
			return insn.getOpcode() >= Opcodes.DCONST_0 && insn.getOpcode() <= Opcodes.DCONST_1 && insn.getOpcode() - Opcodes.DCONST_0 == doubleValue;
		}
		return false;
	}

	/**
	 * Returns the store opcode for a local of a type.
	 *
	 * @param type the local's type
	 * @return the store opcode in the JVM family for the type
	 */
	private static int storeOpcode(Type type) {
		return switch (type.getSort()) {
			case Type.LONG -> Opcodes.LSTORE;
			case Type.FLOAT -> Opcodes.FSTORE;
			case Type.DOUBLE -> Opcodes.DSTORE;
			case Type.ARRAY, Type.OBJECT -> Opcodes.ASTORE;
			default -> Opcodes.ISTORE;
		};
	}

	/**
	 * Splits a member reference such as {@code Lowner;name(desc)} or {@code Lowner;name:desc} into owner, name and descriptor.
	 *
	 * @param reference the reference in Mixin's target syntax
	 * @return {@code [owner, name, descriptor]} with absent parts left {@code null}, or {@code null} when it is not that syntax
	 */
	private static String[] parseMemberReference(String reference) {
		int semicolonIndex = reference.indexOf(';');
		if (!reference.startsWith("L") || semicolonIndex < 0) {
			return null;
		}
		String owner = reference.substring(1, semicolonIndex);
		String member = reference.substring(semicolonIndex + 1);
		if (member.isEmpty()) {
			return new String[]{owner, null, null};
		}
		int parenthesisIndex = member.indexOf('(');
		if (parenthesisIndex >= 0) {
			return new String[]{owner, member.substring(0, parenthesisIndex), member.substring(parenthesisIndex)};
		}
		int colonIndex = member.indexOf(':');
		if (colonIndex >= 0) {
			return new String[]{owner, member.substring(0, colonIndex), member.substring(colonIndex + 1)};
		}
		return new String[]{owner, member, null};
	}

	/**
	 * Returns whether a selector name pattern matches a method or field name, where {@code *} matches any run of characters.
	 *
	 * @param pattern the selector name, possibly containing {@code *}
	 * @param name the candidate name
	 * @return {@code true} when the name matches
	 */
	private static boolean matchesName(String pattern, String name) {
		if (!pattern.contains("*")) {
			return pattern.equals(name);
		}
		String regex = String.join(".*", Arrays.stream(pattern.split("\\*", -1)).map(Pattern::quote).toList());
		return name.matches(regex);
	}

	/**
	 * Returns the field name an accessor implies when its annotation names none: {@code getFoo}, {@code setFoo} and {@code isFoo} map to {@code foo}.
	 *
	 * @param accessorName the accessor method name
	 * @return the derived field name
	 */
	private static String derivedAccessorName(String accessorName) {
		for (String prefix : new String[]{"get", "set", "is"}) {
			if (accessorName.startsWith(prefix) && accessorName.length() > prefix.length()) {
				String stripped = accessorName.substring(prefix.length());
				return Character.toLowerCase(stripped.charAt(0)) + stripped.substring(1);
			}
		}
		return accessorName;
	}

	/**
	 * Returns the target member name a shadow refers to, with the shadow prefix removed.
	 *
	 * @param shadowAnnotation the {@code @Shadow} annotation
	 * @param mixinName the mixin member name
	 * @return the target member name
	 */
	private static String shadowName(AnnotationNode shadowAnnotation, String mixinName) {
		String prefix = valueOr(shadowAnnotation, "prefix", DEFAULT_SHADOW_PREFIX);
		return mixinName.startsWith(prefix) ? mixinName.substring(prefix.length()) : mixinName;
	}

	/**
	 * Returns the parameter annotations of a handler, visible and invisible, indexed by parameter.
	 *
	 * @param handler the handler method
	 * @param parameterCount the number of parameters in the handler descriptor
	 * @return one annotation list per parameter
	 */
	private static List<List<AnnotationNode>> parameterAnnotations(MethodNode handler, int parameterCount) {
		List<List<AnnotationNode>> result = new ArrayList<>();
		for (int parameterIndex = 0; parameterIndex < parameterCount; parameterIndex++) {
			List<AnnotationNode> annotations = new ArrayList<>();
			if (handler.visibleParameterAnnotations != null && parameterIndex < handler.visibleParameterAnnotations.length && handler.visibleParameterAnnotations[parameterIndex] != null) {
				annotations.addAll(handler.visibleParameterAnnotations[parameterIndex]);
			}
			if (handler.invisibleParameterAnnotations != null && parameterIndex < handler.invisibleParameterAnnotations.length && handler.invisibleParameterAnnotations[parameterIndex] != null) {
				annotations.addAll(handler.invisibleParameterAnnotations[parameterIndex]);
			}
			result.add(annotations);
		}
		return result;
	}

	/**
	 * Returns every annotation of a node, visible and invisible, since Mixin annotations are mostly class-retained.
	 *
	 * @param visibleAnnotations the visible annotations, possibly {@code null}
	 * @param invisibleAnnotations the invisible annotations, possibly {@code null}
	 * @return the combined list
	 */
	private static List<AnnotationNode> allAnnotations(List<AnnotationNode> visibleAnnotations, List<AnnotationNode> invisibleAnnotations) {
		List<AnnotationNode> annotations = new ArrayList<>();
		if (visibleAnnotations != null) {
			annotations.addAll(visibleAnnotations);
		}
		if (invisibleAnnotations != null) {
			annotations.addAll(invisibleAnnotations);
		}
		return annotations;
	}

	/**
	 * Finds one annotation by descriptor.
	 *
	 * @param visibleAnnotations the visible annotations, possibly {@code null}
	 * @param invisibleAnnotations the invisible annotations, possibly {@code null}
	 * @param descriptor the annotation descriptor
	 * @return the annotation, or {@code null} when absent
	 */
	private static AnnotationNode findAnnotation(List<AnnotationNode> visibleAnnotations, List<AnnotationNode> invisibleAnnotations, String descriptor) {
		for (AnnotationNode annotation : allAnnotations(visibleAnnotations, invisibleAnnotations)) {
			if (descriptor.equals(annotation.desc)) {
				return annotation;
			}
		}
		return null;
	}

	/**
	 * Returns whether a node carries an annotation by descriptor.
	 *
	 * @param visibleAnnotations the visible annotations, possibly {@code null}
	 * @param invisibleAnnotations the invisible annotations, possibly {@code null}
	 * @param descriptor the annotation descriptor
	 * @return {@code true} when present
	 */
	private static boolean hasAnnotation(List<AnnotationNode> visibleAnnotations, List<AnnotationNode> invisibleAnnotations, String descriptor) {
		return findAnnotation(visibleAnnotations, invisibleAnnotations, descriptor) != null;
	}

	/**
	 * Reads one annotation element.
	 *
	 * @param annotation the annotation
	 * @param key the element name
	 * @return the element value, or {@code null} when the element is absent
	 */
	private static Object annotationValue(AnnotationNode annotation, String key) {
		if (annotation.values == null) {
			return null;
		}
		for (int valueIndex = 0; valueIndex < annotation.values.size(); valueIndex += 2) {
			if (key.equals(annotation.values.get(valueIndex))) {
				return annotation.values.get(valueIndex + 1);
			}
		}
		return null;
	}

	/**
	 * Reads a string element, or a default when it is absent.
	 *
	 * @param annotation the annotation
	 * @param key the element name
	 * @param defaultValue the value to use when the element is absent
	 * @return the element value or the default
	 */
	private static String valueOr(AnnotationNode annotation, String key, String defaultValue) {
		Object value = annotationValue(annotation, key);
		return value == null ? defaultValue : value.toString();
	}

	/**
	 * Reads an integer element, or a default when it is absent.
	 *
	 * @param annotation the annotation
	 * @param key the element name
	 * @param defaultValue the value to use when the element is absent
	 * @return the element value or the default
	 */
	private static int intValue(AnnotationNode annotation, String key, int defaultValue) {
		Object value = annotationValue(annotation, key);
		return value == null ? defaultValue : (Integer) value;
	}

	/**
	 * Returns an element value as a list. ASM stores single values and arrays differently, so both shapes are accepted.
	 *
	 * @param value the element value
	 * @return the values, empty when the element is absent
	 */
	private static List<Object> objectList(Object value) {
		if (value == null) {
			return List.of();
		}
		return value instanceof List<?> list ? new ArrayList<>(list) : List.of(value);
	}

	/**
	 * Returns an element value as a string list.
	 *
	 * @param value the element value
	 * @return the strings, empty when the element is absent
	 */
	private static List<String> stringList(Object value) {
		return objectList(value).stream().map(String::valueOf).toList();
	}

	/**
	 * Returns an element value as a list of nested annotations.
	 *
	 * @param value the element value
	 * @return the annotations, empty when the element is absent
	 */
	private static List<AnnotationNode> annotationList(Object value) {
		List<AnnotationNode> annotations = new ArrayList<>();
		for (Object element : objectList(value)) {
			annotations.add((AnnotationNode) element);
		}
		return annotations;
	}

	/**
	 * Returns the simple class name of an internal name.
	 *
	 * @param internalName the internal class name
	 * @return the name after the last slash
	 */
	private static String simpleName(String internalName) {
		return internalName.substring(internalName.lastIndexOf('/') + 1);
	}

	/**
	 * Returns the dotted class name of an internal name.
	 *
	 * @param internalName the internal class name
	 * @return the dotted name
	 */
	private static String dottedName(String internalName) {
		return internalName.replace('/', '.');
	}

	/**
	 * Records a failed check and remembers which mixin failed.
	 *
	 * @param simpleName the mixin's simple class name
	 * @param message the reason
	 */
	private void fail(String simpleName, String message) {
		failures.add(simpleName + ": " + message);
		failingMixins.add(simpleName);
	}

	/**
	 * Kind of a game reference in a mixin body.
	 */
	private enum MemberKind {
		CLASS,
		METHOD,
		FIELD
	}

	/**
	 * A game class, method or field a mixin body references.
	 *
	 * @param kind what the reference is
	 * @param owner the internal class name
	 * @param name the member name, or {@code null} for a class
	 * @param desc the member descriptor, or {@code null} for a class
	 */
	private record MemberReference(MemberKind kind, String owner, String name, String desc) {
	}
}
