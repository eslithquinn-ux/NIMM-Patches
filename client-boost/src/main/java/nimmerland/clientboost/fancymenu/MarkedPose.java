package nimmerland.clientboost.fancymenu;

/** Added to PoseStack. A pose that belongs to a menu or to the HUD carries a mark, all others do not. */
public interface MarkedPose {
    void nimmerland$markAsMenu();

    /** Asked by the code that MenuPoses puts in front of FancyMenu's methods. */
    boolean nimmerland$isInMenu();
}
