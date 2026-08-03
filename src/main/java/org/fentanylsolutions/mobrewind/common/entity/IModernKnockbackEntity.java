package org.fentanylsolutions.mobrewind.common.entity;

/** Internal bridge for modern deterministic knockback semantics. */
public interface IModernKnockbackEntity {

    /** Applies the extra horizontal impulse used by sprinting and Knockback-enchanted player attacks. */
    void mobrewind$applyBonusKnockback(double x, double z);
}
