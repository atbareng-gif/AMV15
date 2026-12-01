package com.ashtonmodder;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class LibraryRepository {
    private static final String PREFS_NAME = "ashtonmodder";
    private static final String LIBRARY_KEY = "library";
    private static final long MAX_ARCHIVE_BYTES = 2_000_000_000L;

    private final Context context;
    private final SharedPreferences preferences;

    LibraryRepository(Context context) {
        this.context = context.getApplicationContext();
        this.preferences = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    List<Record> list() throws IOException {
        List<Record> records = new ArrayList<Record>();
        String json = preferences.getString(LIBRARY_KEY, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int index = 0; index < array.length(); index++) {
                JSONObject item = array.getJSONObject(index);
                records.add(new Record(
                        item.getString("id"),
                        item.getString("category"),
                        item.getString("originalName"),
                        item.getString("storedName"),
                        item.getLong("bytes"),
                        item.getString("sha256")
                ));
            }
        } catch (JSONException exception) {
            throw new IOException("Saved catalog data is unreadable; no files were deleted.", exception);
        }
        return records;
    }

    boolean save(List<Record> records) {
        JSONArray array = new JSONArray();
        try {
            for (Record record : records) {
                JSONObject item = new JSONObject();
                item.put("id", record.id);
                item.put("category", record.category);
                item.put("originalName", record.originalName);
                item.put("storedName", record.storedName);
                item.put("bytes", record.bytes);
                item.put("sha256", record.sha256);
                array.put(item);
            }
        } catch (JSONException exception) {
            return false;
        }
        return preferences.edit().putString(LIBRARY_KEY, array.toString()).commit();
    }

    Record importZip(Uri uri, String category) throws IOException {
        String name = FileFingerprint.getDisplayName(context, uri);
        if (!name.toLowerCase(Locale.US).endsWith(".zip")) {
            throw new IOException("Choose a file with a .zip extension.");
        }
        File folder = catalogFolder();
        if (!folder.exists() && !folder.mkdirs()) {
            throw new IOException("Could not create private catalog storage.");
        }

        String unique = System.currentTimeMillis() + "-" + System.nanoTime();
        File copied = new File(folder, unique + "-" + FileFingerprint.safeFileName(name));
        try {
            FileFingerprint.Result digest = FileFingerprint.copyAndDigest(
                    context, uri, copied, MAX_ARCHIVE_BYTES
            );
            if (!FileFingerprint.isZipFile(copied)) {
                throw new IOException("The selected file is not a ZIP archive.");
            }
            return new Record(
                    String.valueOf(System.nanoTime()),
                    category,
                    name,
                    copied.getName(),
                    digest.bytes,
                    digest.sha256
            );
        } catch (IOException exception) {
            copied.delete();
            throw exception;
        }
    }

    boolean deleteCopy(Record record) throws IOException {
        File folder = catalogFolder().getCanonicalFile();
        File stored = new File(folder, record.storedName).getCanonicalFile();
        if (!folder.equals(stored.getParentFile())) {
            throw new IOException("The catalog file path is invalid.");
        }
        return !stored.exists() || stored.delete();
    }

    void discardCopy(Record record) {
        try {
            deleteCopy(record);
        } catch (IOException ignored) {
        }
    }

    private File catalogFolder() {
        return new File(context.getFilesDir(), "catalog");
    }

    static final class Record {
        final String id;
        final String category;
        final String originalName;
        final String storedName;
        final long bytes;
        final String sha256;

        Record(String id, String category, String originalName, String storedName, long bytes, String sha256) {
            this.id = id;
            this.category = category;
            this.originalName = originalName;
            this.storedName = storedName;
            this.bytes = bytes;
            this.sha256 = sha256;
        }
    }
}
