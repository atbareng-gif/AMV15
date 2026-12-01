package com.ashtonmodder;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class SafeReferenceZip {
    private static final String ASSET_FOLDER = "reference-package/";
    private static final String[] CONTENT_FILES = {
            "README.txt",
            "package-manifest.json",
            "backup-checklist.txt"
    };

    private SafeReferenceZip() {
    }

    static File create(Context context, File destination) throws IOException {
        AssetManager assets = context.getAssets();
        List<String> addedEntries = new ArrayList<String>();
        ZipOutputStream output = null;

        try {
            output = new ZipOutputStream(new FileOutputStream(destination));
            for (String fileName : CONTENT_FILES) {
                InputStream input = null;
                try {
                    input = assets.open(ASSET_FOLDER + fileName);
                    output.putNextEntry(new ZipEntry(fileName));
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        output.write(buffer, 0, count);
                    }
                    output.closeEntry();
                    addedEntries.add(fileName);
                } finally {
                    if (input != null) {
                        input.close();
                    }
                }
            }
        } catch (IOException exception) {
            destination.delete();
            throw exception;
        } finally {
            if (output != null) {
                output.close();
            }
        }

        if (addedEntries.size() != CONTENT_FILES.length) {
            destination.delete();
            throw new IOException("The reference archive is incomplete.");
        }
        return destination;
    }
}
