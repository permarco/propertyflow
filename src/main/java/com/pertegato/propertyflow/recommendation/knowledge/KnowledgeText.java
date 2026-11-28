package com.pertegato.propertyflow.recommendation.knowledge;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Liest den Text freigegebener PDF-Dokumente und entfernt technische Störungen.
 *
 * <p>Die Bereinigung entspricht dem Retrieval-Spike (ADR-007): Silbentrennungen werden
 * zusammengeführt, wiederkehrende Kopf-, Fuss- und Fussnotenzeilen entfernt, weil sie sonst
 * alle Abschnitte eines Dokuments in dieselbe Richtung ziehen.
 */
public final class KnowledgeText {

    private static final Pattern SOFT_HYPHEN = Pattern.compile("­\\s*");
    // Ergänzungsstriche wie "Informations- und" bleiben erhalten.
    private static final Pattern LINE_BREAK_HYPHEN = Pattern.compile("(\\w) ?-[ \\t]*\\R\\s*(?!(?:und|oder|bis|sowie)\\b)(?=[a-zäöüß])");
    private static final Pattern SPACES = Pattern.compile("[ \\t]+");
    private static final List<Pattern> NOISE_LINES = List.of(
            Pattern.compile("^Mieterinnen- und Mieterverband\\s*$"),
            Pattern.compile("^Seite \\d+\\s*/\\s*\\d+\\s*$"),
            Pattern.compile("^Merkblatt für Mieter\\*innen\\s*$"),
            Pattern.compile("^Obligationenrecht\\s*$"),
            Pattern.compile("^\\d+\\s*/\\s*554\\s*$"),
            Pattern.compile("^220\\s*$"),
            Pattern.compile("^\\d{1,3}\\s+(Fassung gemäss|Eingefügt durch|Aufgehoben durch|Berichtigt|SR \\d|AS \\d|BBl|Die Berichtigung)"),
            Pattern.compile("^Eine Dienstleistung des HEV"),
            Pattern.compile("^\\(Ausgabe \\d{2}\\.\\d{2}\\.\\d{4} ©\\)\\s*$"));

    private KnowledgeText() {
    }

    public static String extract(Path file) {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return clean(stripper.getText(document));
        } catch (IOException exception) {
            throw new IllegalStateException("KNOWLEDGE_DOCUMENT_UNREADABLE", exception);
        }
    }

    static String clean(String raw) {
        String text = SOFT_HYPHEN.matcher(raw).replaceAll("");
        text = LINE_BREAK_HYPHEN.matcher(text).replaceAll("$1");
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String stripped = SPACES.matcher(line).replaceAll(" ").strip();
            if (!stripped.isEmpty() && NOISE_LINES.stream().noneMatch(pattern -> pattern.matcher(stripped).find())) {
                lines.add(stripped);
            }
        }
        return String.join("\n", lines);
    }
}
