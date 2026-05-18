import React, { useState, useCallback } from "react";
import Cropper from "react-easy-crop";
import { getCroppedImg, CroppedAreaPixels } from "../../services/cropUtils";

interface Props {
  onDone: (file: File, previewUrl: string) => void;
  onCancel: () => void;
}

const ProfilePictureCropper: React.FC<Props> = ({ onDone, onCancel }) => {
  const [imageSrc, setImageSrc] = useState<string | null>(null);
  const [crop, setCrop] = useState({ x: 0, y: 0 });
  const [zoom, setZoom] = useState(1);
  const [croppedAreaPixels, setCroppedAreaPixels] = useState<CroppedAreaPixels | null>(null);
  const [processing, setProcessing] = useState(false);

  const onFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => setImageSrc(reader.result as string);
    reader.readAsDataURL(file);
  };

  const onCropComplete = useCallback((_: unknown, pixels: CroppedAreaPixels) => {
    setCroppedAreaPixels(pixels);
  }, []);

  const handleConfirm = async () => {
    if (!imageSrc || !croppedAreaPixels) return;
    try {
      setProcessing(true);
      const file = await getCroppedImg(imageSrc, croppedAreaPixels);
      const previewUrl = URL.createObjectURL(file);
      onDone(file, previewUrl);
    } catch (e) {
      console.error(e);
    } finally {
      setProcessing(false);
    }
  };

  return (
    <div className="cropper-overlay">
      <div className="cropper-modal">

        {!imageSrc ? (
          // ── STEP 1: Pick file ──
          <div className="cropper-upload-step">
            <div className="cropper-upload-icon">📷</div>
            <p className="cropper-upload-hint">Choose a photo from your device</p>
            <label className="btn-primary cropper-file-label">
              Browse Files
              <input
                type="file"
                accept="image/*"
                onChange={onFileChange}
                style={{ display: "none" }}
              />
            </label>
            <button className="btn-secondary" onClick={onCancel} style={{ marginTop: "0.75rem", width: "100%" }}>
              Cancel
            </button>
          </div>
        ) : (
          // ── STEP 2: Crop ──
          <>
            <div className="cropper-header">
              <h3 style={{ margin: 0 }}>Adjust your photo</h3>
              <p className="cropper-subtext">Pinch or scroll to zoom · Drag to reposition</p>
            </div>

            <div className="cropper-area">
              <Cropper
                image={imageSrc}
                crop={crop}
                zoom={zoom}
                aspect={1}
                cropShape="round"
                showGrid={false}
                onCropChange={setCrop}
                onZoomChange={setZoom}
                onCropComplete={onCropComplete}
              />
            </div>

            <div className="cropper-zoom-row">
              <span className="cropper-zoom-label">Zoom</span>
              <input
                type="range"
                min={1}
                max={3}
                step={0.01}
                value={zoom}
                onChange={(e) => setZoom(Number(e.target.value))}
                className="cropper-zoom-slider"
              />
            </div>

            <div className="cropper-actions">
              <button
                className="btn-secondary"
                onClick={() => setImageSrc(null)}
                disabled={processing}
                style={{ flex: 1 }}
              >
                ← Back
              </button>
              <button
                className="btn-primary"
                onClick={handleConfirm}
                disabled={processing}
                style={{ flex: 1 }}
              >
                {processing ? "Processing..." : "Use Photo"}
              </button>
            </div>
          </>
        )}

      </div>
    </div>
  );
};

export default ProfilePictureCropper;