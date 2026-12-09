package service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class PhotoUploadService {

    public static final long MAX_SIZE_BYTES = 1024 * 1024;   // 1 MB

    public String storePhoto(File source, String destName)
            throws IllegalArgumentException {

        if (source == null || !source.exists()) {
            throw new IllegalArgumentException("No photo file selected.");
        }

        // --- Size validation: 1 MB limit ---
        if (source.length() > MAX_SIZE_BYTES) {
            throw new IllegalArgumentException(
                    "Photo is too large (" + (source.length() / 1024)
                            + " KB). Maximum size is 1 MB.");
        }
        if (source.length() == 0) {
            throw new IllegalArgumentException("Photo file is empty.");
        }

        // --- Type validation by extension (PNG, JPEG, WebP) ---
        String name = source.getName().toLowerCase();
        String extension = "";
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            extension = name.substring(dot + 1);
        }
        if (!extension.equals("png") && !extension.equals("jpg")
                && !extension.equals("jpeg") && !extension.equals("webp")) {
            throw new IllegalArgumentException(
                    "Unsupported photo type ." + extension
                            + ". Allowed: PNG, JPEG or WebP.");
        }

        // --- Type validation by file signature (magic bytes) ---
        String signatureError = checkSignature(source);
        if (signatureError != null) {
            throw new IllegalArgumentException(
                    "File content does not match a PNG, JPEG or WebP image.");
        }

        // --- Copy into data/photos/ ---
        File dir = new File("data/photos");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String safeName = destName == null ? "photo" : destName.replace("[^A-Za-z0-9_-]", "");
        File dest = new File(dir, safeName + "." + extension);

        try (FileInputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Could not save the photo: " + e.getMessage());
        }

        return dest.getPath().replace("\\", "/");
    }

    private String checkSignature(File source) {
        try (FileInputStream in = new FileInputStream(source)) {
            byte[] head = new byte[12];
            int read = in.read(head);
            if (read < 12) {
                return "too short";
            }

            // PNG: 89 50 4E 47
            if ((head[0] & 0xFF) == 0x89 && head[1] == 0x50
                    && head[2] == 0x4E && head[3] == 0x47) {
                return null;
            }
            // JPEG: FF D8 FF
            if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8
                    && (head[2] & 0xFF) == 0xFF) {
                return null;
            }
            // WebP: "RIFF" .... "WEBP"
            if (head[0] == 0x52 && head[1] == 0x49 && head[2] == 0x46
                    && head[3] == 0x46 && head[8] == 0x57 && head[9] == 0x45
                    && head[10] == 0x42 && head[11] == 0x50) {
                return null;
            }
            return "unknown signature";
        } catch (IOException e) {
            return "unreadable";
        }
    }

    public boolean deletePhoto(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }

        if (!path.startsWith("data/photos/")) {
            return false;
        }
        File file = new File(path);
        return file.exists() && file.delete();
    }
}
