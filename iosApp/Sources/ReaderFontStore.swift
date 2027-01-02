import CoreText
import Foundation
import SwiftUI
import UIKit
import UniformTypeIdentifiers

struct ReaderFont: Equatable {
    let postScriptName: String
    let displayName: String

    init?(url: URL) {
        guard let descriptors = CTFontManagerCreateFontDescriptorsFromURL(url as CFURL) as? [CTFontDescriptor],
              descriptors.count == 1, let descriptor = descriptors.first,
              let name = CTFontDescriptorCopyAttribute(descriptor, kCTFontNameAttribute) as? String else {
            return nil
        }
        postScriptName = name
        displayName = CTFontDescriptorCopyAttribute(descriptor, kCTFontDisplayNameAttribute) as? String ?? name
    }

    func swiftUIFont(size: CGFloat) -> Font {
        .custom(postScriptName, fixedSize: size)
    }
}

@MainActor
final class ReaderFontStore: ObservableObject {
    @Published private(set) var installedFont: ReaderFont?
    @Published var importFailed = false

    private static let installedFileKey = "reader.ios.installed_font"

    private static let storageDirectory = URL.applicationSupportDirectory
        .appendingPathComponent("ReaderFonts", isDirectory: true)

    static let bundled: ReaderFont? = {
        guard let url = Bundle.main.url(forResource: "uthmanic_hafs", withExtension: "ttf"),
              let font = ReaderFont(url: url) else { return nil }
        CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
        return UIFont(name: font.postScriptName, size: 14) != nil ? font : nil
    }()

    init() {
        guard let name = UserDefaults.standard.string(forKey: Self.installedFileKey),
              name == URL(fileURLWithPath: name).lastPathComponent else { return }
        let file = Self.storageDirectory.appendingPathComponent(name)
        if let font = ReaderFont(url: file) {
            CTFontManagerRegisterFontsForURL(file as CFURL, .process, nil)
            if UIFont(name: font.postScriptName, size: 14) != nil { installedFont = font }
        }
    }

    func install(from url: URL) -> Bool {
        let accessed = url.startAccessingSecurityScopedResource()
        defer { if accessed { url.stopAccessingSecurityScopedResource() } }

        let fileExtension = url.pathExtension.lowercased()
        guard ["ttf", "otf"].contains(fileExtension), let font = ReaderFont(url: url) else {
            importFailed = true
            return false
        }

        let files = FileManager.default
        let previous = UserDefaults.standard.string(forKey: Self.installedFileKey)
        let name = UUID().uuidString + "." + fileExtension
        let target = Self.storageDirectory.appendingPathComponent(name)

        do {
            try files.createDirectory(at: Self.storageDirectory, withIntermediateDirectories: true)
            try files.copyItem(at: url, to: target)
            guard CTFontManagerRegisterFontsForURL(target as CFURL, .process, nil) else {
                try? files.removeItem(at: target)
                importFailed = true
                return false
            }

            UserDefaults.standard.set(name, forKey: Self.installedFileKey)
            installedFont = font
            if let previous, previous == URL(fileURLWithPath: previous).lastPathComponent {
                let old = Self.storageDirectory.appendingPathComponent(previous)
                CTFontManagerUnregisterFontsForURL(old as CFURL, .process, nil)
                try? files.removeItem(at: old)
            }
            return true
        } catch {
            try? files.removeItem(at: target)
            importFailed = true
            return false
        }
    }
}
