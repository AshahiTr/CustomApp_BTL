package com.example.customerapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.customerapp.R;
import com.example.customerapp.adapters.MenuItemAdapter;
import com.example.customerapp.models.MenuItem;
import com.example.customerapp.models.Restaurant;
import com.example.customerapp.utils.FirebaseHelper;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class RestaurantDetailActivity extends AppCompatActivity {
    
    private ImageView ivCover, ivLogo;
    private TextView tvName, tvCuisine, tvRating, tvDeliveryFee, tvMinOrder, tvAddress, tvOpeningHours;
    private RecyclerView rvMenu;
    private ProgressBar progressBar;
    private Restaurant restaurant;
    private List<MenuItem> menuItems;
    private MenuItemAdapter menuAdapter;
    private FirebaseHelper firebaseHelper;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_restaurant_detail);
        
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Get restaurant from intent
        restaurant = (Restaurant) getIntent().getSerializableExtra("restaurant");
        if (restaurant == null) {
            finish();
            return;
        }
        
        initViews();
        setupToolbar();
        displayRestaurantInfo();
        loadMenu();
    }
    
    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(restaurant.getName());
        }
        
        ivCover = findViewById(R.id.iv_cover);
        ivLogo = findViewById(R.id.iv_logo);
        tvName = findViewById(R.id.tv_name);
        tvCuisine = findViewById(R.id.tv_cuisine);
        tvRating = findViewById(R.id.tv_rating);
        tvDeliveryFee = findViewById(R.id.tv_delivery_fee);
        tvMinOrder = findViewById(R.id.tv_min_order);
        tvAddress = findViewById(R.id.tv_address);
        tvOpeningHours = findViewById(R.id.tv_opening_hours);
        rvMenu = findViewById(R.id.rv_menu);
        progressBar = findViewById(R.id.progress_bar);
        
        menuItems = new ArrayList<>();
        menuAdapter = new MenuItemAdapter(this, menuItems, this::addToCart);
        
        rvMenu.setLayoutManager(new LinearLayoutManager(this));
        rvMenu.setAdapter(menuAdapter);
    }
    
    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void displayRestaurantInfo() {
        tvName.setText(restaurant.getName());
        tvCuisine.setText(restaurant.getCuisine());
        tvRating.setText(String.format("%.1f ★", restaurant.getRating()));
        tvDeliveryFee.setText(String.format("Delivery: $%.2f", restaurant.getDeliveryFee()));
        tvMinOrder.setText(String.format("Min Order: $%d", restaurant.getMinOrderAmount()));
        tvAddress.setText(restaurant.getAddress());
        tvOpeningHours.setText(restaurant.getOpeningHours());
        
        // Load images with Glide
        if (restaurant.getCoverImageUrl() != null && !restaurant.getCoverImageUrl().isEmpty()) {
            Glide.with(this).load(restaurant.getCoverImageUrl()).into(ivCover);
        }
        if (restaurant.getImageUrl() != null && !restaurant.getImageUrl().isEmpty()) {
            Glide.with(this).load(restaurant.getImageUrl()).circleCrop().into(ivLogo);
        }
    }
    
    private void loadMenu() {
        progressBar.setVisibility(View.VISIBLE);
        
        firebaseHelper.getMenuItemsByRestaurant(restaurant.getRestaurantId(), 
            new OnSuccessListener<QuerySnapshot>() {
                @Override
                public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                    progressBar.setVisibility(View.GONE);
                    menuItems.clear();
                    
                    for (com.google.firebase.firestore.DocumentSnapshot document : queryDocumentSnapshots) {
                        MenuItem item = document.toObject(MenuItem.class);
                        if (item != null) {
                            item.setItemId(document.getId());
                            item.setRestaurantId(restaurant.getRestaurantId());
                            menuItems.add(item);
                        }
                    }
                    
                    menuAdapter.notifyDataSetChanged();
                    
                    if (menuItems.isEmpty()) {
                        Toast.makeText(RestaurantDetailActivity.this, "No menu items available", Toast.LENGTH_SHORT).show();
                    }
                }
            }, new OnFailureListener() {
                @Override
                public void onFailure(@NonNull Exception e) {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(RestaurantDetailActivity.this, "Failed to load menu: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
    }
    
    private void addToCart(MenuItem item) {
        // Add to cart logic
        CartActivity.addToCart(this, item);
        Toast.makeText(this, item.getName() + " added to cart", Toast.LENGTH_SHORT).show();
    }
}