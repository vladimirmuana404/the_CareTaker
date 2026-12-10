public final class GeneratorPuzzle {

    public static final int FUSE_COUNT = 3;
    public static final int ALL_FUSES_MASK = (1 << FUSE_COUNT) - 1;

    private int foundFusesMask;
    private int installedFusesMask;
    private boolean powered;

    public boolean collectFuse(int fuseNumber) {
        int fuseMask = getFuseMask(fuseNumber);
        if ((foundFusesMask & fuseMask) != 0) {
            return false;
        }
        foundFusesMask |= fuseMask;
        return true;
    }

    public int installNextFuse() {
        for (int fuseNumber = 1; fuseNumber <= FUSE_COUNT; fuseNumber++) {
            int fuseMask = getFuseMask(fuseNumber);
            if ((foundFusesMask & fuseMask) != 0
                    && (installedFusesMask & fuseMask) == 0) {
                installedFusesMask |= fuseMask;
                return fuseNumber;
            }
        }
        return 0;
    }

    public boolean installFuse(int fuseNumber) {
        int fuseMask = getFuseMask(fuseNumber);
        if ((foundFusesMask & fuseMask) == 0
                || (installedFusesMask & fuseMask) != 0) {
            return false;
        }
        installedFusesMask |= fuseMask;
        return true;
    }

    public boolean activate() {
        if (powered || installedFusesMask != ALL_FUSES_MASK) {
            return false;
        }
        powered = true;
        return true;
    }

    public boolean isPowered() {
        return powered;
    }

    public int getFoundFusesMask() {
        return foundFusesMask;
    }

    public int getInstalledFusesMask() {
        return installedFusesMask;
    }

    public void restoreState(int foundMask, int installedMask, boolean powered) {
        if ((foundMask & ~ALL_FUSES_MASK) != 0
                || (installedMask & ~ALL_FUSES_MASK) != 0
                || (installedMask & ~foundMask) != 0
                || (powered && installedMask != ALL_FUSES_MASK)) {
            throw new IllegalArgumentException("Saved generator state is inconsistent.");
        }
        foundFusesMask = foundMask;
        installedFusesMask = installedMask;
        this.powered = powered;
    }

    private int getFuseMask(int fuseNumber) {
        if (fuseNumber < 1 || fuseNumber > FUSE_COUNT) {
            throw new IllegalArgumentException("Unknown fuse number: " + fuseNumber);
        }
        return 1 << (fuseNumber - 1);
    }
}
