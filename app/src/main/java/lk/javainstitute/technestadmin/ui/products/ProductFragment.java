package lk.javainstitute.technestadmin.ui.products;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

import lk.javainstitute.technestadmin.R;
import lk.javainstitute.technestadmin.databinding.FragmentProductBinding;

public class ProductFragment extends Fragment {

    private FragmentProductBinding binding;
    private RecyclerView productRecyclerView;
    private FirebaseFirestore db;
    private ProductAdapter productAdapter;
    private List<Product> productList;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentProductBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        // Initialize Firestore
        db = FirebaseFirestore.getInstance();

        // Initialize RecyclerView
        productRecyclerView = binding.productRecyclerView;
        productRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        productList = new ArrayList<>();
        productAdapter = new ProductAdapter(productList);
        productRecyclerView.setAdapter(productAdapter);

        fetchProductsFromFirebase();
        return root;
    }

    private void fetchProductsFromFirebase() {
        db.collection("order").get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                for (QueryDocumentSnapshot document : task.getResult()) {
                    String img = document.getString("img");
                    String title = document.getString("title");
                    String orderId = document.getString("order_id");
                    String orderStatus = document.getString("order_status");
                    String orderLocation = document.getString("order_location");

                    String lat = "", lang = "";
                    if (orderLocation != null && orderLocation.contains(",")) {
                        String[] locationParts = orderLocation.split(",");
                        lat = locationParts[0].trim();
                        lang = locationParts[1].trim();
                    }

                    Product product = new Product(img, title, orderId, orderStatus, lat, lang);
                    productList.add(product);
                }
                productAdapter.notifyDataSetChanged();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {
        private final List<Product> productList;
        private final String[] statusOptions = {"Pending", "Confirmed", "Packing", "Deliver", "Delivered"};

        public ProductAdapter(List<Product> productList) {
            this.productList = productList;
        }

        @NonNull
        @Override
        public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.product_item_view, parent, false);
            return new ProductViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
            Product product = productList.get(position);

            // Load product image
            Glide.with(holder.productImg.getContext()).load(product.getImg()).into(holder.productImg);

            holder.productTitle.setText(product.getTitle());
            holder.productItemId.setText(product.getOrderId());
            holder.latInput.setText(product.getLat());
            holder.langInput.setText(product.getLang());

            // Set up the spinner
            ArrayAdapter<String> adapter = new ArrayAdapter<>(holder.spinner1.getContext(), R.layout.custom_spinner_item, statusOptions);
            holder.spinner1.setAdapter(adapter);

            // Set spinner value
            int statusIndex = 0;
            for (int i = 0; i < statusOptions.length; i++) {
                if (statusOptions[i].equalsIgnoreCase(product.getOrderStatus())) {
                    statusIndex = i;
                    break;
                }
            }
            holder.spinner1.setSelection(statusIndex);

            // Handle the product update button click
            holder.productUpdateButton.setOnClickListener(v -> {
                String selectedStatus = holder.spinner1.getSelectedItem().toString();
                String updatedLat = holder.latInput.getText().toString();
                String updatedLang = holder.langInput.getText().toString();
                String combinedLocation = updatedLat + "," + updatedLang;

                // Get product title and orderId to update
                String productTitle = holder.productTitle.getText().toString();
                String orderId = holder.productItemId.getText().toString();

                // Update Firestore with new data
                updateProductInFirebase(orderId, selectedStatus, combinedLocation, v.getContext());
            });
        }

        @Override
        public int getItemCount() {
            return productList.size();
        }

        private void updateProductInFirebase(String orderId, String selectedStatus, String combinedLocation, Context context) {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("order")
                    .whereEqualTo("order_id", orderId)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            for (QueryDocumentSnapshot document : task.getResult()) {
                                db.collection("order")
                                        .document(document.getId())
                                        .update("order_status", selectedStatus, "order_location", combinedLocation)
                                        .addOnSuccessListener(aVoid -> {
                                            // Display a toast when the update is successful
                                            Toast.makeText(context, "Product updated successfully", Toast.LENGTH_SHORT).show();
                                        })
                                        .addOnFailureListener(e -> {
                                            // Handle the error if any
                                            Toast.makeText(context, "Failed to update product", Toast.LENGTH_SHORT).show();
                                        });
                            }
                        }
                    });
        }

        public static class ProductViewHolder extends RecyclerView.ViewHolder {
            ImageView productImg;
            TextView productTitle, productItemId, latInput, langInput;
            Spinner spinner1;
            AppCompatButton productUpdateButton;

            public ProductViewHolder(@NonNull View itemView) {
                super(itemView);
                productImg = itemView.findViewById(R.id.productImg);
                productTitle = itemView.findViewById(R.id.productTitle);
                productItemId = itemView.findViewById(R.id.productItemId);
                spinner1 = itemView.findViewById(R.id.spinner1);
                latInput = itemView.findViewById(R.id.latInput);
                langInput = itemView.findViewById(R.id.langInput);
                productUpdateButton = itemView.findViewById(R.id.productUpdateButton);
            }
        }
    }

    private static class Product {
        private final String img, title, orderId, orderStatus, lat, lang;

        public Product(String img, String title, String orderId, String orderStatus, String lat, String lang) {
            this.img = img;
            this.title = title;
            this.orderId = orderId;
            this.orderStatus = orderStatus;
            this.lat = lat;
            this.lang = lang;
        }

        public String getImg() { return img; }
        public String getTitle() { return title; }
        public String getOrderId() { return orderId; }
        public String getOrderStatus() { return orderStatus; }
        public String getLat() { return lat; }
        public String getLang() { return lang; }
    }
}
