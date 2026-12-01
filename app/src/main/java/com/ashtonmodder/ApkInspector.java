package com.ashtonmodder;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;

import java.io.File;
import java.io.IOException;

final class ApkInspector {
    private static final long MAX_APK_BYTES = 2_000_000_000L;

    private ApkInspector() {
    }

    static String inspect(Context context, Uri uri) {
        File temporary = null;
        try {
            File directory = new File(context.getCacheDir(), "apk-inspection");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("Could not create temporary inspection storage.");
            }
            temporary = File.createTempFile("inspect-", ".apk", directory);
            FileFingerprint.Result digest = FileFingerprint.copyAndDigest(
                    context, uri, temporary, MAX_APK_BYTES
            );
            PackageInfo info = context.getPackageManager().getPackageArchiveInfo(
                    temporary.getAbsolutePath(),
                    PackageManager.GET_PERMISSIONS
            );
            if (info == null || info.applicationInfo == null) {
                throw new IOException("Android could not read package metadata from this APK.");
            }
            info.applicationInfo.sourceDir = temporary.getAbsolutePath();
            info.applicationInfo.publicSourceDir = temporary.getAbsolutePath();
            CharSequence label = context.getPackageManager().getApplicationLabel(info.applicationInfo);
            String appName = label == null ? "Unknown app" : label.toString();
            int permissionCount = info.requestedPermissions == null
                    ? 0 : info.requestedPermissions.length;
            String version = info.versionName == null || info.versionName.length() == 0
                    ? "Not specified" : info.versionName;
            return "App name: " + appName
                    + "\nPackage ID: " + info.packageName
                    + "\nVersion: " + version
                    + "\nVersion code: " + info.versionCode
                    + "\nTarget API: " + info.applicationInfo.targetSdkVersion
                    + "\nRequested permissions: " + permissionCount
                    + "\nFile size: " + FileFingerprint.readableSize(digest.bytes)
                    + "\nSHA-256: " + digest.sha256;
        } catch (Exception exception) {
            return "Inspection failed: "
                    + (exception.getMessage() == null ? "Could not read that APK." : exception.getMessage());
        } finally {
            if (temporary != null) {
                temporary.delete();
            }
        }
    }
}
