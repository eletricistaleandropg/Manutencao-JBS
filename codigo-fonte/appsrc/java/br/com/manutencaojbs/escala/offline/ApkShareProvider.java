package br.com.manutencaojbs.escala.offline;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Exposes only the installed, single signed APK, read-only, via a temporary URI grant. */
public final class ApkShareProvider extends ContentProvider {
    public static final String APK_FILENAME = "Escala JBS.apk";
    public static final String APK_MIME = "application/vnd.android.package-archive";
    public static final Uri APK_URI = new Uri.Builder().scheme("content").authority("br.com.manutencaojbs.escala.offline.apkshare").appendPath(APK_FILENAME).build();

    @Override public boolean onCreate() { return true; }

    private File installedApk(Uri uri) {
        if (!APK_URI.equals(uri)) throw new IllegalArgumentException("URI inválida");
        return new File(getContext().getApplicationInfo().sourceDir);
    }

    @Override public String getType(Uri uri) {
        return APK_URI.equals(uri) ? APK_MIME : null;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
            String[] selectionArgs, String sortOrder) {
        File apk = installedApk(uri);
        String[] columns = projection == null
                ? new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE} : projection;
        Object[] values = new Object[columns.length];
        for (int i=0;i<columns.length;i++) {
            if(OpenableColumns.DISPLAY_NAME.equals(columns[i])) values[i]=APK_FILENAME;
            else if(OpenableColumns.SIZE.equals(columns[i])) values[i]=apk.length();
        }
        MatrixCursor cursor=new MatrixCursor(columns,1);
        cursor.addRow(values);
        return cursor;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode) || !APK_URI.equals(uri)) throw new FileNotFoundException("Somente leitura");
        return ParcelFileDescriptor.open(installedApk(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri,ContentValues values,String selection,String[] selectionArgs) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri,String selection,String[] selectionArgs) { throw new UnsupportedOperationException(); }
}
