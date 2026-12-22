package com.skyth.gtnhnihilo;

/** Where a self-test reports each result. */
@FunctionalInterface
public interface Check {

    void check(String what, boolean ok, String info);
}
