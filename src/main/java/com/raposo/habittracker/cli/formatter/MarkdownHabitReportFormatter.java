package com.raposo.habittracker.cli.formatter;

import java.util.List;
import java.util.Locale;

import com.raposo.habittracker.application.report.HabitReport;
import com.raposo.habittracker.application.report.HabitSummaryRow;
import com.raposo.habittracker.application.report.Trend;

public class MarkdownHabitReportFormatter implements HabitReportFormatter {

    @Override
    public String format(HabitReport report) {
        StringBuilder output = new StringBuilder();

        output.append("## Context\n\n");
        output.append("- Score scale: ")
                .append(report.context().scoreScale())
                .append("\n");

        output.append("- Current range: ")
                .append(report.currentRange().startDate())
                .append(" to ")
                .append(report.currentRange().endDate())
                .append("\n");

        output.append("- Previous range: ")
                .append(report.previousRange().startDate())
                .append(" to ")
                .append(report.previousRange().endDate())
                .append("\n");

        output.append("- Week starts on Monday and ends on Sunday\n");
        output.append("- Entries contain only recorded habit entries\n");
        output.append("- Missing entry means no recorded score, not an explicit 0\n");
        output.append("- score 0 is a recorded entry\n");
        output.append("- period_score = sum(recorded entry scores) / evaluable days in range\n");
        output.append("- Days before tracking started are ignored\n");
        output.append("- Missing days after tracking started contribute 0 to period_score\n");
        output.append("- trend is N/A when previous range has no evaluable baseline\n\n");

        output.append("## Entries\n\n");
        output.append(formatEntriesTable(report));

        output.append("\n## Summary\n\n");
        output.append(formatSummaryTable(report));

        if (!report.scoringGuides().isEmpty()) {
            output.append("\n## Scoring guides\n");
            for (var guide : report.scoringGuides()) {
                output.append("\n").append(guide.habitName()).append("\n")
                        .append(guide.scoringGuide()).append("\n");
            }
        }
        return output.toString();
    }

    private String formatDelta(double delta) {
        if (delta > 0) {
            return "+" + formatScore(delta);
        }

        return formatScore(delta);
    }

    private String formatTrend(Trend trend) {
        return switch (trend) {
            case IMPROVED -> "↑ improved";
            case WORSENED -> "↓ worsened";
            case STABLE -> "→ stable";
            case NO_BASELINE -> "∅ no baseline";
        };
    }

    private String formatScore(double value) {
        return String.format(Locale.ENGLISH, "%.2f", value);
    }

    private String formatPreviousPeriodScore(HabitSummaryRow row) {
        if (row.trend() == Trend.NO_BASELINE) {
            return "N/A";
        }

        return formatScore(row.previousPeriodScore());
    }

    private String formatDelta(HabitSummaryRow row) {
        if (row.trend() == Trend.NO_BASELINE) {
            return "N/A";
        }

        return formatDelta(row.delta());
    }

    private String formatEntriesTable(HabitReport report) {
        List<List<String>> rows = report.entries().stream()
                .map(row -> List.of(
                        row.date().toString(),
                        row.weekday(),
                        row.weekStart().toString(),
                        row.habitName(),
                        formatScore(row.score()),
                        row.note()))
                .toList();

        return MarkdownTable.render(
                List.of("date", "weekday", "week_start", "habit", "score", "note"),
                rows);
    }

    private String formatSummaryTable(HabitReport report) {
        List<List<String>> rows = report.summary().stream()
                .map(row -> List.of(
                        row.habitName(),
                        formatPreviousPeriodScore(row),
                        formatScore(row.currentPeriodScore()),
                        formatDelta(row),
                        formatTrend(row.trend()),
                        String.valueOf(row.previousRecordedDays()),
                        String.valueOf(row.previousMissingDays()),
                        String.valueOf(row.currentRecordedDays()),
                        String.valueOf(row.currentMissingDays())))
                .toList();

        return MarkdownTable.render(
                List.of(
                        "habit",
                        "previous_score",
                        "current_score",
                        "delta",
                        "trend",
                        "prev_recorded",
                        "prev_missing",
                        "curr_recorded",
                        "curr_missing"),
                rows);
    }
}
