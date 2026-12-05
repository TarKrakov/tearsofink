package com.tarkrakov.tearsofink.compat.yigd;

/** A flag in YIGD's own saved record. The inventory, experience and status stay in that record. */
public interface ManagedGrave {
    boolean tearsOfInk$isManaged();
    void tearsOfInk$markManaged();
}
