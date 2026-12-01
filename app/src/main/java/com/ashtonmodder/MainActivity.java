package com.ashtonmodder;

import android.app.ActionBar;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int REQUEST_LIBRARY_ZIP = 41;
    private static final int REQUEST_APK = 42;

    private LibraryRepository libraryRepository;
    private String activePage = "home";
    private String apkStatus = "Select an APK to read its package details. The file is not installed.";
    private String libraryStatus = "";
    private String lastExportPath = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        libraryRepository = new LibraryRepository(this);
        configureTabs();
        renderPage(activePage);
    }

    private void configureTabs() {
        final ActionBar actionBar = getActionBar();
        if (actionBar == null) {
            return;
        }
        actionBar.setTitle("AshtonModder");
        actionBar.setNavigationMode(ActionBar.NAVIGATION_MODE_TABS);

        final String[] labels = {"Home", "Library", "APK", "Safety"};
        final String[] pages = {"home", "library", "apk", "safety"};
        ActionBar.TabListener listener = new ActionBar.TabListener() {
            @Override
            public void onTabSelected(ActionBar.Tab tab, android.app.FragmentTransaction transaction) {
                activePage = (String) tab.getTag();
                renderPage(activePage);
            }

            @Override
            public void onTabUnselected(ActionBar.Tab tab, android.app.FragmentTransaction transaction) {
            }

            @Override
            public void onTabReselected(ActionBar.Tab tab, android.app.FragmentTransaction transaction) {
                activePage = (String) tab.getTag();
                renderPage(activePage);
            }
        };

        for (int index = 0; index < labels.length; index++) {
            ActionBar.Tab tab = actionBar.newTab()
                    .setText(labels[index])
                    .setTag(pages[index])
                    .setTabListener(listener);
            actionBar.addTab(tab, index == 0);
        }
    }

    private void renderPage(String pageName) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(14), dp(14), dp(22));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        setContentView(scroll);

        if ("library".equals(pageName)) {
            renderLibrary(body);
        } else if ("apk".equals(pageName)) {
            renderApk(body);
        } else if ("safety".equals(pageName)) {
            renderSafety(body);
        } else {
            renderHome(body);
        }
    }

    private void renderHome(LinearLayout body) {
        addHeading(body, "Device check");
        addText(body, "Informational only. AshtonModder does not root, unlock, enter recovery, "
                + "run ADB, install files, or change device partitions.", 14, false, MUTED);

        DeviceCompatibility report = DeviceCompatibility.fromDevice();
        addCard(body, "Reported model: " + report.model,
                report.modelStatus() + "\n\n"
                        + (report.modelMatches ? "Model check: MATCH" : "Model check: NOT A MATCH"),
                report.modelMatches ? ACCENT : WARNING);
        addCard(body, "Android " + report.androidVersion + "  |  API " + report.apiLevel,
                report.androidStatus() + "\n\n"
                        + (report.androidVersionMatches ? "Version check: IN RANGE" : "Version check: OUT OF RANGE"),
                report.androidVersionMatches ? ACCENT : WARNING);

        addHeading(body, "What this app can do");
        addCard(body, "Local package catalog",
                "Keep user-selected ROM/mod ZIP files in this app's private storage. "
                        + "The app records a SHA-256 digest; it never extracts or runs ZIP contents.",
                ACCENT);
        addCard(body, "APK information",
                "Read the app name, package ID, version, target API, permissions count, and file digest. "
                        + "AshtonModder never installs the APK.",
                ACCENT);
        addCard(body, "Recovery safety",
                "Samsung stock recovery accepts packages signed by a key it trusts. "
                        + "The generated reference ZIP is documentation only and is not flashable.",
                WARNING);
        addButton(body, "Open backup and recovery guidance", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectPage("safety");
            }
        });
    }

    private void renderLibrary(LinearLayout body) {
        addHeading(body, "ROM and mod catalog");
        addText(body, "This is a private file catalog, not an installer. Imported ZIPs are copied "
                + "into this app's storage, fingerprinted, and never opened or executed.", 14, false, MUTED);
        addButton(body, "Add ZIP to catalog", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                chooseLibraryFile();
            }
        });

        if (libraryStatus.length() > 0) {
            addCard(body, "Status", libraryStatus, ACCENT);
        }

        List<LibraryRepository.Record> records;
        try {
            records = libraryRepository.list();
        } catch (IOException exception) {
            addCard(body, "Catalog problem", exception.getMessage(), WARNING);
            return;
        }
        if (records.isEmpty()) {
            addCard(body, "No files cataloged",
                    "Add a ZIP from storage to keep a private reference and SHA-256 digest. "
                            + "Nothing is sent to the device or shared online.",
                    MUTED);
            return;
        }

        addHeading(body, "Saved files (" + records.size() + ")");
        for (final LibraryRepository.Record record : records) {
            LinearLayout card = newCard();
            addText(card, record.category + "  |  " + record.originalName, 16, true, TEXT);
            addText(card, FileFingerprint.readableSize(record.bytes)
                    + "  |  SHA-256\n" + record.sha256, 12, false, MUTED);
            addButton(card, "Remove from catalog", new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmRemove(record);
                }
            });
            body.addView(card, matchWrap());
            addSpacer(body, 8);
        }
    }

    private void renderApk(LinearLayout body) {
        addHeading(body, "APK details");
        addText(body, "Inspect a selected APK without installing it. Files are read locally and "
                + "the temporary inspection copy is removed afterward.", 14, false, MUTED);
        addButton(body, "Select APK", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                chooseApk();
            }
        });
        addCard(body, "Inspection result", apkStatus, ACCENT);
        addCard(body, "Safety note",
                "Package metadata is not proof that an APK is safe. Only use apps from sources "
                        + "you trust, and do not install an APK based only on this report.",
                WARNING);
    }

    private void renderSafety(LinearLayout body) {
        addHeading(body, "Backup and recovery");
        addCard(body, "Back up before any device maintenance",
                "1. Copy photos, videos, downloads, and other personal files to a trusted destination.\n\n"
                        + "2. Sync contacts and calendar data, then confirm the sync completed.\n\n"
                        + "3. Use each app's own export or backup feature for notes and app data.\n\n"
                        + "4. Keep account recovery information private and accessible.\n\n"
                        + "5. Open files from the backup destination to check that the copies work.\n\n"
                        + "6. Verify the model printed on the device is exactly SCH-S738C.",
                ACCENT);
        addCard(body, "Stock recovery limitation",
                "Samsung stock recovery checks package signatures. AshtonModder cannot sign with "
                        + "Samsung's trusted key and will not bypass recovery security. Use only "
                        + "official software signed by a key the device trusts.",
                WARNING);
        addCard(body, "Safe recovery guidance",
                "Use the official, model-specific Samsung or carrier instructions. Back up first, "
                        + "verify the model and package source, and stop if a prompt or verification "
                        + "message does not match the official instructions. If signature verification "
                        + "fails, cancel; do not try another signer or an unsigned package.",
                MUTED);
        addCard(body, "Reference ZIP",
                "The export below contains only a manifest and backup guidance. It has no firmware, "
                        + "installer scripts, partition operations, or device commands. Stock recovery "
                        + "will not install it.",
                WARNING);
        addButton(body, "Export safe reference ZIP", new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                confirmExport();
            }
        });
        if (lastExportPath.length() > 0) {
            addCard(body, "Last export",
                    lastExportPath + "\n\nThis is a documentation archive, not an installer.",
                    ACCENT);
        }
    }

    private void selectPage(String page) {
        ActionBar actionBar = getActionBar();
        String[] pages = {"home", "library", "apk", "safety"};
        if (actionBar != null) {
            for (int index = 0; index < pages.length; index++) {
                if (pages[index].equals(page)) {
                    actionBar.setSelectedNavigationItem(index);
                    return;
                }
            }
        }
        activePage = page;
        renderPage(page);
    }

    private void chooseLibraryFile() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(intent, "Choose a ZIP file"), REQUEST_LIBRARY_ZIP);
        } catch (Exception exception) {
            toast("No file picker is available.");
        }
    }

    private void chooseApk() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/vnd.android.package-archive");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(intent, "Choose an APK"), REQUEST_APK);
        } catch (Exception exception) {
            toast("No file picker is available.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQUEST_LIBRARY_ZIP) {
            chooseCategory(uri);
        } else if (requestCode == REQUEST_APK) {
            inspectApk(uri);
        }
    }

    private void chooseCategory(final Uri uri) {
        final String[] choices = {"ROM", "Mod"};
        new AlertDialog.Builder(this)
                .setTitle("Catalog as")
                .setItems(choices, (dialog, which) -> importZip(uri, choices[which]))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void importZip(final Uri uri, final String category) {
        libraryStatus = "Copying and checking the ZIP. No contents will be opened.";
        renderPage("library");
        new AsyncTask<Void, Void, ImportResult>() {

            @Override
            protected ImportResult doInBackground(Void... ignored) {
                try {
                    return new ImportResult(libraryRepository.importZip(uri, category), null);
                } catch (Exception exception) {
                    String message = exception.getMessage() == null
                            ? "Could not read that file." : exception.getMessage();
                    return new ImportResult(null, message);
                }
            }

            @Override
            protected void onPostExecute(ImportResult result) {
                if (result.record == null) {
                    libraryStatus = "Import failed: " + result.error;
                } else {
                    try {
                        List<LibraryRepository.Record> records = libraryRepository.list();
                        records.add(0, result.record);
                        if (libraryRepository.save(records)) {
                            libraryStatus = "Added " + result.record.originalName
                                    + ". This copy remains in app-private storage.";
                        } else {
                            libraryRepository.discardCopy(result.record);
                            libraryStatus = "Import failed: the catalog could not save this entry.";
                        }
                    } catch (IOException exception) {
                        libraryRepository.discardCopy(result.record);
                        libraryStatus = "Import failed: " + exception.getMessage();
                    }
                }
                if ("library".equals(activePage)) {
                    renderPage("library");
                }
            }
        }.execute();
    }

    private void inspectApk(final Uri uri) {
        apkStatus = "Reading the APK. No installation will be started.";
        renderPage("apk");
        new AsyncTask<Void, Void, String>() {
            @Override
            protected String doInBackground(Void... ignored) {
                return ApkInspector.inspect(MainActivity.this, uri);
            }

            @Override
            protected void onPostExecute(String result) {
                apkStatus = result;
                if ("apk".equals(activePage)) {
                    renderPage("apk");
                }
            }
        }.execute();
    }

    private void confirmRemove(final LibraryRepository.Record record) {
        new AlertDialog.Builder(this)
                .setTitle("Remove catalog copy?")
                .setMessage("This deletes the app-private copy of " + record.originalName
                        + ". It does not change the device or the original file.")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Remove", (dialog, which) -> removeRecord(record))
                .show();
    }

    private void removeRecord(LibraryRepository.Record record) {
        try {
            if (!libraryRepository.deleteCopy(record)) {
                libraryStatus = "Could not delete the app-private copy. The catalog entry was kept.";
                renderPage("library");
                return;
            }
            List<LibraryRepository.Record> records = libraryRepository.list();
            List<LibraryRepository.Record> remaining = new ArrayList<LibraryRepository.Record>();
            for (LibraryRepository.Record item : records) {
                if (!item.id.equals(record.id)) {
                    remaining.add(item);
                }
            }
            libraryStatus = libraryRepository.save(remaining)
                    ? "Removed " + record.originalName + " from the catalog."
                    : "The file was removed, but the catalog could not be updated.";
        } catch (IOException exception) {
            libraryStatus = "Could not update the catalog: " + exception.getMessage();
        }
        renderPage("library");
    }

    private void confirmExport() {
        new AlertDialog.Builder(this)
                .setTitle("Create safe reference ZIP?")
                .setMessage("This exports backup guidance and a manifest only. It is not flashable, "
                        + "cannot be installed by stock recovery, and makes no device changes.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Export", (dialog, which) -> exportReferenceZip())
                .show();
    }

    private void exportReferenceZip() {
        File folder = getExternalFilesDir("exports");
        if (folder == null) {
            folder = new File(getFilesDir(), "exports");
        }
        if (!folder.exists() && !folder.mkdirs()) {
            toast("Could not create the export folder.");
            return;
        }
        String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File destination = new File(folder, "AshtonModder-Safe-Reference-" + timestamp + ".zip");
        try {
            SafeReferenceZip.create(this, destination);
            lastExportPath = destination.getAbsolutePath();
            renderPage("safety");
            toast("Safe reference ZIP saved. It is documentation only.");
        } catch (IOException exception) {
            destination.delete();
            toast("Could not create the reference ZIP.");
        }
    }

    private void addHeading(LinearLayout parent, String title) {
        UiSupport.addHeading(this, parent, title);
    }

    private void addCard(LinearLayout parent, String title, String message, int accentColor) {
        UiSupport.addCard(this, parent, title, message, accentColor);
    }

    private LinearLayout newCard() {
        return UiSupport.newCard(this);
    }

    private void addText(LinearLayout parent, String value, int size, boolean bold, int color) {
        UiSupport.addText(this, parent, value, size, bold, color);
    }

    private void addButton(LinearLayout parent, String label, View.OnClickListener listener) {
        UiSupport.addButton(this, parent, label, listener);
    }

    private void addSpacer(LinearLayout parent, int heightDp) {
        UiSupport.addSpacer(this, parent, heightDp);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return UiSupport.matchWrap();
    }

    private int dp(float value) {
        return UiSupport.dp(this, value);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private static final int TEXT = UiSupport.TEXT;
    private static final int MUTED = UiSupport.MUTED;
    private static final int ACCENT = UiSupport.ACCENT;
    private static final int WARNING = UiSupport.WARNING;

    private static final class ImportResult {
        final LibraryRepository.Record record;
        final String error;

        ImportResult(LibraryRepository.Record record, String error) {
            this.record = record;
            this.error = error;
        }
    }
}
