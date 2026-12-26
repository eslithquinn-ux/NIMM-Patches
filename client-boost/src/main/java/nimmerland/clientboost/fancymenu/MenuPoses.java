package nimmerland.clientboost.fancymenu;

import java.util.ArrayList;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * FancyMenu 3.9.14 adds five methods to PoseStack that note the scale, translation and rotation after every step. It
 * reads the notes only while it draws menus and the HUD, but the world is drawn with the same class, so every entity
 * and block entity pays for them in every frame. This puts "if this pose does not belong to a menu, return" in front
 * of the five methods. The mixin for PoseStack adds the mark, and the mixin for GuiGraphics sets it.
 *
 * <p>The notes belong to a thread and not to a pose: they always describe the last step of any pose. From now on that
 * is the last step in a menu, also for somebody who asks while the world is drawn.
 *
 * <p>This edits the finished class, because a normal mixin cannot aim at these five methods: Mixin puts a generated
 * part in front of their names, and it skips methods of other mixins when a name is only a pattern. The library
 * MixinSquared can find them, but this mod does without it. The calls of the five methods are out of reach too:
 * Mixin looks up the places for all mixins of a class before it inserts the first call.
 */
public final class MenuPoses {
    // The same name as in FixList, which is not visible from here.
    private static final Logger LOG = LoggerFactory.getLogger("Nimmerland Client Boost");

    private static final String CALLBACK = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

    /** The end of the name, then the parameters and the result. Mixin puts a prefix in front of these names. */
    private static final Map<String, String> NOTES = Map.of(
            "after_pushPose_FancyMenu", "(" + CALLBACK,
            "after_popPose_FancyMenu", "(" + CALLBACK,
            "after_scale_FancyMenu", "(FFF" + CALLBACK,
            "after_mulPose_FancyMenu", "(Lorg/joml/Quaternionf;" + CALLBACK,
            "after_translate_FancyMenu", "(FFF" + CALLBACK);

    /**
     * Changes all five methods or nothing. An exception from here would stop the start of the game, and without the
     * change FancyMenu only does more work than it has to, so everything that is not as expected ends in a warning.
     */
    public static void limitToMenus(ClassNode pose) {
        try {
            var question = find(pose, "nimmerland$isInMenu", "()Z");
            var methods = new ArrayList<MethodNode>();
            for (var note : NOTES.entrySet()) methods.add(find(pose, note.getKey(), note.getValue()));
            for (var method : methods) method.instructions.insert(returnUnless(pose, question));
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("menu-poses does nothing, because FancyMenu's part of PoseStack is not as expected", e);
        }
    }

    private static MethodNode find(ClassNode pose, String nameEnd, String descriptor) {
        var found = pose.methods.stream().filter(method -> method.name.endsWith(nameEnd)).toList();
        if (found.size() != 1) throw new IllegalStateException(found.size() + " methods for " + nameEnd);
        var method = found.get(0);
        if (!method.desc.equals(descriptor) || (method.access & Opcodes.ACC_STATIC) != 0) {
            throw new IllegalStateException(method.name + method.desc + " has another form");
        }
        return method;
    }

    private static InsnList returnUnless(ClassNode pose, MethodNode question) {
        var goOn = new LabelNode();
        var code = new InsnList();
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        // Not the field itself: Mixin gives an added field another name when the class already has one like it.
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, pose.name, question.name, question.desc, false));
        code.add(new JumpInsnNode(Opcodes.IFNE, goOn));
        code.add(new InsnNode(Opcodes.RETURN));
        code.add(goOn);
        // Java wants to be told at every jump target what the variables hold. Here it is the same as at the start.
        code.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        return code;
    }

    private MenuPoses() { }
}
