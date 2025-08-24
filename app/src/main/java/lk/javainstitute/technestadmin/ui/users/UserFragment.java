package lk.javainstitute.technestadmin.ui.users;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

import lk.javainstitute.technestadmin.R;

public class UserFragment extends Fragment {

    private RecyclerView profileRecyclerView;
    private UserAdapter userAdapter;
    private List<User> userList;
    private FirebaseFirestore db;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_user, container, false);

        profileRecyclerView = root.findViewById(R.id.profileRecyclerView);
        profileRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        userList = new ArrayList<>();
        userAdapter = new UserAdapter(userList);
        profileRecyclerView.setAdapter(userAdapter);

        db = FirebaseFirestore.getInstance();
        fetchUsersFromFirebase();

        return root;
    }

    private void fetchUsersFromFirebase() {
        CollectionReference usersRef = db.collection("user");
        usersRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                userList.clear();
                for (QueryDocumentSnapshot document : task.getResult()) {
                    String fname = document.getString("fname");
                    String lname = document.getString("lname");
                    String username = document.getString("username");
                    userList.add(new User(fname, lname, username));
                }
                userAdapter.notifyDataSetChanged();
            }
        });
    }
}

class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
    private List<User> users;

    public UserAdapter(List<User> users) {
        this.users = users;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.user_profiles_view, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.userFname.setText(user.getFname());
        holder.userLname.setText(user.getLname());
        holder.userUsername.setText(user.getUsername());
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView userFname, userLname, userUsername;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            userFname = itemView.findViewById(R.id.userFname);
            userLname = itemView.findViewById(R.id.userLname);
            userUsername = itemView.findViewById(R.id.userUsername);
        }
    }
}

class User {
    private String fname;
    private String lname;
    private String username;

    public User(String fname, String lname, String username) {
        this.fname = fname;
        this.lname = lname;
        this.username = username;
    }

    public String getFname() {
        return fname;
    }

    public String getLname() {
        return lname;
    }

    public String getUsername() {
        return username;
    }
}
