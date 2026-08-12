package com.enfos.takehome.reporting.dto;

/**
 * How a {@link ReportStat} should read to the user.
 *
 * <p>Deliberately semantic rather than literal: the backend says a figure is <em>good</em> or
 * <em>needs attention</em>, and the frontend decides what that looks like. Sending a colour here
 * would put presentation decisions in Java and stop the client from theming them.
 *
 * <p>The same four tones drive the status badges in the table views, so a report's landing-page
 * figures and its rows stay visually consistent without either side hard-coding a mapping.
 */
public enum StatTone {

    /** A healthy or desirable figure — active users, running projects. */
    GOOD,

    /** Worth noticing, not yet a problem — people on leave, paused work. */
    WARNING,

    /** Informational, carrying no judgement — counts, locations, pipeline. */
    INFO,

    /** Deliberately recessive — historical or inert figures. */
    NEUTRAL
}
