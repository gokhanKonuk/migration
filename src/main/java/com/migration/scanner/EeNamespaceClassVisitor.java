package com.migration.scanner;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.TypePath;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * ASM {@link ClassVisitor} that collects all references to Jakarta EE
 * {@code javax.*} namespaces found in a compiled class file.
 *
 * <p>It checks every place in the bytecode where a class name or type
 * descriptor can appear:
 * <ul>
 *   <li>superclass / implemented interfaces</li>
 *   <li>field descriptors and their annotations</li>
 *   <li>method descriptors, parameter types, exception tables, and their annotations</li>
 *   <li>local variable type descriptors (LVT)</li>
 *   <li>invoke-dynamic bootstrap method handles</li>
 *   <li>annotation type references anywhere in the class</li>
 * </ul>
 *
 * <p>SE {@code javax.*} packages (crypto, sql, swing, etc.) are deliberately
 * ignored because Eclipse Transformer only migrates the EE subset.
 */
public class EeNamespaceClassVisitor extends ClassVisitor {

    /** Internal (slash-form) name of the class being visited, for reporting. */
    private String visitedClassName;

    /**
     * All EE {@code javax.*} references found, in dotted form
     * (e.g. {@code javax.servlet.http.HttpServletRequest}).
     */
    private final Set<String> eeReferences = new LinkedHashSet<>();

    public EeNamespaceClassVisitor() {
        super(Opcodes.ASM9);
    }

    // -------------------------------------------------------------------------
    // Class-level visitors
    // -------------------------------------------------------------------------

    @Override
    public void visit(int version, int access, String name, String signature,
                      String superName, String[] interfaces) {
        this.visitedClassName = name;
        checkInternalName(superName);
        if (interfaces != null) {
            for (String iface : interfaces) {
                checkInternalName(iface);
            }
        }
        if (signature != null) {
            checkSignature(signature);
        }
        super.visit(version, access, name, signature, superName, interfaces);
    }

    @Override
    public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
        checkDescriptor(descriptor);
        return new EeAnnotationVisitor(super.visitAnnotation(descriptor, visible));
    }

    @Override
    public AnnotationVisitor visitTypeAnnotation(int typeRef, TypePath typePath,
                                                  String descriptor, boolean visible) {
        checkDescriptor(descriptor);
        return new EeAnnotationVisitor(
                super.visitTypeAnnotation(typeRef, typePath, descriptor, visible));
    }

    // -------------------------------------------------------------------------
    // Field visitors
    // -------------------------------------------------------------------------

    @Override
    public FieldVisitor visitField(int access, String name, String descriptor,
                                   String signature, Object value) {
        checkDescriptor(descriptor);
        if (signature != null) {
            checkSignature(signature);
        }
        FieldVisitor fv = super.visitField(access, name, descriptor, signature, value);
        return new FieldVisitor(Opcodes.ASM9, fv) {
            @Override
            public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                checkDescriptor(desc);
                return new EeAnnotationVisitor(super.visitAnnotation(desc, visible));
            }

            @Override
            public AnnotationVisitor visitTypeAnnotation(int typeRef, TypePath typePath,
                                                          String desc, boolean visible) {
                checkDescriptor(desc);
                return new EeAnnotationVisitor(
                        super.visitTypeAnnotation(typeRef, typePath, desc, visible));
            }
        };
    }

    // -------------------------------------------------------------------------
    // Method visitors
    // -------------------------------------------------------------------------

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor,
                                     String signature, String[] exceptions) {
        checkDescriptor(descriptor);
        if (signature != null) {
            checkSignature(signature);
        }
        if (exceptions != null) {
            for (String ex : exceptions) {
                checkInternalName(ex);
            }
        }
        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
        return new MethodVisitor(Opcodes.ASM9, mv) {

            @Override
            public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                checkDescriptor(desc);
                return new EeAnnotationVisitor(super.visitAnnotation(desc, visible));
            }

            @Override
            public AnnotationVisitor visitParameterAnnotation(int parameter,
                                                               String desc, boolean visible) {
                checkDescriptor(desc);
                return new EeAnnotationVisitor(
                        super.visitParameterAnnotation(parameter, desc, visible));
            }

            @Override
            public AnnotationVisitor visitTypeAnnotation(int typeRef, TypePath typePath,
                                                          String desc, boolean visible) {
                checkDescriptor(desc);
                return new EeAnnotationVisitor(
                        super.visitTypeAnnotation(typeRef, typePath, desc, visible));
            }

            @Override
            public AnnotationVisitor visitLocalVariableAnnotation(int typeRef,
                                                                   TypePath typePath,
                                                                   Label[] start, Label[] end,
                                                                   int[] index, String desc,
                                                                   boolean visible) {
                checkDescriptor(desc);
                return new EeAnnotationVisitor(
                        super.visitLocalVariableAnnotation(
                                typeRef, typePath, start, end, index, desc, visible));
            }

            @Override
            public void visitTypeInsn(int opcode, String type) {
                // CHECKCAST, NEW, ANEWARRAY, INSTANCEOF
                checkInternalName(type);
                super.visitTypeInsn(opcode, type);
            }

            @Override
            public void visitFieldInsn(int opcode, String owner, String name2,
                                        String desc) {
                checkInternalName(owner);
                checkDescriptor(desc);
                super.visitFieldInsn(opcode, owner, name2, desc);
            }

            @Override
            public void visitMethodInsn(int opcode, String owner, String name2,
                                         String desc, boolean isInterface) {
                checkInternalName(owner);
                checkDescriptor(desc);
                super.visitMethodInsn(opcode, owner, name2, desc, isInterface);
            }

            @Override
            public void visitInvokeDynamicInsn(String name2, String desc,
                                                Handle bsmHandle, Object... bsmArgs) {
                checkDescriptor(desc);
                checkHandle(bsmHandle);
                for (Object arg : bsmArgs) {
                    if (arg instanceof Type t) {
                        checkType(t);
                    } else if (arg instanceof Handle h) {
                        checkHandle(h);
                    }
                }
                super.visitInvokeDynamicInsn(name2, desc, bsmHandle, bsmArgs);
            }

            @Override
            public void visitLocalVariable(String name2, String desc, String sig,
                                            Label start, Label end, int index) {
                checkDescriptor(desc);
                if (sig != null) {
                    checkSignature(sig);
                }
                super.visitLocalVariable(name2, desc, sig, start, end, index);
            }

            @Override
            public void visitMultiANewArrayInsn(String desc, int numDimensions) {
                checkDescriptor(desc);
                super.visitMultiANewArrayInsn(desc, numDimensions);
            }

            @Override
            public void visitTryCatchBlock(Label start, Label end, Label handler,
                                            String type) {
                if (type != null) {
                    checkInternalName(type);
                }
                super.visitTryCatchBlock(start, end, handler, type);
            }
        };
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    /**
     * Checks an internal class name (slash-form, e.g.
     * {@code javax/servlet/http/HttpServletRequest}).
     */
    private void checkInternalName(String internalName) {
        if (internalName == null) return;
        // Strip array prefix characters ('[')
        String stripped = internalName.replaceAll("^\\[+L?", "").replaceAll(";$", "");
        if (EeNamespaceRegistry.isEeNamespace(stripped)) {
            eeReferences.add(stripped.replace('/', '.'));
        }
    }

    /**
     * Checks a type descriptor (e.g. {@code Ljavax/persistence/Entity;} or
     * {@code (Ljavax/servlet/HttpServletRequest;)V}).
     */
    private void checkDescriptor(String descriptor) {
        if (descriptor == null) return;
        // Extract all Lclassname; tokens from the descriptor
        int i = 0;
        while (i < descriptor.length()) {
            char c = descriptor.charAt(i);
            if (c == 'L') {
                int end = descriptor.indexOf(';', i + 1);
                if (end != -1) {
                    checkInternalName(descriptor.substring(i + 1, end));
                    i = end + 1;
                    continue;
                }
            }
            i++;
        }
    }

    /**
     * Checks a generic signature string (may contain multiple class references).
     * Signatures share the same {@code Lclassname;} encoding as descriptors.
     */
    private void checkSignature(String signature) {
        checkDescriptor(signature);
    }

    private void checkHandle(Handle handle) {
        if (handle == null) return;
        checkInternalName(handle.getOwner());
        checkDescriptor(handle.getDesc());
    }

    private void checkType(Type type) {
        if (type == null) return;
        switch (type.getSort()) {
            case Type.OBJECT -> checkInternalName(type.getInternalName());
            case Type.ARRAY  -> checkInternalName(type.getInternalName());
            case Type.METHOD -> checkDescriptor(type.getDescriptor());
            default -> { /* primitives — nothing to check */ }
        }
    }

    // -------------------------------------------------------------------------
    // Annotation visitor that recursively handles nested annotations
    // -------------------------------------------------------------------------

    private class EeAnnotationVisitor extends AnnotationVisitor {

        EeAnnotationVisitor(AnnotationVisitor delegate) {
            super(Opcodes.ASM9, delegate);
        }

        @Override
        public void visit(String name, Object value) {
            if (value instanceof Type t) {
                checkType(t);
            }
            super.visit(name, value);
        }

        @Override
        public void visitEnum(String name, String descriptor, String value) {
            checkDescriptor(descriptor);
            super.visitEnum(name, descriptor, value);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String name, String descriptor) {
            checkDescriptor(descriptor);
            return new EeAnnotationVisitor(super.visitAnnotation(name, descriptor));
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            return new EeAnnotationVisitor(super.visitArray(name));
        }
    }

    // -------------------------------------------------------------------------
    // Result accessors
    // -------------------------------------------------------------------------

    /** Returns the internal (slash-form) class name of the visited class. */
    public String getVisitedClassName() {
        return visitedClassName;
    }

    /**
     * Returns all EE {@code javax.*} type references found in the class,
     * in dotted notation (e.g. {@code javax.servlet.http.HttpServletRequest}).
     */
    public Set<String> getEeReferences() {
        return eeReferences;
    }

    /** Returns {@code true} if at least one EE reference was found. */
    public boolean hasEeReferences() {
        return !eeReferences.isEmpty();
    }
}
