import SwiftUI
import BrewCore

extension ValidationSeverity {
    var tint: Color {
        switch self {
        case .info: return .secondary
        case .warning: return Palette.caution
        case .error: return Palette.critical
        }
    }

    var systemImage: String {
        switch self {
        case .info: return "info.circle"
        case .warning: return "exclamationmark.triangle"
        case .error: return "xmark.octagon"
        }
    }
}

/// Un constat d'analyse : titre, explication, correction possible. Jamais un simple « invalide ».
struct ValidationIssueRow: View {
    let issue: ValidationIssue

    var body: some View {
        HStack(alignment: .top, spacing: Spacing.m) {
            Image(systemName: issue.severity.systemImage)
                .foregroundStyle(issue.severity.tint)
                .frame(width: 24)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: Spacing.xs) {
                Text(issue.message).font(.subheadline.weight(.semibold))
                if let detail = issue.detail {
                    Text(detail).font(.footnote).foregroundStyle(.secondary)
                }
                if let suggestion = issue.suggestion {
                    Text(suggestion).font(.footnote).foregroundStyle(Palette.accent)
                }
            }
        }
        .padding(.vertical, Spacing.xs)
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(issue.severity.label) : \(issue.message)")
    }
}
