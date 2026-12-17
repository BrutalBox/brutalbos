package pl.boxpvp.ulepsz.model;

import java.util.List;

public record UpgradeCategory(
        String id,
        String label,
        String group,
        int guiSlot,
        List<TierDefinition> tiers
) {
    public TierDefinition getTier(int level) {
        if (tiers.isEmpty()) {
            return null;
        }
        int index = Math.max(0, Math.min(tiers.size() - 1, level - 1));
        return tiers.get(index);
    }

    public TierDefinition getNextTier(int currentLevel) {
        if (currentLevel >= tiers.size()) {
            return null;
        }
        return tiers.get(currentLevel);
    }
}
