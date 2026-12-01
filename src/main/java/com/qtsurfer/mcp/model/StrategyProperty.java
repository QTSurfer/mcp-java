package com.qtsurfer.mcp.model;

import com.qtsurfer.api.client.model.DeclaredProperty;

/** One best-effort strategy property declaration returned after compilation. */
public record StrategyProperty(
    String name,
    String description,
    String defaultValue,
    Boolean reflected,
    Double min,
    Double max,
    Double step,
    String type,
    Boolean builtIn) {

  /** Create property metadata extracted before the API supplied type and origin. */
  public StrategyProperty(String name, String description, String defaultValue, Boolean reflected,
      Double min, Double max, Double step) {
    this(name, description, defaultValue, reflected, min, max, step, null, null);
  }

  /** Copy one property returned by the strategy API. */
  public static StrategyProperty from(DeclaredProperty property) {
    return new StrategyProperty(property.getName(), property.getDescription(), property.getDefaultValue(),
        property.getReflected(), property.getMin(), property.getMax(), property.getStep(),
        property.getType() == null ? null : property.getType().getValue(), property.getBuiltIn());
  }
}
