import AVFoundation
import SwiftUI
import UIKit

struct LiveCameraPreview: UIViewRepresentable {
    let handle: ImportCameraHandle

    func makeUIView(context: Context) -> ImportCameraView {
        let view = ImportCameraView()
        handle.attach(view)
        view.start()
        return view
    }

    func updateUIView(_ uiView: ImportCameraView, context: Context) {
        handle.attach(uiView)
    }

    static func dismantleUIView(_ uiView: ImportCameraView, coordinator: ()) {
        uiView.stop()
    }
}

@MainActor
final class ImportCameraHandle {
    private weak var view: ImportCameraView?

    func attach(_ view: ImportCameraView) {
        self.view = view
    }

    func capture(_ done: @escaping (Data) -> Void) {
        guard let view else {
            DispatchQueue.main.async { done(Data()) }
            return
        }
        view.capture(done)
    }
}

final class ImportCameraView: UIView {
    nonisolated(unsafe) private let session = AVCaptureSession()
    nonisolated(unsafe) private let photoOutput = AVCapturePhotoOutput()
    private var configured = false
    private var sink: ImportPhotoSink?

    override class var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }

    private var previewLayer: AVCaptureVideoPreviewLayer {
        layer as! AVCaptureVideoPreviewLayer
    }

    func start() {
        if configured {
            let session = session
            DispatchQueue.global(qos: .userInitiated).async {
                if !session.isRunning { session.startRunning() }
            }
            return
        }
        session.beginConfiguration()
        session.sessionPreset = .photo
        guard
            let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back)
                ?? AVCaptureDevice.default(for: .video),
            let input = try? AVCaptureDeviceInput(device: device),
            session.canAddInput(input),
            session.canAddOutput(photoOutput)
        else {
            session.commitConfiguration()
            return
        }
        session.addInput(input)
        session.addOutput(photoOutput)
        session.commitConfiguration()
        previewLayer.session = session
        previewLayer.videoGravity = .resizeAspectFill
        if let connection = previewLayer.connection, connection.isVideoRotationAngleSupported(90) {
            connection.videoRotationAngle = 90
        }
        configured = true
        let running = session
        DispatchQueue.global(qos: .userInitiated).async {
            if !running.isRunning { running.startRunning() }
        }
    }

    func stop() {
        let session = session
        DispatchQueue.global(qos: .userInitiated).async {
            if session.isRunning { session.stopRunning() }
        }
    }

    func capture(_ done: @escaping (Data) -> Void) {
        let settings = AVCapturePhotoSettings()
        if let connection = photoOutput.connection(with: .video), connection.isVideoRotationAngleSupported(90) {
            connection.videoRotationAngle = 90
        }
        let sink = ImportPhotoSink { data in
            // Hop back so the Swift 6 MainActor capture handler is not entered on the photo queue.
            DispatchQueue.main.async { done(data) }
        }
        self.sink = sink
        photoOutput.capturePhoto(with: settings, delegate: sink)
    }
}

private final class ImportPhotoSink: NSObject, AVCapturePhotoCaptureDelegate {
    private let done: (Data) -> Void

    init(done: @escaping (Data) -> Void) {
        self.done = done
    }

    func photoOutput(
        _ output: AVCapturePhotoOutput,
        didFinishProcessingPhoto photo: AVCapturePhoto,
        error: Error?
    ) {
        let data = photo.fileDataRepresentation() ?? Data()
        done(data)
    }
}
