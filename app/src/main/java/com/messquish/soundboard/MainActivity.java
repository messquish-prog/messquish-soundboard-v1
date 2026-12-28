package com.messquish.soundboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.net.Uri;
import android.text.InputType;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Random;

public class MainActivity extends Activity {

    private final int cyan = Color.rgb(0, 220, 255);
    private final int dark = Color.rgb(12, 12, 18);

    private LinearLayout layout;
    private Spinner filterSpinner;
    private MediaPlayer player;
    private float volume = 1f;

    private final ArrayList<SoundItem> sounds = new ArrayList<>();

    private final String[] categories = {
        "Memes", "Funny", "Scary", "Music", "Other"
    };

    private static class SoundItem {
        String name;
        String category;
        String uri;

        SoundItem(String name, String category, String uri) {
            this.name = name;
            this.category = category;
            this.uri = uri;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        loadSounds();
        createInterface();
    }

    private void createInterface() {
        ScrollView scroll = new ScrollView(this);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(22, 22, 22, 22);
        layout.setBackgroundColor(dark);

        scroll.addView(layout);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("MESSQUISH\nSOUNDBOARD V2");
        title.setTextColor(cyan);
        title.setTextSize(29);
        title.setGravity(Gravity.CENTER);
        title.setPadding(10, 30, 10, 25);
        layout.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("YOUR VR SOUND LIBRARY");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTextSize(14);
        layout.addView(subtitle);

        addButton("＋ IMPORT SOUND", v -> importSound());
        addButton("■ STOP SOUND", v -> stopSound());
        addButton("🎲 PLAY RANDOM SOUND", v -> playRandom());

        addLabel("VOLUME");

        SeekBar volumeBar = new SeekBar(this);
        volumeBar.setMax(100);
        volumeBar.setProgress(100);
        volumeBar.setProgressTintList(
            android.content.res.ColorStateList.valueOf(cyan));
        volumeBar.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(
                    SeekBar bar, int progress, boolean fromUser) {
                    volume = progress / 100f;
                    if (player != null) {
                        player.setVolume(volume, volume);
                    }
                }

                public void onStartTrackingTouch(SeekBar bar) {}
                public void onStopTrackingTouch(SeekBar bar) {}
            }
        );
        layout.addView(volumeBar);

        addLabel("CATEGORY FILTER");

        filterSpinner = new Spinner(this);
        ArrayList<String> filters = new ArrayList<>();
        filters.add("All sounds");
        for (String category : categories) {
            filters.add(category);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, filters);
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item);

        filterSpinner.setAdapter(adapter);
        filterSpinner.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
                public void onItemSelected(
                    AdapterView<?> parent, View view,
                    int position, long id) {
                    refreshSounds();
                }

                public void onNothingSelected(AdapterView<?> parent) {}
            }
        );

        layout.addView(filterSpinner);

        addLabel("YOUR SOUNDS");
        refreshSounds();
    }

    private void addLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(Color.WHITE);
        label.setTextSize(17);
        label.setPadding(5, 24, 5, 12);
        layout.addView(label);
    }

    private void addButton(String text, View.OnClickListener action) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(cyan);
        button.setTextSize(16);
        button.setPadding(10, 12, 10, 12);
        button.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(30, 30, 45)));
        button.setOnClickListener(action);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 7, 0, 7);
        layout.addView(button, params);
    }

    private void importSound() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        startActivityForResult(intent, 100);
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 &&
            resultCode == RESULT_OK &&
            data != null &&
            data.getData() != null) {

            Uri uri = data.getData();

            try {
                getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {}

            SoundItem item = new SoundItem(
                "Sound " + (sounds.size() + 1),
                "Other",
                uri.toString()
            );

            sounds.add(item);
            saveSounds();
            refreshSounds();
            editSound(item);

            toast("Sound imported!");
        }
    }

    private void refreshSounds() {
        if (layout == null) return;

        int start = -1;

        for (int i = 0; i < layout.getChildCount(); i++) {
            View view = layout.getChildAt(i);
            if ("sound_list_start".equals(view.getTag())) {
                start = i;
                break;
            }
        }

        if (start == -1) {
            TextView marker = new TextView(this);
            marker.setTag("sound_list_start");
            layout.addView(marker);
            start = layout.getChildCount() - 1;
        }

        while (layout.getChildCount() > start + 1) {
            layout.removeViewAt(start + 1);
        }

        String selected = filterSpinner == null
            ? "All sounds"
            : String.valueOf(filterSpinner.getSelectedItem());

        int count = 0;

        for (SoundItem item : sounds) {
            if (!selected.equals("All sounds") &&
                !item.category.equals(selected)) {
                continue;
            }

            count++;

            Button play = new Button(this);
            play.setText("▶  " + item.name + "\n     " + item.category);
            play.setTextColor(Color.WHITE);
            play.setTextSize(16);
            play.setGravity(Gravity.CENTER_VERTICAL);
            play.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                    Color.rgb(25, 38, 52)));

            play.setOnClickListener(v -> playSound(item));
            play.setOnLongClickListener(v -> {
                editSound(item);
                return true;
            });

            LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 6, 0, 6);

            layout.addView(play, params);
        }

        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText("No sounds here yet. Import one!");
            empty.setTextColor(Color.LTGRAY);
            empty.setTextSize(15);
            empty.setPadding(8, 15, 8, 15);
            layout.addView(empty);
        }
    }

    private void editSound(SoundItem item) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(20, 10, 20, 5);

        EditText nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setHint("Sound name");
        nameInput.setText(item.name);
        box.addView(nameInput);

        Spinner categorySpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(adapter);

        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equals(item.category)) {
                categorySpinner.setSelection(i);
                break;
            }
        }

        box.addView(categorySpinner);

        new AlertDialog.Builder(this)
            .setTitle("EDIT SOUND")
            .setView(box)
            .setPositiveButton("SAVE", (dialog, which) -> {
                String newName = nameInput.getText().toString().trim();

                if (!newName.isEmpty()) {
                    item.name = newName;
                }

                item.category = String.valueOf(
                    categorySpinner.getSelectedItem());

                saveSounds();
                refreshSounds();
            })
            .setNeutralButton("DELETE", (dialog, which) -> {
                sounds.remove(item);
                saveSounds();
                refreshSounds();
                toast("Sound deleted");
            })
            .setNegativeButton("CANCEL", null)
            .show();
    }

    private void playRandom() {
        ArrayList<SoundItem> available = new ArrayList<>();

        String selected = filterSpinner == null
            ? "All sounds"
            : String.valueOf(filterSpinner.getSelectedItem());

        for (SoundItem item : sounds) {
            if (selected.equals("All sounds") ||
                item.category.equals(selected)) {
                available.add(item);
            }
        }

        if (available.isEmpty()) {
            toast("Import a sound first!");
            return;
        }

        SoundItem random = available.get(
            new Random().nextInt(available.size()));

        playSound(random);
    }

    private void playSound(SoundItem item) {
        stopSound();

        try {
            player = new MediaPlayer();
            player.setDataSource(this, Uri.parse(item.uri));
            player.setVolume(volume, volume);

            player.setOnPreparedListener(mp -> {
                mp.start();
            });

            player.setOnCompletionListener(mp -> stopSound());

            player.setOnErrorListener((mp, what, extra) -> {
                stopSound();
                toast("Couldn't play this audio file.");
                return true;
            });

            player.prepareAsync();

        } catch (Exception e) {
            stopSound();
            toast("Couldn't play this audio file.");
        }
    }

    private void stopSound() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {}

            player.release();
            player = null;
        }
    }

    private void saveSounds() {
        try {
            JSONArray array = new JSONArray();

            for (SoundItem item : sounds) {
                JSONObject object = new JSONObject();
                object.put("name", item.name);
                object.put("category", item.category);
                object.put("uri", item.uri);
                array.put(object);
            }

            getSharedPreferences(
                "soundboard", MODE_PRIVATE)
                .edit()
                .putString("sounds", array.toString())
                .apply();

        } catch (Exception e) {
            toast("Couldn't save sounds.");
        }
    }

    private void loadSounds() {
        SharedPreferences prefs =
            getSharedPreferences("soundboard", MODE_PRIVATE);

        String saved = prefs.getString("sounds", "[]");

        try {
            JSONArray array = new JSONArray(saved);

            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);

                sounds.add(new SoundItem(
                    object.getString("name"),
                    object.getString("category"),
                    object.getString("uri")
                ));
            }
        } catch (Exception e) {
            sounds.clear();
        }
    }

    private void toast(String message) {
        Toast.makeText(
            this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        stopSound();
        super.onDestroy();
    }
}
