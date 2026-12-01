package com.ashtonmodder;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

final class FileFingerprint {
    private FileFingerprint() {
    }

    static Result copyAndDigest(Context context, Uri source, File destination, long maxBytes)
            throws IOException {
        InputStream input = null;
        OutputStream output = null;
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IOException("SHA-256 is not available.", exception);
        }

        long total = 0;
        try {
            input = context.getContentResolver().openInputStream(source);
            if (input == null) {
                throw new IOException("The file provider returned no data.");
            }
            output = new FileOutputStream(destination);
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                total += count;
                if (total > maxBytes) {
                    throw new IOException("The file is too large to inspect safely.");
                }
                digest.update(buffer, 0, count);
                output.write(buffer, 0, count);
            }
            output.flush();
        } catch (IOException exception) {
            destination.delete();
            throw exception;
        } finally {
            if (input != null) {
                input.close();
            }
            if (output != null) {
                output.close();
            }
        }
        return new Result(total, toHex(digest.digest()));
    }

    static String getDisplayName(Context context, Uri uri) {
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String name = cursor.getString(index);
                    if (name != null && name.length() > 0) {
                        return name;
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        String segment = uri.getLastPathSegment();
        return segment == null || segment.length() == 0 ? "selected-file.zip" : segment;
    }

    static String safeFileName(String name) {
        String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.length() > 100) {
            safe = safe.substring(safe.length() - 100);
        }
        return safe.length() == 0 ? "package.zip" : safe;
    }

    static boolean isZipFile(File file) throws IOException {
        FileInputStream input = null;
        try {
            input = new FileInputStream(file);
            int first = input.read();
            int second = input.read();
            int third = input.read();
            int fourth = input.read();
            return first == 0x50 && second == 0x4b
                    && ((third == 0x03 && fourth == 0x04)
                    || (third == 0x05 && fourth == 0x06)
                    || (third == 0x07 && fourth == 0x08));
        } finally {
            if (input != null) {
                input.close();
            }
        }
    }

    static String readableSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        if (bytes < 1024L * 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private static String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            result.append(String.format(Locale.US, "%02x", value & 0xff));
        }
        return result.toString();
    }

    static final class Result {
        final long bytes;
        final String sha256;

        Result(long bytes, String sha256) {
            this.bytes = bytes;
            this.sha256 = sha256;
        }
    }
}
