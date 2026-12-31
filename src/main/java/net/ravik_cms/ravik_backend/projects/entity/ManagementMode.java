package net.ravik_cms.ravik_backend.projects.entity;

/**
 * How a project is run day to day. It shapes onboarding, the dashboard and guidance;
 * every feature stays available in both modes.
 */
public enum ManagementMode {
    /** Records, staff, attendance, materials, expenses and payments without a detailed schedule. */
    BASIC,
    /** Milestones, phases, dependencies and a generated schedule tracked against actual progress. */
    ADVANCED
}
