package nimmerland.clientboost;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import nimmerland.clientboost.fancymenu.MenuPoses;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Lets Mixin apply only the mixins of the fixes that {@link FixList} allows. */
public final class BoostPlugin implements IMixinConfigPlugin {
    private final Set<String> mixins = new HashSet<>();

    @Override
    public void onLoad(String mixinPackage) {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        FixList.running().forEach((name, fix) -> {
            for (var mixin : fix.mixins()) mixins.add(mixinPackage + "." + mixin);
            if (name.equals("event-log")) EventLogFilter.install();
        });
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return mixins.contains(mixin);
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".fancymenu.PoseStackMixin")) MenuPoses.limitToMenus(node);
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { }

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
