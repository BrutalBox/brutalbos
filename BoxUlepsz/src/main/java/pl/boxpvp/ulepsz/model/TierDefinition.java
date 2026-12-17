package pl.boxpvp.ulepsz.model;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;

import java.util.Map;

public record TierDefinition(
        int level,
        String name,
        Material material,
        double cost,
        boolean unbreakable,
        Map<Enchantment, Integer> enchants
) {
}
