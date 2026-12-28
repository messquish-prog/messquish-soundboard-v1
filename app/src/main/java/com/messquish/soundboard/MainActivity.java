package com.messquish.soundboard;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import java.util.ArrayList;

public class MainActivity extends Activity {

    LinearLayout layout;
    MediaPlayer player;
    ArrayList<Uri> sounds = new ArrayList<>();
    ArrayList<String> names = new ArrayList<>();

    int cyan = Color.rgb(0, 220, 255);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25,25,25,25);
        layout.setBackgroundColor(Color.rgb(12,12,18));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("MESSQUISH'S\nSOUNDBOARD V1");
        title.setTextColor(cyan);
        title.setTextSize(27);
        title.setGravity(Gravity.CENTER);
        title.setPadding(10,25,10,30);
        layout.addView(title);

        addButton("IMPORT AUDIO", v -> importAudio());
        addButton("STOP SOUND", v -> stopSound());

        addButton("PLAY RANDOM SOUND", v -> {
            if (!sounds.isEmpty()) playSound(sounds.get(0));
            else toast("Import a sound first!");
        });

        TextView heading = new TextView(this);
        heading.setText("YOUR SOUNDS");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(18);
        heading.setPadding(5,30,5,15);
        layout.addView(heading);
    }

    void addButton(String text, View.OnClickListener action) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(cyan);
        button.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(30,30,42)));
        button.setOnClickListener(action);
        layout.addView(button);
    }

    void importAudio() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, 100);
    }

    @Override
    protected void onActivityResult(int requestCode,
            int resultCode, Intent data) {
        super.onActivityResult(requestCode,resultCode,data);

        if (requestCode == 100 && resultCode == RESULT_OK
                && data != null) {
            Uri uri = data.getData();
            getContentResolver().takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            sounds.add(uri);

            String name = "Sound " + sounds.size();
            names.add(name);

            addButton(name, v -> playSound(uri));
            toast("Sound imported!");
        }
    }

    void playSound(Uri uri) {
        stopSound();
        try {
            player = new MediaPlayer();
            player.setDataSource(this, uri);
            player.setOnPreparedListener(MediaPlayer::start);
            player.prepareAsync();
        } catch (Exception e) {
            toast("Couldn't play this audio file.");
        }
    }

    void stopSound() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    void toast(String message) {
        Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        stopSound();
        super.onDestroy();
    }
}
