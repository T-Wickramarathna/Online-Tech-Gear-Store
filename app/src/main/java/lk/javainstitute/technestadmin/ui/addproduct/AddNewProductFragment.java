package lk.javainstitute.technestadmin.ui.addproduct;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.cloudinary.Cloudinary;
import com.cloudinary.android.MediaManager;
import com.cloudinary.utils.ObjectUtils;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import lk.javainstitute.technestadmin.HomeActivity;
import lk.javainstitute.technestadmin.databinding.FragmentAddNewProductBinding;

public class AddNewProductFragment extends Fragment {

    private FragmentAddNewProductBinding binding;
    private Uri imageUri;
    private Cloudinary cloudinary;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentAddNewProductBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize Cloudinary
        if (MediaManager.get() == null) {
            Map<String, Object> config = new HashMap<>();
            config.put("cloud_name", "dlsqo6zep");
            config.put("api_key", "117721748155151");
            config.put("api_secret", "sR40W9J5rDvcTnSnDllfuxYdH_g");
            MediaManager.init(requireContext(), config);
        }
        cloudinary = MediaManager.get().getCloudinary();

        // Select Image
        binding.addNewProductImg.setOnClickListener(v -> pickImageFromGallery());

        // Add Product Button Click
        binding.addNewProductButton.setOnClickListener(v -> addProduct());
    }

    private void pickImageFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, 100);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.getData();
            if (imageUri != null) {
                binding.addNewProductImg.setImageURI(imageUri);
            }
        }
    }

    private void addProduct() {
        // Validate Input Fields
        String brand = binding.newProductBrand.getText().toString().trim();
        String category = binding.newProductCategory.getText().toString().trim();
        String model = binding.newProductModel.getText().toString().trim();
        String title = binding.newProductTitle.getText().toString().trim();
        String description = binding.newProductDescription.getText().toString().trim();
        String priceStr = binding.newProductPrice.getText().toString().trim();
        String quantityStr = binding.newProductQuantiity.getText().toString().trim();

        if (brand.isEmpty()) { showToast("Brand field is empty"); return; }
        if (category.isEmpty()) { showToast("Category field is empty"); return; }
        if (model.isEmpty()) { showToast("Model field is empty"); return; }
        if (title.isEmpty()) { showToast("Title field is empty"); return; }
        if (description.isEmpty()) { showToast("Description field is empty"); return; }
        if (priceStr.isEmpty()) { showToast("Price field is empty"); return; }
        if (quantityStr.isEmpty()) { showToast("Quantity field is empty"); return; }
        if (imageUri == null) { showToast("Please upload an image"); return; }

        // Convert price and quantity to numbers
        double price;
        int quantity;
        try {
            price = Double.parseDouble(priceStr);
            quantity = Integer.parseInt(quantityStr);
        } catch (NumberFormatException e) {
            showToast("Invalid number format for price or quantity");
            return;
        }

        // Upload Image to Cloudinary
        uploadImageToCloudinary(brand, category, model, title, description, price, quantity);
    }

    private void uploadImageToCloudinary(String brand, String category, String model, String title, String description, double price, int quantity) {
        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(requireContext().getContentResolver(), imageUri);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
            byte[] imageData = byteArrayOutputStream.toByteArray();

            new Thread(() -> {
                try {
                    Map uploadResult = cloudinary.uploader().upload(imageData, ObjectUtils.emptyMap());
                    String imageUrl = (String) uploadResult.get("secure_url");
                    requireActivity().runOnUiThread(() -> saveProductToFirestore(brand, category, model, title, description, price, quantity, imageUrl));
                } catch (IOException e) {
                    requireActivity().runOnUiThread(() -> showToast("Image upload failed: " + e.getMessage()));
                }
            }).start();

        } catch (IOException e) {
            showToast("Error processing image: " + e.getMessage());
        }
    }

    private void saveProductToFirestore(String brand, String category, String model, String title, String description, double price, int quantity, String imgUrl) {
        Map<String, Object> product = new HashMap<>();
        product.put("brand", brand);
        product.put("category", category);
        product.put("description", description);
        product.put("img", imgUrl);
        product.put("model", model);
        product.put("price", price); // Stored as a number
        product.put("quantity", quantity); // Stored as a number
        product.put("title", title);

        FirebaseFirestore.getInstance().collection("product")
                .add(product)
                .addOnSuccessListener(documentReference -> {
                    showToast("Product added successfully!");
                    goToHomeActivity();
                })
                .addOnFailureListener(e -> showToast("Failed to add product: " + e.getMessage()));
    }

    private void goToHomeActivity() {
        Intent intent = new Intent(getActivity(), HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}
