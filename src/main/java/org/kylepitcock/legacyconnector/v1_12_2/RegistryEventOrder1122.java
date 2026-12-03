package org.kylepitcock.legacyconnector.v1_12_2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Forge posts the registries after blocks and items in case-insensitive registry-name order. */
final class RegistryEventOrder1122 {
    record Named(String name, Runnable event) {}

    static void dispatch(List<Named> events, Runnable afterAll) {
        var sorted = new ArrayList<>(events);
        sorted.sort(Comparator.comparing(Named::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        for (var event : sorted) event.event().run();
        afterAll.run();
    }
}
