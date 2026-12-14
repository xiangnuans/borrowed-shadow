import AVFoundation
import CoreGraphics
import Foundation

@main
struct ExportRecording {
    static func main() async throws {
        let arguments = CommandLine.arguments
        guard arguments.count == 5 || arguments.count == 9, let clip = Double(arguments[4]) else {
            throw CocoaError(.fileReadInvalidFileName)
        }
        let source = AVURLAsset(url: URL(fileURLWithPath: arguments[1]))
        let cues = AVURLAsset(url: URL(fileURLWithPath: arguments[2]))
        let output = URL(fileURLWithPath: arguments[3])
        let composition = AVMutableComposition()
        guard
            let video = try await source.loadTracks(withMediaType: .video).first,
            let audio = try await cues.loadTracks(withMediaType: .audio).first,
            let videoTrack = composition.addMutableTrack(withMediaType: .video, preferredTrackID: kCMPersistentTrackID_Invalid),
            let audioTrack = composition.addMutableTrack(withMediaType: .audio, preferredTrackID: kCMPersistentTrackID_Invalid)
        else { throw CocoaError(.fileReadCorruptFile) }
        let limit = CMTime(seconds: clip, preferredTimescale: 600)
        let duration = CMTimeMinimum(limit, CMTimeMinimum(try await source.load(.duration), try await cues.load(.duration)))
        let range = CMTimeRange(start: .zero, duration: duration)
        try videoTrack.insertTimeRange(range, of: video, at: .zero)
        try audioTrack.insertTimeRange(range, of: audio, at: .zero)
        guard let export = AVAssetExportSession(asset: composition, presetName: AVAssetExportPresetHighestQuality)
        else { throw CocoaError(.fileWriteUnknown) }
        if arguments.count == 9 {
            let crop = arguments[5...8].compactMap(Double.init)
            guard crop.count == 4 else { throw CocoaError(.fileReadInvalidFileName) }
            let edit = AVMutableVideoComposition()
            edit.renderSize = CGSize(width: crop[2], height: crop[3])
            edit.frameDuration = CMTime(value: 1, timescale: 30)
            let instruction = AVMutableVideoCompositionInstruction()
            instruction.timeRange = range
            let layer = AVMutableVideoCompositionLayerInstruction(assetTrack: videoTrack)
            layer.setTransform(CGAffineTransform(translationX: -crop[0], y: -crop[1]), at: .zero)
            instruction.layerInstructions = [layer]
            edit.instructions = [instruction]
            export.videoComposition = edit
        }
        export.shouldOptimizeForNetworkUse = true
        try await export.export(to: output, as: .mp4)

        let result = AVURLAsset(url: output)
        let resultDuration = try await result.load(.duration).seconds
        guard let resultVideo = try await result.loadTracks(withMediaType: .video).first,
              !(try await result.loadTracks(withMediaType: .audio)).isEmpty
        else { throw CocoaError(.fileReadCorruptFile) }
        let size = try await resultVideo.load(.naturalSize)
        print(String(format: "%.2f s • %.0fx%.0f • video and audio verified", resultDuration, size.width, size.height))
    }
}
