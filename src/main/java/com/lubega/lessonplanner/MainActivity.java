package com.lubega.lessonplanner;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import java.io.InputStream;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private LinearLayout list;
    private TextView output;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        PDFBoxResourceLoader.init(getApplicationContext());

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 24, 24, 24);

        Button open = new Button(this);
        open.setText("Import syllabus PDF");
        open.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/pdf");
            startActivityForResult(i, 1);
        });
        page.addView(open);

        output = new TextView(this);
        output.setTextIsSelectable(true);
        page.addView(output);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        page.addView(list);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 1 || result != RESULT_OK || data == null) return;
        list.removeAllViews();
        output.setText("Reading syllabus, please wait...");

        new Thread(() -> {
            ArrayList<String> titles = new ArrayList<>();
            ArrayList<String> texts = new ArrayList<>();
            String message;
            try (InputStream in = getContentResolver().openInputStream(data.getData());
                 PDDocument doc = PDDocument.load(in,
                         MemoryUsageSetting.setupTempFileOnly())) {
                PDFTextStripper reader = new PDFTextStripper();
                for (int p = 1; p <= doc.getNumberOfPages(); p++) {
                    reader.setStartPage(p);
                    reader.setEndPage(p);
                    String text = reader.getText(doc);
                    if (!text.contains("Competency:")) continue;
                    String title = "Topic";
                    for (String line : text.split("\n")) {
                        if (line.contains("TOPIC")) {
                            title = line.trim();
                            break;
                        }
                    }
                    titles.add(title + " (PDF page " + p + ")");
                    texts.add(text);
                }
                message = "Found " + titles.size() + " topic pages. Tap one.";
            } catch (Throwable e) {
                message = "Could not read the PDF: " + e;
            }
            String done = message;
            runOnUiThread(() -> {
                output.setText(done);
                for (int n = 0; n < titles.size(); n++) {
                    String text = texts.get(n);
                    Button topic = new Button(this);
                    topic.setText(titles.get(n));
                    topic.setOnClickListener(v -> output.setText(text));
                    list.addView(topic);
                }
            });
        }).start();
    }
}