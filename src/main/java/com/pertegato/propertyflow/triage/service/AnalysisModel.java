package com.pertegato.propertyflow.triage.service;

/**
 * Kapselt den Modellanbieter für die Gesprächsauswertung. Die Antwort ist der rohe Modelltext; Schema- und
 * Fachprüfung übernimmt {@link ConversationAnalyzer}.
 */
@FunctionalInterface
public interface AnalysisModel {
    String analyze(String text);
}
