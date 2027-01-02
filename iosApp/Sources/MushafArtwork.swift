import AlKitab
import CoreGraphics
import Foundation
import ImageIO
import SwiftUI

struct MushafArtwork {
    let atlas: MushafAtlas
    let glyphImages: [Int32: CGImage]

    // Both hosts store the shipped atlas in this relative resource directory.
    static func load() -> MushafArtwork? {
        let directory = Bundle.main.resourceURL?.appendingPathComponent("atlas/uthmani/6x", isDirectory: true)
        guard let directory,
              let meta = try? String(contentsOf: directory.appendingPathComponent("meta.json"), encoding: .utf8),
              let glyphs = try? String(contentsOf: directory.appendingPathComponent("atlas.json"), encoding: .utf8),
              let layout = try? String(contentsOf: directory.appendingPathComponent("layout.json"), encoding: .utf8),
              let atlas = try? MushafAtlas(metadata: meta, glyphData: glyphs, wordLayout: layout) else {
            return nil
        }

        var textures: [Int32: CGImage] = [:]
        for texture in atlas.textures {
            let url = directory.appendingPathComponent(texture.image)
            guard let source = CGImageSourceCreateWithURL(url as CFURL, nil),
                  let image = CGImageSourceCreateImageAtIndex(source, 0, nil),
                  image.width == Int(texture.width), image.height == Int(texture.height),
                  let mask = inkImage(from: image) else { return nil }
            textures[texture.index] = mask
        }

        var glyphImages: [Int32: CGImage] = [:]
        for (key, source) in atlas.glyphSources where source.w > 0 && source.h > 0 {
            let rect = CGRect(x: CGFloat(source.x), y: CGFloat(source.y),
                              width: CGFloat(source.w), height: CGFloat(source.h))
            guard let id = Int32(key), let texture = textures[source.textureIndex],
                  CGRect(x: 0, y: 0, width: texture.width, height: texture.height).contains(rect),
                  let glyph = texture.cropping(to: rect) else { return nil }
            glyphImages[id] = glyph
        }
        return glyphImages.isEmpty ? nil : MushafArtwork(atlas: atlas, glyphImages: glyphImages)
    }

    /// The bundled grayscale PNG encodes coverage in luminance. Make premultiplied white ink.
    private static func inkImage(from source: CGImage) -> CGImage? {
        let width = source.width
        let height = source.height
        let graySpace = CGColorSpaceCreateDeviceGray()
        guard let gray = CGContext(data: nil, width: width, height: height, bitsPerComponent: 8,
                                   bytesPerRow: width, space: graySpace, bitmapInfo: 0),
              let grayBytes = gray.data?.assumingMemoryBound(to: UInt8.self) else { return nil }
        gray.draw(source, in: CGRect(x: 0, y: 0, width: width, height: height))

        var pixels = Data(count: width * height * 2)
        pixels.withUnsafeMutableBytes { bytes in
            let data = bytes.bindMemory(to: UInt8.self)
            for y in 0..<height {
                for x in 0..<width {
                    let coverage = grayBytes[y * gray.bytesPerRow + x]
                    let offset = (y * width + x) * 2
                    data[offset] = coverage
                    data[offset + 1] = coverage
                }
            }
        }
        guard let provider = CGDataProvider(data: pixels as CFData) else { return nil }
        return CGImage(width: width, height: height, bitsPerComponent: 8, bitsPerPixel: 16,
                       bytesPerRow: width * 2, space: graySpace,
                       bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.premultipliedLast.rawValue),
                       provider: provider, decode: nil, shouldInterpolate: true, intent: .defaultIntent)
    }

    func draw(_ glyphs: [PositionedGlyph], in graphics: GraphicsContext, color: Color) {
        var context = graphics
        context.addFilter(.colorMultiply(color))
        for glyph in glyphs {
            guard let image = glyphImages[glyph.id] else { continue }
            let rect = CGRect(x: glyph.x, y: glyph.y, width: glyph.width, height: glyph.height)
            context.draw(Image(decorative: image, scale: 1), in: rect)
        }
    }
}
