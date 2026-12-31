package net.ravik_cms.ravik_backend.projects.setup;

/** One item of the getting-started guide. {@code key} is a stable id the client maps to copy and a route. */
public record SetupStepDto(String key, boolean done, boolean required) {}
