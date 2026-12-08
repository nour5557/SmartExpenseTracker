package com.example.smartexpensetracker.controller;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import com.example.smartexpensetracker.R;

/**
 * CONTROLLER: shows the external PDF document "user_guide.pdf" (stored in app/src/main/assets).
 * Steps: copy the PDF from assets to the cache folder -> open it with PdfRenderer ->
 * draw one page at a time into a Bitmap -> show it in an ImageView.
 * No external PDF reader app is needed.
 */
public class UserGuideActivity extends BaseActivity {
    private static final String PDF_NAME = "user_guide.pdf";

    private ImageView ivPage;
    private TextView tvPageLabel;
    private Button btnPrev, btnNext;

    private ParcelFileDescriptor fileDescriptor;
    private PdfRenderer renderer;
    private PdfRenderer.Page currentPage;
    private int pageIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkLoggedIn()) return;
        setContentView(R.layout.activity_user_guide);
        applyInsets();

        ivPage = findViewById(R.id.iv_page);
        tvPageLabel = findViewById(R.id.tv_page_label);
        btnPrev = findViewById(R.id.btn_prev_page);
        btnNext = findViewById(R.id.btn_next_page);

        try {
            openRenderer();
        } catch (IOException e) {
            showToast(R.string.error_guide);
            finish();
            return;
        }

        btnPrev.setOnClickListener(v -> showPage(pageIndex - 1));
        btnNext.setOnClickListener(v -> showPage(pageIndex + 1));
        showPage(0);
    }

    private void openRenderer() throws IOException {
        File file = new File(getCacheDir(), PDF_NAME);
        try (InputStream in = getAssets().open(PDF_NAME);
             FileOutputStream out = new FileOutputStream(file)) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        }
        fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        renderer = new PdfRenderer(fileDescriptor);
    }

    private void showPage(int index) {
        if (renderer == null || index < 0 || index >= renderer.getPageCount()) return;
        if (currentPage != null) currentPage.close();         // only one page can be open at a time

        currentPage = renderer.openPage(index);
        pageIndex = index;

        int width = getResources().getDisplayMetrics().widthPixels;
        int height = width * currentPage.getHeight() / currentPage.getWidth();
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);                        // PDF pages are transparent by default
        currentPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        ivPage.setImageBitmap(bitmap);

        tvPageLabel.setText(getString(R.string.page_label, index + 1, renderer.getPageCount()));
        btnPrev.setEnabled(index > 0);
        btnNext.setEnabled(index < renderer.getPageCount() - 1);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (currentPage != null) currentPage.close();
            if (renderer != null) renderer.close();
            if (fileDescriptor != null) fileDescriptor.close();
        } catch (Exception ignored) { }
    }
}
