import AVFoundation
import AppKit
import Foundation

@main
struct InspectRecording {
    static func main() async throws {
        let args = CommandLine.arguments
        let asset = AVURLAsset(url: URL(fileURLWithPath: args[1]))
        let generator = AVAssetImageGenerator(asset: asset)
        generator.appliesPreferredTrackTransform = true
        generator.requestedTimeToleranceAfter = CMTime(value: 1, timescale: 30)
        generator.requestedTimeToleranceBefore = CMTime(value: 1, timescale: 30)
        for argument in args.dropFirst(3) {
            guard let time = Double(argument) else { continue }
            let result = try await generator.image(at: CMTime(seconds: time, preferredTimescale: 600))
            let bitmap = NSBitmapImageRep(cgImage: result.image)
            let directory = URL(fileURLWithPath: args[2], isDirectory: true)
            try bitmap.representation(using: .png, properties: [:])?
                .write(to: directory.appendingPathComponent("frame-\(argument).png"))
            print("\(argument) -> \(result.actualTime.seconds)")
        }
    }
}
