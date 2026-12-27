package nimmerland.serverboost;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Lets Mixin apply only the mixins of the fixes that {@link FixList} allows. */
public final class BoostPlugin implements IMixinConfigPlugin {
    private final Set<String> mixins = new HashSet<>();

    @Override
    public void onLoad(String mixinPackage) {
        for (var fix : FixList.running().values()) {
            for (var mixin : fix.mixins()) mixins.add(mixinPackage + "." + mixin);
        }
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return mixins.contains(mixin);
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) { }

    @Override
    public void acceptTargets(Set<String> targets, Set<String> otherTargets) { }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }
}
