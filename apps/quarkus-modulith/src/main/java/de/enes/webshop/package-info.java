/**
 * Modular monolith variant of the webshop on Quarkus. Each direct sub-package is a module, as in the
 * Spring variant; {@code events} is the infrastructure that Spring Modulith provides there
 * (Event Publication Registry). The module rules are checked by {@code ModuleBoundariesTest}.
 */
package de.enes.webshop;
