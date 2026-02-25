package com.example.lab5_starter;

import android.os.Bundle;
import android.util.Log;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;

public class MainActivity extends AppCompatActivity implements CityDialogFragment.CityDialogListener {

    private Button addCityButton;
    private ListView cityListView;

    private ArrayList<City> cityArrayList;
    private ArrayAdapter<City> cityArrayAdapter;

    private FirebaseFirestore db;
    private CollectionReference citiesRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firestore and Collection [cite: 186, 196]
        db = FirebaseFirestore.getInstance();
        citiesRef = db.collection("cities");

        addCityButton = findViewById(R.id.buttonAddCity);
        cityListView = findViewById(R.id.listviewCities);

        cityArrayList = new ArrayList<>();
        cityArrayAdapter = new CityArrayAdapter(this, cityArrayList);
        cityListView.setAdapter(cityArrayAdapter);

        // Real-time listener to sync Firestore with ListView [cite: 210, 215, 217]
        citiesRef.addSnapshotListener((value, error) -> {
            if (error != null) {
                Log.e("Firestore", error.toString());
                return;
            }
            if (value != null) {
                cityArrayList.clear();
                for (QueryDocumentSnapshot doc : value) {
                    String name = doc.getString("name");
                    String province = doc.getString("province");
                    cityArrayList.add(new City(name, province));
                }
                cityArrayAdapter.notifyDataSetChanged();
            }
        });

        addCityButton.setOnClickListener(view -> {
            new CityDialogFragment().show(getSupportFragmentManager(), "Add City");
        });

        // Setup Swipe-to-Delete Gesture
        setupSwipeDetector();
    }

    private void setupSwipeDetector() {
        GestureDetector gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                // Detect Left-to-Right Swipe: e2.X - e1.X > threshold
                if (e2.getX() - e1.getX() > 100) {
                    int position = cityListView.pointToPosition((int) e1.getX(), (int) e1.getY());
                    if (position != ListView.INVALID_POSITION) {
                        City cityToDelete = cityArrayList.get(position);
                        deleteCityFromFirestore(cityToDelete);
                        return true;
                    }
                }
                return false;
            }
        });

        cityListView.setOnTouchListener((v, event) -> gestureDetector.onTouchEvent(event));
    }

    private void deleteCityFromFirestore(City city) {
        // Apply deletion to Firestore for persistence [cite: 252, 255, 256]
        citiesRef.document(city.getName())
                .delete()
                .addOnSuccessListener(aVoid -> Log.d("Firestore", "Document successfully deleted!"))
                .addOnFailureListener(e -> Log.w("Firestore", "Error deleting document", e));
    }

    @Override
    public void addCity(City city) {
        HashMap<String, String> data = new HashMap<>();
        data.put("name", city.getName());
        data.put("province", city.getProvince());

        // Save data to cloud [cite: 19, 231]
        citiesRef.document(city.getName()).set(data);
    }

    @Override
    public void updateCity(City city, String newName, String newProvince) {
        // Updated per lab exercise: Delete old entry and add new
        citiesRef.document(city.getName()).delete();
        addCity(new City(newName, newProvince));
    }
}