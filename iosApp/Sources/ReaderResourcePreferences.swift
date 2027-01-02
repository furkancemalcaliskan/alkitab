import AlKitab
import Foundation
import SwiftUI

@MainActor
final class ReaderResourcePreferences: ObservableObject {
    @Published private(set) var choices: [String: [String]] = [:]
    @Published private(set) var revision = 0
    private let storageKey = "reader.ios.selected_resources"

    init() {
        if let data = UserDefaults.standard.data(forKey: storageKey),
           let saved = try? JSONDecoder().decode([String: [String]].self, from: data) {
            choices = saved
        }
    }

    func contains(kind: ResourceKind, id: String) -> Bool {
        choices[kind.key]?.contains(id) == true
    }

    func set(kind: ResourceKind, id: String, selected: Bool) {
        var updated = choices
        var ids = updated[kind.key] ?? []
        if selected {
            if kind == .translation {
                if !ids.contains(id) { ids.append(id) }
            } else {
                ids = [id]
            }
        } else {
            ids.removeAll { $0 == id }
        }
        updated[kind.key] = ids
        save(updated)
    }

    func markInstalled() { revision += 1 }

    func applyAutomatic(translation: String, tafsir: String, wbw: String?) {
        var updated = choices
        updated["translation"] = [translation]
        updated["tafsir"] = [tafsir]
        if let wbw { updated["wbw"] = [wbw] }
        save(updated)
    }

    private func save(_ updated: [String: [String]]) {
        guard updated != choices, let data = try? JSONEncoder().encode(updated) else { return }
        UserDefaults.standard.set(data, forKey: storageKey)
        choices = updated
        revision += 1
    }
}
