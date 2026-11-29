package net.Kyap.KPItemsRarity.util;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

/** Lire un attribut d'une créature, même si elle ne l'a pas (sa valeur par défaut, alors). */
public final class AttributeValues {
    private AttributeValues() {}

    public static double of(LivingEntity entity, Holder<Attribute> attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        return instance != null ? instance.getValue() : attribute.value().getDefaultValue();
    }
}
