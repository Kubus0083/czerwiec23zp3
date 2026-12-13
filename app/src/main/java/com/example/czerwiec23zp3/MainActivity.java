package com.example.czerwiec23zp3;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "FormularzFilmow";
    private static final String PREFS_NAME = "MoviesPrefs";
    private static final String KEY_MOVIES = "movies_json";

    private final String[] categoryLabels = {
            "",
            "Komedia",
            "Obyczajowy",
            "Sensacyjny",
            "Horror"
    };

    private final String[] filterLabels = {
            "Wszystkie",
            "Komedia",
            "Obyczajowy",
            "Sensacyjny",
            "Horror"
    };

    private static class MovieItem {
        final String title;
        final String categoryName;
        final int categoryValue;

        MovieItem(String title, String categoryName, int categoryValue) {
            this.title = title;
            this.categoryName = categoryName;
            this.categoryValue = categoryValue;
        }
    }

    private final List<MovieItem> movies = new ArrayList<>();

    private EditText etMovieTitle;
    private Spinner spCategory;
    private Spinner spFilterCategory;
    private TextView tvStatus;
    private TextView tvMoviesHeader;
    private TextView tvMoviesList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etMovieTitle = findViewById(R.id.etMovieTitle);
        spCategory = findViewById(R.id.spCategory);
        spFilterCategory = findViewById(R.id.spFilterCategory);
        Button btnAddMovie = findViewById(R.id.btnAddMovie);
        tvStatus = findViewById(R.id.tvStatus);
        tvMoviesHeader = findViewById(R.id.tvMoviesHeader);
        tvMoviesList = findViewById(R.id.tvMoviesList);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categoryLabels
        );
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(categoryAdapter);
        spCategory.setSelection(0); // stan początkowy: pusta opcja

        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                filterLabels
        );
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFilterCategory.setAdapter(filterAdapter);
        spFilterCategory.setSelection(0);

        loadMovies();
        renderFilteredMovies();

        btnAddMovie.setOnClickListener(v -> handleAddMovie());

        spFilterCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                renderFilteredMovies();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });
    }

    private void handleAddMovie() {
        String title = etMovieTitle.getText().toString().trim();
        int selectedPosition = spCategory.getSelectedItemPosition();

        if (title.isEmpty()) {
            etMovieTitle.setError("Podaj tytuł filmu");
            tvStatus.setTextColor(Color.parseColor("#B02A37"));
            tvStatus.setText("Błąd: wpisz tytuł filmu.");
            return;
        }

        if (selectedPosition <= 0) {
            tvStatus.setTextColor(Color.parseColor("#B02A37"));
            tvStatus.setText("Błąd: wybierz rodzaj filmu z listy.");
            Toast.makeText(this, "Wybierz rodzaj filmu", Toast.LENGTH_SHORT).show();
            return;
        }

        String categoryName = categoryLabels[selectedPosition];
        int categoryValue = selectedPosition;

        Log.i(TAG, "{tytul: \"" + title + "\", kategoria: \"" + categoryValue + "\"}");
        Log.i(TAG, "tytul: " + title + "; rodzaj: " + categoryValue + " (" + categoryName + ")");

        movies.add(new MovieItem(title, categoryName, categoryValue));
        saveMovies();
        renderFilteredMovies();

        tvStatus.setTextColor(Color.parseColor("#0A3622"));
        tvStatus.setText("Dodano: \"" + title + "\" (" + categoryName + ", wartość: " + categoryValue + ")");
        Toast.makeText(this, "Dodano film: " + title, Toast.LENGTH_SHORT).show();

        etMovieTitle.setText("");
        spCategory.setSelection(0);
    }

    private void renderFilteredMovies() {
        String selectedFilter = filterLabels[spFilterCategory.getSelectedItemPosition()];
        List<MovieItem> filtered = new ArrayList<>();

        for (MovieItem item : movies) {
            if ("Wszystkie".equals(selectedFilter) || item.categoryName.equals(selectedFilter)) {
                filtered.add(item);
            }
        }

        tvMoviesHeader.setText("Dodane filmy (" + filtered.size() + "):");

        if (filtered.isEmpty()) {
            tvMoviesList.setText("Brak filmów spełniających kryteria.");
            return;
        }

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < filtered.size(); i++) {
            MovieItem item = filtered.get(i);
            builder.append(i + 1)
                    .append(". ")
                    .append(item.title)
                    .append(" — ")
                    .append(item.categoryName)
                    .append(" [wartość: ")
                    .append(item.categoryValue)
                    .append("]");
            if (i < filtered.size() - 1) {
                builder.append("\n");
            }
        }
        tvMoviesList.setText(builder.toString());
    }

    private void saveMovies() {
        JSONArray array = new JSONArray();
        for (MovieItem item : movies) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("title", item.title);
                obj.put("categoryName", item.categoryName);
                obj.put("categoryValue", item.categoryValue);
                array.put(obj);
            } catch (JSONException e) {
                Log.e(TAG, "Błąd serializacji filmu", e);
            }
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_MOVIES, array.toString()).apply();
    }

    private void loadMovies() {
        movies.clear();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String rawJson = prefs.getString(KEY_MOVIES, "[]");

        try {
            JSONArray array = new JSONArray(rawJson);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                movies.add(new MovieItem(
                        obj.optString("title", ""),
                        obj.optString("categoryName", ""),
                        obj.optInt("categoryValue", 0)
                ));
            }
        } catch (JSONException e) {
            Log.e(TAG, "Błąd wczytywania filmów", e);
        }
    }
}