import AlKitab
import Foundation
import zlib

struct InstalledResource: Codable {
    let id: String
    let title: String
    let author: String
    let languageName: String
    let languageTag: String?
    let hasTranslation: Bool?
    let revision: String
    let generation: String
    let files: [String]
}

struct OfflineTranslation {
    let id: String
    let title: String
    let languageTag: String
    let book: ReadingTranslationBook
}

struct OfflineTafsir {
    let title: String
    let languageTag: String
    let content: ReadingTafsir
}

actor ResourceStore {
    static let shared = ResourceStore()

    private let root = URL.applicationSupportDirectory.appendingPathComponent("ReadingResources", isDirectory: true)
    private let manager = FileManager.default
    private var activeDownloads: Set<String> = []
    private var translations: [String: (generation: String, edition: OfflineTranslation)] = [:]
    private var wordByWord: (generation: String, book: WordByWordPayload)?

    func catalog(kind: ResourceKind) async throws -> [ContentResource] {
        let cache = root.appendingPathComponent("\(kind.key)-catalog.json")
        do {
            guard let url = URL(string: ContentSource.shared.catalogUrl(kind: kind)) else {
                throw StoreError.invalidResource
            }
            let (data, response) = try await URLSession.shared.data(for: request(url))
            try validate(response: response, length: data.count)
            let catalog = try decodeCatalog(kind: kind, data: data)
            try Task.checkCancellation()
            try? manager.createDirectory(at: root, withIntermediateDirectories: true)
            try? data.write(to: cache, options: .atomic)
            return catalog
        } catch {
            try Task.checkCancellation()
            guard let data = try? Data(contentsOf: cache) else { throw error }
            return try decodeCatalog(kind: kind, data: data)
        }
    }

    func installed(kind: ResourceKind) -> [InstalledResource] {
        let directory = root.appendingPathComponent(kind.key, isDirectory: true)
        let packages = (try? manager.contentsOfDirectory(
            at: directory, includingPropertiesForKeys: nil, options: [.skipsHiddenFiles]
        )) ?? []
        return packages.compactMap(readReceipt).sorted { $0.id < $1.id }
    }

    func install(_ resource: ContentResource, report: @Sendable (Int) -> Void) async throws {
        let plan = ResourceInstallPlan(resource: resource)
        let parts = plan.parts
        guard !parts.isEmpty else { throw StoreError.invalidResource }
        guard activeDownloads.insert(resource.key).inserted else { throw StoreError.alreadyDownloading }
        defer { activeDownloads.remove(resource.key) }

        let directory = root.appendingPathComponent(resource.kind.key, isDirectory: true)
            .appendingPathComponent(resource.id, isDirectory: true)
        if readReceipt(directory)?.revision == resource.revision { return }

        let generation = UUID().uuidString
        let contents = directory.appendingPathComponent(generation, isDirectory: true)
        try manager.createDirectory(at: contents, withIntermediateDirectories: true)
        var published = false
        defer {
            if !published {
                plan.cancel()
                try? manager.removeItem(at: contents)
            }
        }

        var files: [String] = []
        for part in parts {
            try Task.checkCancellation()
            let file = try await download(part)
            defer { try? manager.removeItem(at: file) }
            let bytes = try Data(contentsOf: file, options: .mappedIfSafe)
            let compressed = bytes.starts(with: [0x1f, 0x8b])
            let decoded = try compressed ? unzipGzip(bytes) : bytes
            guard let text = String(data: decoded, encoding: .utf8) else { throw StoreError.invalidResource }
            try plan.validateNext(part: part, document: text)
            try Task.checkCancellation()
            let name = compressed ? "\(part.name).gz" : part.name
            try manager.moveItem(at: file, to: contents.appendingPathComponent(name))
            files.append(name)
            report(Int(plan.validatedParts) * 100 / parts.count)
        }

        guard plan.canPublish else { throw StoreError.invalidResource }
        let current = InstalledResource(
            id: resource.id, title: resource.title, author: resource.author, languageName: resource.languageName,
            languageTag: resource.languageTag, hasTranslation: resource.hasTranslation,
            revision: resource.revision, generation: generation, files: files
        )
        try Task.checkCancellation()
        let previous = readReceipt(directory)
        try JSONEncoder().encode(current).write(to: receiptURL(directory), options: .atomic)
        published = true
        if let previous, previous.generation != generation {
            try? manager.removeItem(at: directory.appendingPathComponent(previous.generation))
        }
    }

    func preferredInstallation(kind: ResourceKind, languageTag: String) async throws -> String? {
        let installed = installed(kind: kind).map { receipt in
            ContentResource(
                kind: kind, id: receipt.id, languageTag: language(of: receipt, kind: kind),
                languageName: receipt.languageName, title: receipt.title, author: receipt.author,
                revision: receipt.revision, location: "", hasTranslation: receipt.hasTranslation ?? true
            )
        }
        if let current = ReadingResourceSelection.shared.forLanguage(
            resources: installed, kind: kind, languageTag: languageTag
        ) {
            return current.id
        }

        let entries = try await catalog(kind: kind)
        guard let match = ReadingResourceSelection.shared.forLanguage(
            resources: entries, kind: kind, languageTag: languageTag
        ) else { return nil }
        try await install(match) { _ in }
        return match.id
    }

    func translationEditions(ids: [String]) -> [OfflineTranslation] {
        let activeIDs = Set(ids)
        translations = translations.filter { activeIDs.contains($0.key) }
        return ids.compactMap { id in
            guard let (directory, receipt) = installedPackage(kind: .translation, id: id) else { return nil }
            if let existing = translations[id], existing.generation == receipt.generation {
                return existing.edition
            }
            guard let document = try? self.document(in: directory, receipt: receipt, name: "content.json"),
                  let book = try? ReadingResources.shared.translation(document: document) else { return nil }
            let edition = OfflineTranslation(
                id: id, title: receipt.title, languageTag: language(of: receipt, kind: .translation), book: book
            )
            translations[id] = (receipt.generation, edition)
            return edition
        }
    }

    func wordByWordEdition(id: String?) -> WordByWordPayload? {
        guard let id, let kind = ResourceCatalog.shared.kinds.first(where: { $0.key == "wbw" }),
              let (directory, receipt) = installedPackage(kind: kind, id: id) else {
            wordByWord = nil
            return nil
        }
        if let current = wordByWord, current.generation == receipt.generation { return current.book }
        guard let document = try? self.document(in: directory, receipt: receipt, name: "content.json"),
              let book = try? ReadingResources.shared.wordByWord(document: document) else { return nil }
        wordByWord = (receipt.generation, book)
        return book
    }

    func tafsir(id: String, reference: VerseReference) throws -> OfflineTafsir? {
        guard let (directory, receipt) = installedPackage(kind: .tafsir, id: id) else { return nil }
        let range = ContentSource.shared.tafsirBatch(chapter: reference.chapterNo)
        let document = try self.document(in: directory, receipt: receipt, name: "\(range.id).json")
        guard let block = try ReadingResources.shared.tafsir(document: document, id: id, reference: reference) else {
            return nil
        }
        return OfflineTafsir(title: receipt.title, languageTag: language(of: receipt, kind: .tafsir), content: block)
    }

    private func installedPackage(kind: ResourceKind, id: String) -> (URL, InstalledResource)? {
        guard ContentSource.shared.safeId(id: id) else { return nil }
        let directory = root.appendingPathComponent(kind.key, isDirectory: true)
            .appendingPathComponent(id, isDirectory: true)
        return readReceipt(directory).map { (directory, $0) }
    }

    private func language(of receipt: InstalledResource, kind: ResourceKind) -> String {
        receipt.languageTag ?? ReadingResourceSelection.shared.legacyLanguageTag(kind: kind, id: receipt.id)
    }

    private func document(in directory: URL, receipt: InstalledResource, name: String) throws -> String {
        guard let storedName = receipt.files.first(where: { $0 == name || $0 == "\(name).gz" }) else {
            throw StoreError.invalidResource
        }
        let file = directory.appendingPathComponent(receipt.generation, isDirectory: true)
            .appendingPathComponent(storedName)
        let bytes = try Data(contentsOf: file, options: .mappedIfSafe)
        let data = try storedName.hasSuffix(".gz") ? unzipGzip(bytes) : bytes
        guard let text = String(data: data, encoding: .utf8) else { throw StoreError.invalidResource }
        return text
    }

    private func decodeCatalog(kind: ResourceKind, data: Data) throws -> [ContentResource] {
        guard let text = String(data: data, encoding: .utf8) else { throw StoreError.invalidResource }
        let catalog = try ResourceCatalog.shared.parse(kind: kind, document: text)
        guard !catalog.isEmpty else { throw StoreError.invalidResource }
        return catalog
    }

    private func receiptURL(_ directory: URL) -> URL {
        directory.appendingPathComponent("installed.json")
    }

    private func readReceipt(_ directory: URL) -> InstalledResource? {
        guard let data = try? Data(contentsOf: receiptURL(directory)),
              let receipt = try? JSONDecoder().decode(InstalledResource.self, from: data),
              UUID(uuidString: receipt.generation) != nil, !receipt.files.isEmpty else { return nil }
        let contents = directory.appendingPathComponent(receipt.generation, isDirectory: true)
        guard receipt.files.allSatisfy({ file in
            ContentSource.shared.safeId(id: file) &&
                manager.fileExists(atPath: contents.appendingPathComponent(file).path)
        }) else { return nil }
        return receipt
    }

    private func request(_ url: URL) -> URLRequest {
        var request = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData)
        request.setValue("identity", forHTTPHeaderField: "Accept-Encoding")
        return request
    }

    private func download(_ part: ResourcePart) async throws -> URL {
        guard let url = URL(string: part.url) else { throw StoreError.invalidResource }
        let (file, response) = try await URLSession.shared.download(for: request(url))
        do {
            let size = try file.resourceValues(forKeys: [.fileSizeKey]).fileSize ?? 0
            try validate(response: response, length: size)
            try Task.checkCancellation()
            return file
        } catch {
            try? manager.removeItem(at: file)
            throw error
        }
    }

    private func validate(response: URLResponse, length: Int) throws {
        guard let http = response as? HTTPURLResponse, http.statusCode == 200, length > 0 else {
            throw StoreError.invalidResponse
        }
        let expected = response.expectedContentLength
        guard expected < 0 || expected == Int64(length) else { throw StoreError.invalidResponse }
    }

    private func unzipGzip(_ data: Data) throws -> Data {
        guard data.count <= Int(UInt32.max) else { throw StoreError.invalidResource }
        var stream = z_stream()
        guard inflateInit2_(&stream, 31, zlibVersion(), Int32(MemoryLayout<z_stream>.size)) == Z_OK else {
            throw StoreError.invalidResource
        }
        defer { inflateEnd(&stream) }
        return try data.withUnsafeBytes { buffer in
            stream.next_in = UnsafeMutablePointer(mutating: buffer.bindMemory(to: Bytef.self).baseAddress)
            stream.avail_in = UInt32(data.count)
            var output = Data()
            var chunk = [UInt8](repeating: 0, count: 32 * 1024)
            let capacity = chunk.count
            while true {
                try Task.checkCancellation()
                let before = stream.avail_in
                let status = chunk.withUnsafeMutableBufferPointer { pointer in
                    stream.next_out = pointer.baseAddress
                    stream.avail_out = UInt32(capacity)
                    return inflate(&stream, Z_NO_FLUSH)
                }
                let count = capacity - Int(stream.avail_out)
                guard output.count + count <= 128 * 1024 * 1024 else { throw StoreError.invalidResource }
                output.append(contentsOf: chunk.prefix(count))
                if status == Z_STREAM_END {
                    guard stream.avail_in == 0 else { throw StoreError.invalidResource }
                    return output
                }
                guard status == Z_OK, count > 0 || stream.avail_in < before else {
                    throw StoreError.invalidResource
                }
            }
        }
    }

    private enum StoreError: Error {
        case invalidResource
        case invalidResponse
        case alreadyDownloading
    }
}
